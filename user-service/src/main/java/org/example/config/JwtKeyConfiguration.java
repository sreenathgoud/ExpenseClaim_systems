package org.example.config;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.example.config.JwtProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Configuration
@Profile("!test")
public class JwtKeyConfiguration {

    @Bean
    RsaKeyPair jwtRsaKeyPair(JwtProperties properties, ResourceLoader resourceLoader)
            throws IOException, GeneralSecurityException {
        validateProperties(properties);
        RSAPrivateKey privateKey = readPrivateKey(resourceLoader, properties.getPrivateKeyLocation());
        RSAPublicKey publicKey = readPublicKey(resourceLoader, properties.getPublicKeyLocation());
        if (!privateKey.getModulus().equals(publicKey.getModulus())) {
            throw new IllegalStateException("JWT private and public keys do not match");
        }
        if (publicKey.getModulus().bitLength() < 2048) {
            throw new IllegalStateException("JWT RSA keys must be at least 2048 bits");
        }
        return new RsaKeyPair(publicKey, privateKey);
    }

    @Bean
    JwtEncoder jwtEncoder(RsaKeyPair keyPair, JwtProperties properties) {
        RSAKey rsaKey = new RSAKey.Builder(keyPair.publicKey())
                .privateKey(keyPair.privateKey())
                .keyID(properties.getKeyId())
                .build();
        JWKSource<SecurityContext> jwkSource = new ImmutableJWKSet<>(new JWKSet(rsaKey));
        return new NimbusJwtEncoder(jwkSource);
    }

    @Bean
    JwtDecoder jwtDecoder(RsaKeyPair keyPair, JwtProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(keyPair.publicKey()).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.getIssuer()));
        return decoder;
    }

    private RSAPrivateKey readPrivateKey(ResourceLoader resourceLoader, String location)
            throws IOException, GeneralSecurityException {
        byte[] keyBytes = readPem(resourceLoader, location, "JWT_PRIVATE_KEY_LOCATION");
        return (RSAPrivateKey) KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(keyBytes));
    }

    private RSAPublicKey readPublicKey(ResourceLoader resourceLoader, String location)
            throws IOException, GeneralSecurityException {
        byte[] keyBytes = readPem(resourceLoader, location, "JWT_PUBLIC_KEY_LOCATION");
        return (RSAPublicKey) KeyFactory.getInstance("RSA")
                .generatePublic(new X509EncodedKeySpec(keyBytes));
    }

    private byte[] readPem(ResourceLoader resourceLoader, String location, String propertyName)
            throws IOException {
        if (location == null || location.isBlank()) {
            throw new IllegalStateException(propertyName + " must point to a PEM key file");
        }
        Resource resource = resourceLoader.getResource(location);
        String pem;
        try (var input = resource.getInputStream()) {
            pem = new String(input.readAllBytes(), StandardCharsets.US_ASCII);
        }
        String base64 = pem.replaceAll("-----BEGIN [^-]+-----", "")
                .replaceAll("-----END [^-]+-----", "")
                .replaceAll("\\s", "");
        try {
            return Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(propertyName + " is not a valid PEM key file", exception);
        }
    }

    private void validateProperties(JwtProperties properties) {
        if (properties.getIssuer() == null || properties.getIssuer().isBlank()) {
            throw new IllegalStateException("JWT issuer must not be blank");
        }
        if (properties.getKeyId() == null || properties.getKeyId().isBlank()) {
            throw new IllegalStateException("JWT key ID must not be blank");
        }
        if (properties.getAccessTokenTtl() == null
                || properties.getAccessTokenTtl().isZero()
                || properties.getAccessTokenTtl().isNegative()) {
            throw new IllegalStateException("JWT access-token TTL must be positive");
        }
    }

    record RsaKeyPair(RSAPublicKey publicKey, RSAPrivateKey privateKey) {
    }
}
