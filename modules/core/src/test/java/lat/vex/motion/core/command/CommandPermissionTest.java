package lat.vex.motion.core.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.permissions.Permissible;
import org.junit.jupiter.api.Test;

/**
 * The rename to VexMotion must not cost any server its existing grants: the new
 * {@code vexmotion.*} nodes are checked first, then the Battle Motion and Mental ones,
 * and plugin.yml keeps the old command names as aliases and the old nodes as parents
 * of the new ones.
 */
class CommandPermissionTest {

    @Test
    void theNewNodeIsEnough() {
        assertTrue(VexMotionCommand.allowed(holding("vexmotion.command.use"), VexMotionCommand.USE_PERMISSION));
    }

    @Test
    void battleMotionGrantsKeepWorking() {
        Permissible admin = holding("battlemotion.command.reload");
        assertTrue(VexMotionCommand.allowed(admin, VexMotionCommand.RELOAD_PERMISSION));
        assertFalse(VexMotionCommand.allowed(admin, VexMotionCommand.USE_PERMISSION));
    }

    @Test
    void mentalGrantsKeepWorking() {
        assertTrue(VexMotionCommand.allowed(holding("mental.command.debug"), VexMotionCommand.DEBUG_PERMISSION));
    }

    @Test
    void theClientsListHasItsOwnNodeUnderTheWildcard() throws Exception {
        assertTrue(VexMotionCommand.allowed(holding("vexmotion.command.clients"), VexMotionCommand.CLIENTS_PERMISSION));
        assertFalse(VexMotionCommand.allowed(holding("vexmotion.command.use"), VexMotionCommand.CLIENTS_PERMISSION));
        YamlConfiguration yml = pluginYml();
        assertTrue(yml.getBoolean("permissions.vexmotion.*.children.vexmotion.command.clients"));
        assertEquals("op", yml.getString("permissions.vexmotion.command.clients.default"));
    }

    @Test
    void nothingGrantedMeansRefused() {
        Permissible nobody = holding();
        assertFalse(VexMotionCommand.allowed(nobody, VexMotionCommand.USE_PERMISSION));
        assertFalse(VexMotionCommand.allowed(nobody, VexMotionCommand.RELOAD_PERMISSION));
        assertFalse(VexMotionCommand.allowed(nobody, VexMotionCommand.DEBUG_PERMISSION));
        assertFalse(VexMotionCommand.allowed(nobody, VexMotionCommand.CLIENTS_PERMISSION));
    }

    @Test
    void pluginYmlKeepsTheOldNamesWorking() throws Exception {
        YamlConfiguration yml = pluginYml();
        assertEquals("VexMotion", yml.getString("name"));
        assertTrue(yml.getStringList("provides").containsAll(List.of("BattleMotion", "Mental")));

        ConfigurationSection command = yml.getConfigurationSection("commands.vexmotion");
        assertNotNull(command, "the main command must be /vexmotion");
        assertTrue(command.getStringList("aliases").containsAll(List.of("battlemotion", "mental", "mtl")));
        assertEquals(VexMotionCommand.USE_PERMISSION, command.getString("permission"));

        for (String suffix : List.of("command.use", "command.reload", "command.debug", "pots.fill")) {
            assertEquals("op", yml.getString("permissions.vexmotion." + suffix + ".default"),
                    "vexmotion." + suffix + " must default to op");
            assertTrue(yml.getBoolean("permissions.vexmotion.*.children.vexmotion." + suffix),
                    "vexmotion.* must grant vexmotion." + suffix);
            for (String legacy : List.of("battlemotion", "mental")) {
                assertTrue(yml.getBoolean("permissions." + legacy + "." + suffix + ".children.vexmotion." + suffix),
                        legacy + "." + suffix + " must still grant vexmotion." + suffix);
                assertEquals("false", yml.getString("permissions." + legacy + "." + suffix + ".default"),
                        "legacy nodes must not grant anything by default");
            }
        }
        assertTrue(yml.getBoolean("permissions.battlemotion.*.children.vexmotion.*"));
        assertTrue(yml.getBoolean("permissions.mental.*.children.vexmotion.*"));
    }

    private static YamlConfiguration pluginYml() throws Exception {
        try (InputStream in = CommandPermissionTest.class.getClassLoader().getResourceAsStream("plugin.yml")) {
            assertNotNull(in, "plugin.yml missing from the test classpath");
            return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }

    /** A permissible that holds exactly {@code nodes} — nothing implied, nothing by default. */
    private static Permissible holding(String... nodes) {
        Set<String> granted = Set.of(nodes);
        return (Permissible) Proxy.newProxyInstance(
                CommandPermissionTest.class.getClassLoader(), new Class[]{Permissible.class},
                (proxy, method, args) -> {
                    if ("hasPermission".equals(method.getName()) && args[0] instanceof String node) {
                        return granted.contains(node);
                    }
                    if ("hashCode".equals(method.getName())) {
                        return System.identityHashCode(proxy);
                    }
                    if ("equals".equals(method.getName())) {
                        return proxy == args[0];
                    }
                    if ("toString".equals(method.getName())) {
                        return "Permissible" + granted;
                    }
                    return method.getReturnType() == boolean.class ? Boolean.FALSE : null;
                });
    }
}
