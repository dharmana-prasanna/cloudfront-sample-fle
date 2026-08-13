package com.example.fle.crypto;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.PrivateKey;

public class FilePrivateKeySource implements PrivateKeySource {

    private final Path path;

    public FilePrivateKeySource(Path path) {
        this.path = path;
    }

    @Override
    public PrivateKey load() {
        try {
            String pem = Files.readString(path, StandardCharsets.UTF_8);
            return PemKeyParser.parsePkcs8PrivateKey(pem);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to read private key from " + path, e);
        }
    }
}
