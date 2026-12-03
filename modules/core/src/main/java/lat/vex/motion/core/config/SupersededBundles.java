package lat.vex.motion.core.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.Set;

/**
 * Every bundled rules-bundle revision that a later round corrected, exactly as it
 * shipped — the third member of the RAW-BYTE supersession family, alongside the
 * kernel's {@code SupersededPresets} (knockback profiles) and
 * {@link SupersededEffectsPresets} (Combat Effects presets), carrying the identical
 * contract: a bundle file on disk that is byte-identical (after newline
 * normalization) to one of these was never edited by the owner — it is the old
 * bundle verbatim, and {@link ConfigStore} upgrades it in place to the corrected
 * bundle. A file that differs in ANYTHING — a value, a comment, whitespace — is an
 * owner edit and is never touched.
 *
 * <p>The archive was empty at 2.8.x, when the {@code ct8c}/{@code signature}/
 * {@code vanilla} bundles first shipped. Its first entries arrived with the rename
 * to VexMotion: a pristine install upgrades in place on its next boot, an edited
 * bundle keeps its edits. A new archived hash is added here (with a provenance
 * comment) the same round the bundle changes.</p>
 */
public final class SupersededBundles {

    /**
     * SHA-256 hex of every superseded bundled revision's newline-normalized text,
     * keyed by bundle stem — add the old revision's hash here the same round the
     * {@code bundles/*.yml} resource changes. The first entries are the
     * 1.0.0-beta.1 bundles, shipped under the earlier name Battle Motion: same
     * module maps, but their comments and descriptions still named Mental. The
     * verbatim texts live under the {@code superseded-rules-bundles/} test resources.
     */
    private static final Map<String, Set<String>> ARCHIVED_HASHES = Map.of(
            "ct8c", Set.of(
                    "d8e0770af6880c5acd06a4f6d8d6b8d4a452b04aeda8abbbab72d1461b8dbfa6"), // ct8c@1.0.0-beta.1
            "signature", Set.of(
                    "5aafb2bc8a66119b0fc42d29ce4d6bb21337153bc30798111a001676d028bdad"), // signature@1.0.0-beta.1
            "vanilla", Set.of(
                    "ed19fe1dfaac36593090c5c33de2c35dfe4b5be35cb397e010f9ff9458f24ec5")); // vanilla@1.0.0-beta.1

    private SupersededBundles() {}

    /**
     * Whether {@code fileText} is byte-identical (newline-normalized) to a
     * superseded bundled revision of {@code bundle}.
     */
    public static boolean isSupersededBundleText(String bundle, String fileText) {
        Set<String> hashes = ARCHIVED_HASHES.get(bundle);
        if (hashes == null || fileText == null) {
            return false;
        }
        String normalized = fileText.replace("\r\n", "\n").replace('\r', '\n');
        return hashes.contains(sha256Hex(normalized));
    }

    /**
     * The archived hash set for {@code bundle} (empty when none) — test seam for the
     * completeness guard, which asserts these exactly equal the recomputed hashes of
     * the texts under {@code superseded-rules-bundles/}.
     */
    static Set<String> archivedHashes(String bundle) {
        return ARCHIVED_HASHES.getOrDefault(bundle, Set.of());
    }

    private static String sha256Hex(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(text.getBytes(StandardCharsets.UTF_8));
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
