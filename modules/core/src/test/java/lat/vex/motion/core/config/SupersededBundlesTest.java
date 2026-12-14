package lat.vex.motion.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * The rules-bundle supersession contract. The archived revisions are stored
 * verbatim under {@code superseded-rules-bundles/} (the 1.0.0-beta.1 files): each must be recognised in LF and CRLF, every archived hash
 * must have its text, and — most importantly — no CURRENT bundle may be recognised
 * as superseded (that would make it upgrade to itself forever).
 */
class SupersededBundlesTest {

    private static String resource(String classpath) {
        try (InputStream stream = SupersededBundlesTest.class.getClassLoader()
                .getResourceAsStream(classpath)) {
            assertNotNull(stream, () -> "missing test resource: " + classpath);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    /** Every archived revision, oldest first. */
    private static final List<String> REVISIONS = List.of("1.0.0-beta.1", "1.1.0");

    private static String archived(String bundle) {
        return archived(bundle, "1.0.0-beta.1");
    }

    private static String archived(String bundle, String revision) {
        return resource("superseded-rules-bundles/" + bundle + "@" + revision + ".yml");
    }

    @Test
    void noCurrentBundleIsRecognisedAsSuperseded() {
        // The self-upgrade-loop guard: a current bundle must never hash-match an
        // archived revision.
        for (String bundle : ConfigStore.BUNDLED_BUNDLES) {
            String current = resource("bundles/" + bundle + ".yml");
            assertFalse(SupersededBundles.isSupersededBundleText(bundle, current),
                    () -> "the current " + bundle + " bundle must NOT be a superseded revision");
        }
    }

    @Test
    void theArchivedBundlesAreRecognisedInLfAndCrlf() {
        for (String bundle : ConfigStore.BUNDLED_BUNDLES) {
            for (String revision : REVISIONS) {
                String text = archived(bundle, revision);
                assertTrue(SupersededBundles.isSupersededBundleText(bundle, text),
                        () -> "the " + revision + " " + bundle + " bundle must be recognised as superseded");
                assertTrue(SupersededBundles.isSupersededBundleText(bundle, text.replace("\n", "\r\n")),
                        () -> "the " + revision + " " + bundle
                                + " bundle must still match after CRLF normalization");
            }
        }
    }

    @Test
    void anArchivedBundleOnlyMatchesItsOwnName() {
        assertFalse(SupersededBundles.isSupersededBundleText("vanilla", archived("signature")));
        assertFalse(SupersededBundles.isSupersededBundleText("ct8c", archived("vanilla")));
    }

    @Test
    void everyArchivedHashHasItsTextInTheArchive() {
        for (String bundle : ConfigStore.BUNDLED_BUNDLES) {
            Set<String> expected = new TreeSet<>();
            for (String revision : REVISIONS) {
                expected.add(sha256Hex(archived(bundle, revision)));
            }
            assertEquals(expected,
                    new TreeSet<>(SupersededBundles.archivedHashes(bundle)),
                    () -> "the archived " + bundle + " text must reproduce exactly the class's hash set");
        }
    }

    @Test
    void garbageNullAndUnknownBundlesAreRejected() {
        assertFalse(SupersededBundles.isSupersededBundleText("ct8c", "display-name: X\n"),
                "arbitrary text must never match");
        assertFalse(SupersededBundles.isSupersededBundleText("ct8c", null),
                "null text must never match");
        assertFalse(SupersededBundles.isSupersededBundleText("nope", "anything\n"),
                "an unknown bundle name must never match");
    }

    private static String sha256Hex(String text) {
        try {
            String normalized = text.replace("\r\n", "\n").replace('\r', '\n');
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(normalized.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hex.append(Character.forDigit((b >> 4) & 0xF, 16));
                hex.append(Character.forDigit(b & 0xF, 16));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 unavailable", impossible);
        }
    }
}
