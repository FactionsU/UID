package dev.kitteh.factions.util;

import dev.kitteh.factions.FLocation;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongArraySet;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;

import java.util.List;
import java.util.concurrent.atomic.AtomicIntegerArray;

@ApiStatus.AvailableSince("4.0.0")
@NullMarked
public class WorldTracker {
    public static final int NO_MATCH = Integer.MIN_VALUE;
    private final String worldName;
    private volatile Long2ObjectOpenHashMap<Region> regions = new Long2ObjectOpenHashMap<>();
    private volatile Int2ObjectOpenHashMap<LongSet> IDToChunk = new Int2ObjectOpenHashMap<>();
    private int claims;
    private final Long2LongMap chunkToInhabitated = new Long2LongOpenHashMap();

    private static final class Region {
        private final AtomicIntegerArray ids = new AtomicIntegerArray(1024);
        private int used;
    }

    private static long regionKey(int x, int z) {
        return ((long) (x >> 5) << 32) | ((z >> 5) & 0xFFFFFFFFL);
    }

    private static int regionIndex(int x, int z) {
        return (x & 31) << 5 | (z & 31);
    }

    private int idAt(int x, int z) {
        Region region = this.regions.get(regionKey(x, z));
        //noinspection ConstantValue
        return region == null ? 0 : region.ids.get(regionIndex(x, z));
    }

    private int setId(int x, int z, int id) {
        long key = regionKey(x, z);
        Region region = this.regions.get(key);
        //noinspection ConstantValue
        if (region == null) {
            if (id == 0) {
                return 0;
            }
            region = new Region();
            Long2ObjectOpenHashMap<Region> updated = new Long2ObjectOpenHashMap<>(this.regions);
            updated.put(key, region);
            this.regions = updated;
        }
        int former = this.setId(region, regionIndex(x, z), id);
        if (region.used == 0) {
            Long2ObjectOpenHashMap<Region> updated = new Long2ObjectOpenHashMap<>(this.regions);
            updated.remove(key);
            this.regions = updated;
        }
        return former;
    }

    private int setId(Region region, int index, int id) {
        int former = region.ids.getAndSet(index, id);
        int change = (id == 0 ? 0 : 1) - (former == 0 ? 0 : 1);
        region.used += change;
        this.claims += change;
        return former;
    }

    public WorldTracker(String worldName) {
        this.worldName = worldName;
    }

    @SuppressWarnings("this-escape")
    public WorldTracker(String worldName, Long2IntMap chunkToID) {
        this(worldName);
        for (Long2IntMap.Entry entry : chunkToID.long2IntEntrySet()) {
            this.addClaimOnLoad(entry.getIntValue(), Morton.getX(entry.getLongKey()), Morton.getZ(entry.getLongKey()));
        }
    }

    public String worldName() {
        return this.worldName;
    }

    private LongSet getOrCreateClaims(int id) {
        LongSet claims = this.IDToChunk.get(id);
        //noinspection ConstantValue
        if (claims == null) {
            claims = new LongOpenHashSet();
            Int2ObjectOpenHashMap<LongSet> updated = new Int2ObjectOpenHashMap<>(this.IDToChunk);
            updated.put(id, claims);
            this.IDToChunk = updated;
        }
        return claims;
    }

    public void addClaim(int id, FLocation location) {
        if (id == 0) {
            removeClaim(location);
            return;
        }
        long mort = Morton.of(location);
        int former = this.setId(location.x(), location.z(), id);
        if (former != id) {
            this.removeFromClaims(former, mort);
            getOrCreateClaims(id).add(mort);
        }
        chunkToInhabitated.remove(mort);
        if (location.loaded()) {
            chunkToInhabitated.put(mort, location.asChunk().getInhabitedTime());
        }
    }

    public void addClaimOnLoad(int id, int x, int z) {
        if (id == 0) {
            return;
        }
        long mort = Morton.of(x, z);
        int former = this.setId(this.regions.computeIfAbsent(regionKey(x, z), _ -> new Region()), regionIndex(x, z), id);
        if (former != id) {
            this.removeFromClaims(former, mort);
            this.IDToChunk.computeIfAbsent(id, _ -> new LongOpenHashSet()).add(mort);
        }
    }

    public void removeClaim(FLocation location) {
        long mort = Morton.of(location);
        this.removeFromClaims(this.setId(location.x(), location.z(), 0), mort);
        chunkToInhabitated.remove(mort);
    }

    private void removeFromClaims(int id, long mort) {
        if (id != 0 && IDToChunk.get(id) instanceof LongSet set) {
            set.remove(mort);
        }
    }

    public void removeAllClaims(int id) {
        LongSet claims = this.IDToChunk.get(id);
        //noinspection ConstantValue
        if (claims == null) {
            return;
        }
        Int2ObjectOpenHashMap<LongSet> updated = new Int2ObjectOpenHashMap<>(this.IDToChunk);
        updated.remove(id);
        this.IDToChunk = updated;
        LongSet emptied = new LongOpenHashSet();
        claims.forEach((long mort) -> {
            int x = Morton.getX(mort);
            int z = Morton.getZ(mort);
            long key = regionKey(x, z);
            Region region = this.regions.get(key);
            this.setId(region, regionIndex(x, z), 0);
            if (region.used == 0) {
                emptied.add(key);
            }
            chunkToInhabitated.remove(mort);
        });
        if (!emptied.isEmpty()) {
            Long2ObjectOpenHashMap<Region> remaining = new Long2ObjectOpenHashMap<>(this.regions);
            emptied.forEach((long key) -> remaining.remove(key));
            this.regions = remaining;
        }
    }

    public List<FLocation> allClaims(int id) {
        LongSet longs = this.IDToChunk.get(id);
        //noinspection ConstantValue
        if (longs == null) {
            return List.of();
        }
        return longs.longStream().mapToObj(mort -> new FLocation(this.worldName, Morton.getX(mort), Morton.getZ(mort))).toList();
    }

    public LongSet allClaimsAsLong(int id) {
        //noinspection ConstantValue
        return this.IDToChunk.get(id) instanceof LongSet ls ? new LongArraySet(ls) : new LongArraySet();
    }

    public Long2IntMap chunkIdMapForSave() {
        Long2IntMap map = new Long2IntOpenHashMap(this.claims);
        this.IDToChunk.int2ObjectEntrySet().forEach(entry -> entry.getValue().forEach((long mort) -> map.put(mort, entry.getIntKey())));
        return map;
    }

    @ApiStatus.AvailableSince("4.7.0")
    public Long2LongMap inhabitedMapForSave() {
        return chunkToInhabitated;
    }

    public Int2ObjectMap<LongList> allClaimsForDynmap() {
        Int2ObjectMap<LongList> newMap = new Int2ObjectOpenHashMap<>();
        this.IDToChunk.int2ObjectEntrySet().forEach(entry -> newMap.put(entry.getIntKey(), new LongArrayList(entry.getValue())));
        return newMap;
    }

    public int idAt(FLocation location) {
        int id = this.idAt(location.x(), location.z());
        return id == 0 ? NO_MATCH : id;
    }

    public int countClaims(int id) {
        return this.IDToChunk.getOrDefault(id, LongSet.of()).size();
    }

    public int countClaims() {
        return this.claims;
    }

    public IntList ids() {
        return new IntArrayList(this.IDToChunk.keySet());
    }

    @ApiStatus.AvailableSince("4.7.0")
    public long inhabited(FLocation location) {
        return this.chunkToInhabitated.getOrDefault(Morton.of(location), -1L);
    }

    @ApiStatus.AvailableSince("4.7.0")
    public void inhabited(FLocation location, long inhabited) {
        long mort = Morton.of(location);
        if (this.idAt(location) != NO_MATCH) {
            this.chunkToInhabitated.put(mort, inhabited);
        }
    }

    @ApiStatus.AvailableSince("4.7.0")
    public void inhabited(long morton, long inhabited) {
        if (this.idAt(Morton.getX(morton), Morton.getZ(morton)) != 0) {
            this.chunkToInhabitated.put(morton, inhabited);
        }
    }
}