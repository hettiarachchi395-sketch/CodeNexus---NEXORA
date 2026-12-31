package lk.nexora.auth;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ParentNicHasher {

    private final String secretKey;

    public ParentNicHasher(
        @Value("${NEXORA_PARENT_NIC_KEY:}") String secretKey
    ) {
        this.secretKey = secretKey;
    }

    public boolean looksLikeNic(String rawNic) {

        if (rawNic == null) {
            return false;
        }

        String nic = rawNic.strip()
                .toUpperCase(Locale.ROOT);

        return nic.matches("[0-9]{9}[VX]")
                || nic.matches("[0-9]{12}");
    }

    public String normalize(String rawNic) {

        if (!looksLikeNic(rawNic)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid NIC format"
            );
        }

        String nic = rawNic.strip()
                .toUpperCase(Locale.ROOT);

        if (nic.matches("[0-9]{9}[VX]")) {

            String digits = nic.substring(0, 9);

            return "19"
                    + digits.substring(0, 5)
                    + "0"
                    + digits.substring(5);
        }

        return nic;
    }

    public String hash(String rawNic) {

        String normalizedNic = normalize(rawNic);

        byte[] key;

        try {
            key = Base64.getDecoder().decode(secretKey);

        } catch (IllegalArgumentException e) {
            throw unavailable();
        }

        if (key.length != 32) {
            throw unavailable();
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(
                    new SecretKeySpec(key, "HmacSHA256")
            );

            byte[] hash = mac.doFinal(
                normalizedNic.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (GeneralSecurityException e) {
            throw unavailable();
        }
    }

    private ResponseStatusException unavailable() {

        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Parent identity service unavailable"
        );
    }
}