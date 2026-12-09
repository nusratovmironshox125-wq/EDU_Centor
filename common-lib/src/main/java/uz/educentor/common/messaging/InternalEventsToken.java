package uz.educentor.common.messaging;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * Shared secret that proves an event delivery comes from another EDU_Centor service. By default it is derived
 * from the JWT secret every service already has (HMAC-SHA256), so no extra {@code .env} value is needed and the
 * JWT secret itself never travels over the network.
 */
public final class InternalEventsToken {

    private static final String ALGORITHM = "HmacSHA256";
    private static final String PURPOSE = "edu-centor/internal-events/v1";

    private final String value;

    private InternalEventsToken(String value) {
        this.value = value;
    }

    /**
     * @param explicit  {@code educentor.events.token}; used as is when not blank
     * @param jwtSecret {@code educentor.jwt.secret}
     */
    public static InternalEventsToken of(String explicit, String jwtSecret) {
        if (explicit != null && !explicit.isBlank()) {
            return new InternalEventsToken(explicit);
        }
        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalStateException("Set JWT_SECRET (or educentor.events.token) for internal event delivery");
        }
        return new InternalEventsToken(derive(jwtSecret));
    }

    public String value() {
        return value;
    }

    public boolean matches(String candidate) {
        return candidate != null && MessageDigest.isEqual(
                value.getBytes(StandardCharsets.UTF_8), candidate.getBytes(StandardCharsets.UTF_8));
    }

    private static String derive(String jwtSecret) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), ALGORITHM));
            byte[] digest = mac.doFinal(PURPOSE.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HmacSHA256 is not available", ex);
        }
    }

    @Override
    public String toString() {
        return "InternalEventsToken[****]";
    }
}
