package io.delivx.authservice.security;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {
    private static final long EXPIRATION_MS = 900_000L;
    private static final String KEY_ID = "test-key-1";
    private static final String ISSUER = "delivx-auth-service";

    private static KeyPair validKeyPair;
    private static KeyPair foreignKeyPair;
    private static JwtService jwtService;

    @BeforeAll
    static void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        validKeyPair = generator.generateKeyPair();
        foreignKeyPair = generator.generateKeyPair();

        JwtProperties properties = new JwtProperties(EXPIRATION_MS, KEY_ID, ISSUER);
        jwtService = new JwtService(
                toJwtKeyPair(validKeyPair),
                properties
        );
    }

    @Test
    void shouldGenerateAndParseValidToken() {
        UUID userId = UUID.randomUUID();
        String email = "dmitry@delivx.io";
        Set<String> roles = Set.of("ROLE_USER");

        String token = jwtService.generateAccessToken(userId, email, roles);
        Optional<JwtService.JwtClaims> result = jwtService.parseToken(token);

        assertThat(token).isNotBlank();
        assertThat(result).isPresent();

        JwtService.JwtClaims claims = result.get();
        assertThat(claims.userId()).isEqualTo(userId);
        assertThat(claims.email()).isEqualTo(email);
        assertThat(claims.roles()).containsExactlyInAnyOrder("ROLE_USER");
    }

    @Test
    void shouldRejectExpiredToken() {
        JwtProperties expiredProperties = new JwtProperties(-10_000L, KEY_ID, ISSUER);
        JwtService expiredJwtService = new JwtService(
                toJwtKeyPair(validKeyPair),
                expiredProperties
        );
        String expiredToken = expiredJwtService.generateAccessToken(
                UUID.randomUUID(), "dmitry@delivx.io", Set.of("ROLE_USER")
        );

        assertThat(jwtService.parseToken(expiredToken)).isEmpty();
    }

    @Test
    void shouldRejectTokenWithInvalidIssuer() {
        JwtProperties foreignIssuerProperties = new JwtProperties(EXPIRATION_MS, KEY_ID, "unknown-issuer");
        JwtService foreignIssuerService = new JwtService(
                toJwtKeyPair(validKeyPair),
                foreignIssuerProperties
        );
        String token = foreignIssuerService.generateAccessToken(
                UUID.randomUUID(), "dmitry@delivx.io", Set.of("ROLE_USER")
        );

        assertThat(jwtService.parseToken(token)).isEmpty();
    }

    @Test
    void shouldRejectTokenSignedWithDifferentKeyPair() {
        JwtProperties properties = new JwtProperties(EXPIRATION_MS, KEY_ID, ISSUER);
        JwtService foreignKeyService = new JwtService(
                toJwtKeyPair(foreignKeyPair),
                properties
        );
        String forgedToken = foreignKeyService.generateAccessToken(
                UUID.randomUUID(), "dmitry@delivx.io", Set.of("ROLE_USER")
        );

        assertThat(jwtService.parseToken(forgedToken)).isEmpty();
    }

    private static JwtKeyConfig.JwtKeyPair toJwtKeyPair(KeyPair keyPair) {
        return new JwtKeyConfig.JwtKeyPair(
                (RSAPrivateKey) keyPair.getPrivate(),
                (RSAPublicKey) keyPair.getPublic()
        );
    }
}
