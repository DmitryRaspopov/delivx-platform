package io.delivx.authservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Service
public class JwtService {
    private static final Logger LOGGER = LoggerFactory.getLogger(JwtService.class);
    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_ROLES = "roles";

    private final JwtKeyConfig.JwtKeyPair jwtKeyPair;
    private final JwtProperties jwtProperties;
    private final JwtParser jwtParser;

    public JwtService(JwtKeyConfig.JwtKeyPair jwtKeyPair, JwtProperties jwtProperties) {
        this.jwtKeyPair = jwtKeyPair;
        this.jwtProperties = jwtProperties;
        this.jwtParser = Jwts.parser()
                .verifyWith(jwtKeyPair.publicKey())
                .requireIssuer(jwtProperties.issuer())
                .build();
    }

    public String generateAccessToken(UUID userId, String email, Collection<String> roles) {
        Instant now = Instant.now();
        Instant expiration = now.plusMillis(jwtProperties.expirationMs());

        return Jwts.builder()
                .header()
                .keyId(jwtProperties.keyId())
                .and()
                .subject(userId.toString())
                .issuer(jwtProperties.issuer())
                .claim(CLAIM_EMAIL, email)
                .claim(CLAIM_ROLES, roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(jwtKeyPair.privateKey(), Jwts.SIG.RS256)
                .compact();
    }

    public Optional<JwtClaims> parseToken(String token) {
        try {
            Claims claims = jwtParser.parseSignedClaims(token).getPayload();
            String subject = claims.getSubject();
            if (subject == null) {
                return Optional.empty();
            }

            UUID userId = UUID.fromString(subject);
            String email = claims.get(CLAIM_EMAIL, String.class);
            List<?> rawRoles = claims.get(CLAIM_ROLES, List.class);
            List<String> roles = rawRoles != null
                    ? rawRoles.stream().map(String::valueOf).toList()
                    : List.of();

            return Optional.of(new JwtClaims(userId, email, roles));
        } catch (JwtException | IllegalArgumentException ex) {
            LOGGER.debug("Invalid or expired JWT token: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    public record JwtClaims(
            UUID userId,
            String email,
            List<String> roles
    ) {
    }
}
