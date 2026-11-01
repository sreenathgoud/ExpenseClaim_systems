package org.example.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Configuration
@Profile("!test")
public class ApprovalJwtConfiguration {

    @Bean
    JwtDecoder approvalJwtDecoder(
            ResourceLoader resourceLoader,
            @Value("${app.security.jwt.public-key-location}") String keyLocation,
            @Value("${app.security.jwt.issuer:user-service}") String issuer
    ) throws IOException, GeneralSecurityException {
        RSAPublicKey publicKey = readPublicKey(resourceLoader, keyLocation);
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(publicKey).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(issuer));
        return decoder;
    }

    private RSAPublicKey readPublicKey(ResourceLoader resourceLoader, String keyLocation)
            throws IOException, GeneralSecurityException {
        if (keyLocation == null || keyLocation.isBlank()) {
            throw new IllegalStateException("JWT_PUBLIC_KEY_LOCATION must point to a PEM key file");
        }

        Resource resource = resourceLoader.getResource(keyLocation);
        String pem;
        try (var input = resource.getInputStream()) {
            pem = new String(input.readAllBytes(), StandardCharsets.US_ASCII);
        }
        String base64 = pem.replaceAll("-----BEGIN [^-]+-----", "")
                .replaceAll("-----END [^-]+-----", "")
                .replaceAll("\\s", "");
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("JWT public key is not a valid PEM file", exception);
        }
        RSAPublicKey publicKey = (RSAPublicKey) KeyFactory.getInstance("RSA")
                .generatePublic(new X509EncodedKeySpec(keyBytes));
        if (publicKey.getModulus().bitLength() < 2048) {
            throw new IllegalStateException("JWT RSA public key must be at least 2048 bits");
        }
        return publicKey;
    }
}
