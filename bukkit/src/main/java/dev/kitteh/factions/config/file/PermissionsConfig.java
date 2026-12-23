package dev.kitteh.factions.config.file;

import com.google.common.collect.ImmutableMap;
import dev.kitteh.factions.annotation.NoFinalFields;
import dev.kitteh.factions.config.annotation.Comment;
import dev.kitteh.factions.config.annotation.WipeOnReload;
import dev.kitteh.factions.permissible.PermSelector;
import dev.kitteh.factions.permissible.PermSelectorRegistry;
import dev.kitteh.factions.permissible.PermissibleActions;
import dev.kitteh.factions.permissible.Relation;
import dev.kitteh.factions.permissible.Role;
import dev.kitteh.factions.permissible.selector.RelationAtLeastSelector;
import dev.kitteh.factions.permissible.selector.RoleAtLeastSelector;
import dev.kitteh.factions.plugin.AbstractFactionsPlugin;
import org.bukkit.Bukkit;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@NoFinalFields
@SuppressWarnings({"FieldMayBeFinal", "MismatchedQueryAndUpdateOfCollection"})
public class PermissionsConfig {
    @Comment("""
            Actions (like BUILD or DOOR) and selectors (like role-atleast:moderator) available on the documentation site:
            https://factions.support/permissions/""")
    @SuppressWarnings("unused")
    private boolean availableActionsAndSelectorsOnDocs = true;

    @Comment("List actions here to hide from visibility. Comma separated, in quotes.\n" +
            "Defaults and forced perms defined here will still be used.")
    private List<String> hiddenActions = new ArrayList<>();

    private Map<String, Map<String, Boolean>> defaultPermissions = new LinkedHashMap<>();

    @WipeOnReload
    private transient volatile Map<PermSelector, Map<String, Boolean>> defaultPermissionsMap = null;

    private List<String> defaultPermissionsOrder = new ArrayList<>();

    @WipeOnReload
    private transient volatile List<PermSelector> defaultPermissionsOrderList = null;

    private Map<String, Map<String, Boolean>> overridePermissions = new LinkedHashMap<>();

    @WipeOnReload
    private transient volatile Map<PermSelector, Map<String, Boolean>> overridePermissionsMap = null;

    private List<String> overridePermissionsOrder = new ArrayList<>();

    @WipeOnReload
    private transient volatile List<PermSelector> overridePermissionsOrderList = null;

    public PermissionsConfig() {
        this.defaultPermissionsOrder.add(new RoleAtLeastSelector(Role.COLEADER).serialize());
        this.defaultPermissions.put(new RoleAtLeastSelector(Role.COLEADER).serialize(), ImmutableMap.<String, Boolean>builder()
                .put(PermissibleActions.SETHOME.name(), true)
                .put(PermissibleActions.ECONOMY.name(), true)
                .build());

        this.defaultPermissionsOrder.add(new RoleAtLeastSelector(Role.MODERATOR).serialize());
        this.defaultPermissions.put(new RoleAtLeastSelector(Role.MODERATOR).serialize(), ImmutableMap.<String, Boolean>builder()
                .put(PermissibleActions.BAN.name(), true)
                .put(PermissibleActions.INVITE.name(), true)
                .put(PermissibleActions.KICK.name(), true)
                .put(PermissibleActions.LISTCLAIMS.name(), true)
                .put(PermissibleActions.PROMOTE.name(), true)
                .put(PermissibleActions.SETWARP.name(), true)
                .put(PermissibleActions.TERRITORY.name(), true)
                .put(PermissibleActions.TNTWITHDRAW.name(), true)
                .put(PermissibleActions.SHIELD.name(), true)
                .build());

        this.defaultPermissionsOrder.add(new RoleAtLeastSelector(Role.NORMAL).serialize());
        this.defaultPermissions.put(new RoleAtLeastSelector(Role.NORMAL).serialize(), ImmutableMap.<String, Boolean>builder()
                .put(PermissibleActions.FROSTWALK.name(), true)
                .put(PermissibleActions.FLY.name(), true)
                .build()
        );

        this.defaultPermissionsOrder.add(new RoleAtLeastSelector(Role.RECRUIT).serialize());
        this.defaultPermissions.put(new RoleAtLeastSelector(Role.RECRUIT).serialize(), ImmutableMap.<String, Boolean>builder()
                .put(PermissibleActions.BEACON.name(), true)
                .put(PermissibleActions.BUILD.name(), true)
                .put(PermissibleActions.BUTTON.name(), true)
                .put(PermissibleActions.CONTAINER.name(), true)
                .put(PermissibleActions.DESTROY.name(), true)
                .put(PermissibleActions.DOOR.name(), true)
                .put(PermissibleActions.HOME.name(), true)
                .put(PermissibleActions.ITEM.name(), true)
                .put(PermissibleActions.LEVER.name(), true)
                .put(PermissibleActions.PLATE.name(), true)
                .put(PermissibleActions.TNTDEPOSIT.name(), true)
                .put(PermissibleActions.WARP.name(), true)
                .build());

        this.defaultPermissionsOrder.add(new RelationAtLeastSelector(Relation.ALLY).serialize());
        this.defaultPermissions.put(new RelationAtLeastSelector(Relation.ALLY).serialize(), ImmutableMap.<String, Boolean>builder()
                .put(PermissibleActions.BUTTON.name(), true)
                .put(PermissibleActions.DOOR.name(), true)
                .put(PermissibleActions.FLY.name(), true)
                .put(PermissibleActions.LEVER.name(), true)
                .put(PermissibleActions.PLATE.name(), true)
                .build());
    }

    public void cacheSelectors() {
        this.getDefaultPermissions();
        this.getDefaultPermissionsOrder();
        this.getOverridePermissions();
        this.getOverridePermissionsOrder();
    }

    public List<String> getHiddenActions() {
        return hiddenActions;
    }

    public Map<PermSelector, Map<String, Boolean>> getDefaultPermissions() {
        Map<PermSelector, Map<String, Boolean>> result = defaultPermissionsMap;
        if (result == null) {
            result = new LinkedHashMap<>();
            for (Map.Entry<String, Map<String, Boolean>> entry : defaultPermissions.entrySet()) {
                if (!defaultPermissionsOrder.contains(entry.getKey())) {
                    AbstractFactionsPlugin.instance().getLogger().warning("Found '" + entry.getKey() + "' in defaultPermissions but not in defaultPermissionsOrder. Ignoring.");
                    continue;
                }
                result.put(PermSelectorRegistry.create(entry.getKey(), true), entry.getValue());
            }
            if (Bukkit.isPrimaryThread()) {
                defaultPermissionsMap = result;
            }
        }
        return result;
    }

    public List<PermSelector> getDefaultPermissionsOrder() {
        List<PermSelector> result = defaultPermissionsOrderList;
        if (result == null) {
            result = new ArrayList<>();
            for (String selector : defaultPermissionsOrder) {
                if (!defaultPermissions.containsKey(selector)) {
                    AbstractFactionsPlugin.instance().getLogger().warning("Found '" + selector + "' in defaultPermissionsOrder but not in defaultPermissions. Ignoring.");
                    continue;
                }
                result.add(PermSelectorRegistry.create(selector, true));
            }
            if (Bukkit.isPrimaryThread()) {
                defaultPermissionsOrderList = result;
            }
        }
        return result;
    }

    public Map<PermSelector, Map<String, Boolean>> getOverridePermissions() {
        Map<PermSelector, Map<String, Boolean>> result = overridePermissionsMap;
        if (result == null) {
            result = new LinkedHashMap<>();
            for (Map.Entry<String, Map<String, Boolean>> entry : overridePermissions.entrySet()) {
                if (!overridePermissionsOrder.contains(entry.getKey())) {
                    AbstractFactionsPlugin.instance().getLogger().warning("Found '" + entry.getKey() + "' in overridePermissions but not in overridePermissionsOrder. Ignoring.");
                    continue;
                }
                result.put(PermSelectorRegistry.create(entry.getKey(), true), entry.getValue());
            }
            if (Bukkit.isPrimaryThread()) {
                overridePermissionsMap = result;
            }
        }
        return result;
    }

    public List<PermSelector> getOverridePermissionsOrder() {
        List<PermSelector> result = overridePermissionsOrderList;
        if (result == null) {
            result = new ArrayList<>();
            for (String selector : overridePermissionsOrder) {
                if (!overridePermissions.containsKey(selector)) {
                    AbstractFactionsPlugin.instance().getLogger().warning("Found '" + selector + "' in overridePermissionsOrder but not in overridePermissions. Ignoring.");
                    continue;
                }
                result.add(PermSelectorRegistry.create(selector, true));
            }
            if (Bukkit.isPrimaryThread()) {
                overridePermissionsOrderList = result;
            }
        }
        return result;
    }
}
