package lat.vex.motion.core.feature.pots;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.Set;
import lat.vex.motion.core.config.settings.PotFillSettings;
import org.bukkit.permissions.Permissible;
import org.junit.jupiter.api.Test;

class PotFillPermissionTest {

    private static final String DEFAULT = PotFillSettings.DEFAULT_PERMISSION;

    @Test
    void theDefaultIsTheVexMotionNode() {
        assertTrue(DEFAULT.equals("vexmotion.pots.fill"));
        assertTrue(PotFillCommand.permitted(holding("vexmotion.pots.fill"), DEFAULT));
    }

    @Test
    void earlierNodesPassWhileTheDefaultIsInUse() {
        assertTrue(PotFillCommand.permitted(holding("mental.pots.fill"), DEFAULT));
        assertTrue(PotFillCommand.permitted(holding("battlemotion.pots.fill"), DEFAULT));
        assertFalse(PotFillCommand.permitted(holding(), DEFAULT));
    }

    @Test
    void aCustomNodeIsCheckedExactly() {
        assertTrue(PotFillCommand.permitted(holding("server.kit.pots"), "server.kit.pots"));
        assertFalse(PotFillCommand.permitted(holding("mental.pots.fill"), "server.kit.pots"));
    }

    private static Permissible holding(String... nodes) {
        Set<String> granted = Set.of(nodes);
        return (Permissible) Proxy.newProxyInstance(
                PotFillPermissionTest.class.getClassLoader(), new Class[]{Permissible.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "hasPermission":
                            return args[0] instanceof String node && granted.contains(node);
                        case "hashCode":
                            return System.identityHashCode(proxy);
                        case "equals":
                            return proxy == args[0];
                        case "toString":
                            return "Permissible" + granted;
                        default:
                            return method.getReturnType() == boolean.class ? Boolean.FALSE : null;
                    }
                });
    }
}
