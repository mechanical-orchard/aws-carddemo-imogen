package carddemo.web.screen;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * Seals what the application hands to the browser to bring back: the state a page carries in
 * its hidden {@code state} field, and what one screen hands to the next across a redirect. The
 * text is encrypted and authenticated (AES-GCM), so the browser can neither read nor change it,
 * and it travels with the page or the redirect itself; nothing of it is kept on the server.
 *
 * <p>The key exists only while the application runs: after a restart an old page carries no
 * state any more. The Java runtime must offer AES-GCM; the application does not start without it.
 */
@Component
public class PageSeal {

    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecureRandom random = new SecureRandom();
    private final SecretKey key;

    public PageSeal() {
        try {
            Cipher.getInstance(ALGORITHM);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("CardDemo needs a Java runtime that offers the cipher " + ALGORITHM
                    + " (every standard Java runtime does); the security configuration of this one offers none", e);
        }
        key = new SecretKeySpec(randomBytes(32), "AES");
    }

    private byte[] randomBytes(int count) {
        byte[] bytes = new byte[count];
        random.nextBytes(bytes);
        return bytes;
    }

    private static String encode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** The sealed form of a text, safe to put in a form field or a URL. */
    public String seal(String text) {
        try {
            byte[] iv = randomBytes(IV_BYTES);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            byte[] sealed = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
            return encode(ByteBuffer.allocate(iv.length + sealed.length).put(iv).put(sealed).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("page state could not be sealed", e);
        }
    }

    /**
     * The text that was sealed, or empty when the value is missing, altered or not ours. Only
     * the very characters {@link #seal} produced open. The encoding alone would let other
     * spellings of the same bytes through: the last character of a value may carry bits that
     * stand for nothing, and padding may be added after it. Such a value is an altered one.
     */
    public Optional<String> open(String sealed) {
        if (sealed == null || sealed.isEmpty()) {
            return Optional.empty();
        }
        try {
            byte[] bytes = Base64.getUrlDecoder().decode(sealed);
            if (bytes.length <= IV_BYTES || !encode(bytes).equals(sealed)) {
                return Optional.empty();
            }
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES));
            return Optional.of(new String(cipher.doFinal(bytes, IV_BYTES, bytes.length - IV_BYTES), StandardCharsets.UTF_8));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
