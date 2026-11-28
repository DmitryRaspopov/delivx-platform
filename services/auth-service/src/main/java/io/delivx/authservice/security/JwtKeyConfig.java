package io.delivx.authservice.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.ssl.SslBundle;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.security.KeyStore;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Objects;

@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class JwtKeyConfig {
    @Bean
    public JwtKeyPair jwtKeyPair(SslBundles sslBundles) throws Exception {
        SslBundle bundle = sslBundles.getBundle("jwt");
        KeyStore keyStore = Objects.requireNonNull(
                bundle.getStores().getKeyStore(),
                "KeyStore in 'jwt' SSL bundle must not be null"
        );

        String alias = bundle.getKey().getAlias();
        String password = bundle.getKey().getPassword();
        char[] keyPassword = password != null ? password.toCharArray() : new char[0];

        RSAPrivateKey privateKey = (RSAPrivateKey) keyStore.getKey(alias, keyPassword);
        RSAPublicKey publicKey = (RSAPublicKey) keyStore.getCertificate(alias).getPublicKey();

        return new JwtKeyPair(privateKey, publicKey);
    }

    public record JwtKeyPair(
            RSAPrivateKey privateKey,
            RSAPublicKey publicKey
    ) {
    }
}
