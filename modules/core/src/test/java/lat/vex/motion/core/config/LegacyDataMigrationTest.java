package lat.vex.motion.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LegacyDataMigrationTest {

    @TempDir
    Path plugins;

    @Test
    void copiesTheBattleMotionFolderOnFirstBoot() throws Exception {
        Path legacy = plugins.resolve("BattleMotion");
        Files.createDirectories(legacy.resolve("profiles"));
        Files.writeString(legacy.resolve("config.yml"), "config-version: 4\n");
        Files.writeString(legacy.resolve("profiles/mine.yml"), "name: mine\n");
        Path data = plugins.resolve("VexMotion");

        List<String> log = new ArrayList<>();
        assertTrue(LegacyDataMigration.run(data, log::add));

        assertEquals("config-version: 4\n", Files.readString(data.resolve("config.yml")));
        assertEquals("name: mine\n", Files.readString(data.resolve("profiles/mine.yml")));
        assertEquals("config-version: 4\n", Files.readString(legacy.resolve("config.yml")),
                "the old folder must stay untouched as a backup");
        assertTrue(Files.exists(legacy.resolve("profiles/mine.yml")));
        assertEquals(1, log.size());
        assertTrue(log.get(0).contains("BattleMotion/"), log.get(0));
    }

    @Test
    void prefersBattleMotionOverMental() throws Exception {
        Files.createDirectories(plugins.resolve("Mental"));
        Files.writeString(plugins.resolve("Mental/config.yml"), "from-mental\n");
        Files.createDirectories(plugins.resolve("BattleMotion"));
        Files.writeString(plugins.resolve("BattleMotion/config.yml"), "from-battlemotion\n");
        Path data = plugins.resolve("VexMotion");

        assertTrue(LegacyDataMigration.run(data, m -> {}));
        assertEquals("from-battlemotion\n", Files.readString(data.resolve("config.yml")));
    }

    @Test
    void fallsBackToTheMentalFolder() throws Exception {
        Path legacy = plugins.resolve("Mental");
        Files.createDirectories(legacy);
        Files.writeString(legacy.resolve("config.yml"), "config-version: 3\n");
        Path data = plugins.resolve("VexMotion");

        assertTrue(LegacyDataMigration.run(data, m -> {}));
        assertEquals("config-version: 3\n", Files.readString(data.resolve("config.yml")));
        assertTrue(Files.exists(legacy.resolve("config.yml")), "the old folder must stay untouched");
    }

    @Test
    void aFolderWithAConfigWinsOverAnEmptyNewerOne() throws Exception {
        Files.createDirectories(plugins.resolve("BattleMotion"));
        Files.createDirectories(plugins.resolve("Mental"));
        Files.writeString(plugins.resolve("Mental/config.yml"), "from-mental\n");
        Path data = plugins.resolve("VexMotion");

        assertTrue(LegacyDataMigration.run(data, m -> {}));
        assertEquals("from-mental\n", Files.readString(data.resolve("config.yml")));
    }

    @Test
    void neverOverwritesAnExistingVexMotionConfig() throws Exception {
        Files.createDirectories(plugins.resolve("BattleMotion"));
        Files.writeString(plugins.resolve("BattleMotion/config.yml"), "old\n");
        Path data = plugins.resolve("VexMotion");
        Files.createDirectories(data);
        Files.writeString(data.resolve("config.yml"), "new\n");

        assertFalse(LegacyDataMigration.run(data, m -> {}));
        assertEquals("new\n", Files.readString(data.resolve("config.yml")));
    }

    @Test
    void neverOverwritesFilesAlreadyInTheNewFolder() throws Exception {
        Path legacy = plugins.resolve("BattleMotion");
        Files.createDirectories(legacy);
        Files.writeString(legacy.resolve("config.yml"), "old-config\n");
        Files.writeString(legacy.resolve("pots.yml"), "old-pots\n");
        Path data = plugins.resolve("VexMotion");
        Files.createDirectories(data);
        Files.writeString(data.resolve("pots.yml"), "new-pots\n");

        assertTrue(LegacyDataMigration.run(data, m -> {}));
        assertEquals("old-config\n", Files.readString(data.resolve("config.yml")));
        assertEquals("new-pots\n", Files.readString(data.resolve("pots.yml")));
    }

    @Test
    void doesNothingWithoutALegacyFolder() {
        assertFalse(LegacyDataMigration.run(plugins.resolve("VexMotion"), m -> {}));
        assertFalse(Files.exists(plugins.resolve("VexMotion")));
    }
}
