package org.example.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JwtKeyConfigurationTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void loadsRsaPemFilesAndCreatesMatchingEncoderAndDecoder() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair generatedKeyPair = generator.generateKeyPair();

        Path privateKeyFile = temporaryDirectory.resolve("private.pem");
        Path publicKeyFile = temporaryDirectory.resolve("public.pem");
        Files.writeString(privateKeyFile, pem("PRIVATE KEY", generatedKeyPair.getPrivate().getEncoded()));
        Files.writeString(publicKeyFile, pem("PUBLIC KEY", generatedKeyPair.getPublic().getEncoded()));

        JwtProperties properties = new JwtProperties();
        properties.setPrivateKeyLocation(privateKeyFile.toUri().toString());
        properties.setPublicKeyLocation(publicKeyFile.toUri().toString());
        JwtKeyConfiguration configuration = new JwtKeyConfiguration();
        JwtKeyConfiguration.RsaKeyPair keyPair = configuration.jwtRsaKeyPair(
                properties,
                new DefaultResourceLoader());

        Instant now = Instant.now();
        String token = configuration.jwtEncoder(keyPair, properties)
                .encode(JwtEncoderParameters.from(
                        JwsHeader.with(SignatureAlgorithm.RS256).keyId(properties.getKeyId()).build(),
                        JwtClaimsSet.builder()
                                .issuer(properties.getIssuer())
                                .issuedAt(now)
                                .expiresAt(now.plusSeconds(60))
                                .subject("42")
                                .claim("role", "ADMIN")
                                .build()))
                .getTokenValue();

        assertEquals("42", configuration.jwtDecoder(keyPair, properties).decode(token).getSubject());
    }

    private String pem(String keyType, byte[] encodedKey) {
        String encoded = Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(encodedKey);
        return "-----BEGIN " + keyType + "-----\n" + encoded + "\n-----END " + keyType + "-----\n";
    }
}
