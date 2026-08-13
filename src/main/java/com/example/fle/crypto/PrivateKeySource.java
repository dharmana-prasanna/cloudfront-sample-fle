package com.example.fle.crypto;

import java.security.PrivateKey;

public interface PrivateKeySource {

    PrivateKey load();
}
