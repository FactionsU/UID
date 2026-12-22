package dev.kitteh.factions.data.json;

import dev.kitteh.factions.plugin.AbstractFactionsPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.jspecify.annotations.NullMarked;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import java.util.logging.Level;

@NullMarked
public class JsonSaver {
    /// Per-file write state.
    private static final class FileState {
        private final Lock lock = new ReentrantLock();
        /// Sequence number of the latest requested write.
        private final AtomicLong requested = new AtomicLong();
        /// Sequence number of the latest completed write. Guarded by {@link #lock}.
        private long written;
    }

    private static final ConcurrentHashMap<String, FileState> states = new ConcurrentHashMap<>();

    /// Writes content to the path, either now or on an async task.
    ///
    /// Safe to call from any thread. Writes to the same path are numbered in call order,
    /// and writes that start after a newer one has finished are skipped, so an old async
    /// snapshot can never replace newer data (such as the sync save at shutdown). That ordering
    /// only holds between calls made on one thread, which is how the plugin saves (main thread).
    public static void write(Path path, Supplier<String> content, boolean sync) {
        final FileState state = states.computeIfAbsent(path.toAbsolutePath().toString(), _ -> new FileState());
        final long sequence = state.requested.incrementAndGet();

        if (sync) {
            write(state, sequence, path, content);
        } else {
            new BukkitRunnable() {
                @Override
                public void run() {
                    write(state, sequence, path, content);
                }
            }.runTaskAsynchronously(AbstractFactionsPlugin.instance());
        }
    }

    static void copyDamaged(Path path, Exception cause) {
        Path data = path.toAbsolutePath().getParent();
        Path copy = data.resolve("damaged-" + DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss").format(LocalDateTime.now()));
        try {
            Files.createDirectories(copy);
            try (DirectoryStream<Path> files = Files.newDirectoryStream(data, "*.json")) {
                for (Path file : files) {
                    Files.copy(file, copy.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } catch (IOException e) {
            e.addSuppressed(cause);
            throw new UncheckedIOException("Failed to load " + path + " and could not copy the data files to " + copy + ". Not continuing, to avoid overwriting them.", e);
        }
        AbstractFactionsPlugin.instance().getLogger().log(Level.SEVERE, "Failed to load " + path + ". Continuing without the data that could not be read. All data files were first copied to " + copy, cause);
    }

    private static void write(FileState state, long sequence, Path path, Supplier<String> content) {
        state.lock.lock();
        try {
            if (sequence < state.written) {
                return; // A newer write already landed
            }
            Path temp = path.resolveSibling(path.getFileName() + ".tmp");
            Files.writeString(temp, content.get());
            try {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
            state.written = sequence;
        } catch (IOException e) {
            AbstractFactionsPlugin.instance().getLogger().log(Level.SEVERE, "Failed to write file " + path.toAbsolutePath(), e);
        } finally {
            state.lock.unlock();
        }
    }
}
