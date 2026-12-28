package lk.nexora.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RecoveryCodeGenerator {

    private final SecureRandom random = new SecureRandom();
    private final SecretKeySpec key;

    public RecoveryCodeGenerator(
            @Value("${NEXORA_RECOVERY_CODE_KEY:}") String secret) {

        if (secret.isBlank()) {
            this.key = null;
            return;
        }

        byte[] bytes = Base64.getDecoder().decode(secret);

        if (bytes.length < 32) {
            throw new IllegalArgumentException(
                    "Recovery code key is too short"
            );
        }

        this.key = new SecretKeySpec(bytes, "HmacSHA256");
    }

    public boolean isConfigured() {
        return key != null;
    }

    public String generate() {
        return String.format(
                Locale.ROOT,
                "%06d",
                random.nextInt(1_000_000)
        );
    }

    public String hash(UUID challengeId, String code) {

        if (!isConfigured()) {
            throw new IllegalStateException(
                    "Recovery code key is not configured"
            );
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);

            byte[] result = mac.doFinal(
                    (challengeId + ":" + code)
                            .getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(result);

        } catch (Exception error) {
            throw new IllegalStateException(
                    "Unable to protect recovery code",
                    error
            );
        }
    }

    public boolean matches(
            UUID challengeId,
            String code,
            String expectedHash) {

        return MessageDigest.isEqual(
                HexFormat.of().parseHex(hash(challengeId, code)),
                HexFormat.of().parseHex(expectedHash)
        );
    }
}