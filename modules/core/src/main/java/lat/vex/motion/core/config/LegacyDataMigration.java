package lat.vex.motion.core.config;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;
import java.util.function.Consumer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One-time carry-over of a previous installation's data folder.
 *
 * <p>VexMotion keeps its files in {@code plugins/VexMotion/}. A server that previously
 * ran the plugin under its earlier name (Battle Motion, {@code plugins/BattleMotion/}) or
 * ran upstream Mental ({@code plugins/Mental/}) has its configuration in that folder. On
 * the first boot with no VexMotion configuration yet, the most recent of those folders
 * is COPIED (never moved or deleted — the old folder stays untouched as a backup) so the
 * admin keeps their profiles, presets and settings. Once {@code plugins/VexMotion/config.yml}
 * exists this is a no-op, and a file already present in the new folder is never
 * overwritten.</p>
 */
public final class LegacyDataMigration {

    /** Earlier data-folder names, newest first: Battle Motion, then upstream Mental. */
    public static final List<String> LEGACY_FOLDERS = List.of("BattleMotion", "Mental");

    private LegacyDataMigration() {}

    /**
     * Copies the newest legacy folder found next to {@code dataDir} into it, when
     * {@code dataDir} holds no {@code config.yml} yet. A legacy folder that has a
     * {@code config.yml} wins over one that does not.
     *
     * @return {@code true} when files were copied
     */
    public static boolean run(@NotNull Path dataDir, @NotNull Consumer<String> log) {
        Path target = dataDir.toAbsolutePath();
        Path pluginsDir = target.getParent();
        if (pluginsDir == null || Files.exists(target.resolve("config.yml"))) {
            return false;
        }
        Path legacy = pickSource(pluginsDir, target);
        if (legacy == null) {
            return false;
        }
        try {
            copyTree(legacy, target);
            log.accept("Copied the existing configuration from " + legacy.getFileName()
                    + "/ to " + target.getFileName() + "/ (the old folder was left untouched as a backup).");
            return true;
        } catch (IOException e) {
            log.accept("Could not copy the configuration from " + legacy.getFileName()
                    + "/ (" + e.getMessage() + ") — starting with fresh defaults.");
            return false;
        }
    }

    private static @Nullable Path pickSource(@NotNull Path pluginsDir, @NotNull Path target) {
        Path firstDirectory = null;
        for (String name : LEGACY_FOLDERS) {
            Path candidate = pluginsDir.resolve(name);
            if (candidate.equals(target) || !Files.isDirectory(candidate)) {
                continue;
            }
            if (Files.exists(candidate.resolve("config.yml"))) {
                return candidate;
            }
            if (firstDirectory == null) {
                firstDirectory = candidate;
            }
        }
        return firstDirectory;
    }

    private static void copyTree(Path from, Path to) throws IOException {
        Files.walkFileTree(from, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(to.resolve(from.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Path dest = to.resolve(from.relativize(file).toString());
                if (!Files.exists(dest)) {
                    Files.copy(file, dest, StandardCopyOption.COPY_ATTRIBUTES);
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
