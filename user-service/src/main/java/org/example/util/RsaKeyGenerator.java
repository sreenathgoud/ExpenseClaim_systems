package org.example.util;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;
import java.nio.file.Files;
import java.nio.file.Path;

public class RsaKeyGenerator {

    public static void main(String[] args) throws Exception {

        // Generate RSA key pair
        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("RSA");

        generator.initialize(2048);

        KeyPair keyPair = generator.generateKeyPair();

        // Convert private key to PEM
        String privateKey = toPem(
                "PRIVATE KEY",
                keyPair.getPrivate().getEncoded()
        );

        // Convert public key to PEM
        String publicKey = toPem(
                "PUBLIC KEY",
                keyPair.getPublic().getEncoded()
        );

        // Create keys directory
        Path directory = Path.of("keys");

        Files.createDirectories(directory);

        // Save keys
        Files.writeString(
                directory.resolve("private.pem"),
                privateKey
        );

        Files.writeString(
                directory.resolve("public.pem"),
                publicKey
        );

        System.out.println("RSA keys generated successfully!");
    }

    private static String toPem(String type, byte[] key) {

        String encoded = Base64.getMimeEncoder(
                64, new byte[]{'\n'}
        ).encodeToString(key);

        return "-----BEGIN " + type + "-----\n"
                + encoded
                + "\n-----END " + type + "-----\n";
    }
}
