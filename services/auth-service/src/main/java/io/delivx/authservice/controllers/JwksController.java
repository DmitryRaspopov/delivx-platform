package io.delivx.authservice.controllers;

import io.delivx.authservice.security.JwtKeyConfig;
import io.delivx.authservice.security.JwtProperties;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigInteger;
import java.security.interfaces.RSAPublicKey;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
public class JwksController {

    private final JwkSetResponse jwkSet;

    public JwksController(JwtKeyConfig.JwtKeyPair keyPair, JwtProperties jwtProperties) {
        if (!(keyPair.publicKey() instanceof RSAPublicKey rsaPublicKey)) {
            throw new IllegalStateException("Configured public key must be an instance of RSAPublicKey");
        }

        RsaJwk jwk = new RsaJwk(
                "RSA",
                "sig",
                "RS256",
                jwtProperties.keyId(),
                encodeUnsignedBigInt(rsaPublicKey.getModulus()),
                encodeUnsignedBigInt(rsaPublicKey.getPublicExponent())
        );
        this.jwkSet = new JwkSetResponse(List.of(jwk));
    }

    @GetMapping("/.well-known/jwks.json")
    public ResponseEntity<JwkSetResponse> getJwks() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePublic())
                .body(jwkSet);
    }

    private static String encodeUnsignedBigInt(BigInteger value) {
        byte[] bytes = value.toByteArray();
        if (bytes.length > 1 && bytes[0] == 0) {
            bytes = Arrays.copyOfRange(bytes, 1, bytes.length);
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public record JwkSetResponse(List<RsaJwk> keys) {}

    public record RsaJwk(
            String kty,
            String use,
            String alg,
            String kid,
            String n,
            String e
    ) {}
}