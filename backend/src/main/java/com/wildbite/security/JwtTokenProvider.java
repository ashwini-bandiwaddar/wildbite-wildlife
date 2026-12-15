package com.wildbite.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wildbite.model.User;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Issues and verifies HMAC-SHA256 JWT tokens with logout revocation support.
 */
@Component
public class JwtTokenProvider {

    private static final Logger log = LoggerFactory.getLogger(JwtTokenProvider.class);
    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";

    private final byte[] secretBytes;
    private final long expirationMs;
    private final ObjectMapper objectMapper;
    private final Map<String, Long> revokedTokens = new ConcurrentHashMap<>();

    public JwtTokenProvider(
            @Value("${app.jwt.secret:}") String configuredSecret,
            @Value("${app.jwt.expiration-ms:86400000}") long expirationMs,
            ObjectMapper objectMapper
    ) {
        this.expirationMs = expirationMs;
        this.objectMapper = objectMapper;
        if (configuredSecret != null && configuredSecret.trim().length() >= 32) {
            this.secretBytes = configuredSecret.trim().getBytes(StandardCharsets.UTF_8);
        } else {
            byte[] randomKey = new byte[32];
            new SecureRandom().nextBytes(randomKey);
            this.secretBytes = randomKey;
            log.info("WILDBITE_JWT_SECRET not configured; generated ephemeral runtime signing key.");
        }
    }

    public String generateToken(User user) {
        long nowSec = Instant.now().getEpochSecond();
        long expSec = nowSec + (expirationMs / 1000L);

        Map<String, Object> payload = Map.of(
                "sub", user.getEmail(),
                "uid", user.getId(),
                "role", user.getRole().getName(),
                "iat", nowSec,
                "exp", expSec
        );

        try {
            String headerEncoded = base64UrlEncode(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
            String payloadEncoded = base64UrlEncode(objectMapper.writeValueAsBytes(payload));
            String signingInput = headerEncoded + "." + payloadEncoded;
            String signature = base64UrlEncode(hmacSha256(signingInput));
            return signingInput + "." + signature;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate authentication token", ex);
        }
    }

    public TokenClaims validateAndParse(String token) {
        if (token == null || token.isBlank() || isRevoked(token)) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return null;
        }
        try {
            String signingInput = parts[0] + "." + parts[1];
            byte[] expectedSig = hmacSha256(signingInput);
            byte[] actualSig = Base64.getUrlDecoder().decode(parts[2]);
            if (!MessageDigest.isEqual(expectedSig, actualSig)) {
                return null;
            }
            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
            Map<String, Object> claims = objectMapper.readValue(payloadBytes, new TypeReference<>() {});
            long exp = ((Number) claims.get("exp")).longValue();
            if (Instant.now().getEpochSecond() >= exp) {
                return null;
            }
            Long userId = ((Number) claims.get("uid")).longValue();
            String email = String.valueOf(claims.get("sub"));
            String role = String.valueOf(claims.get("role"));
            return new TokenClaims(userId, email, role, exp);
        } catch (Exception ex) {
            return null;
        }
    }

    public void revokeToken(String token) {
        TokenClaims claims = validateAndParse(token);
        if (claims != null) {
            revokedTokens.put(token, claims.expiresAtEpochSec());
            purgeExpiredRevocations();
        }
    }

    private boolean isRevoked(String token) {
        Long exp = revokedTokens.get(token);
        if (exp == null) {
            return false;
        }
        if (Instant.now().getEpochSecond() >= exp) {
            revokedTokens.remove(token);
            return false;
        }
        return true;
    }

    private void purgeExpiredRevocations() {
        long now = Instant.now().getEpochSecond();
        revokedTokens.entrySet().removeIf(entry -> entry.getValue() <= now);
    }

    private byte[] hmacSha256(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }

    private String base64UrlEncode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public record TokenClaims(Long userId, String email, String role, long expiresAtEpochSec) {
    }
}
