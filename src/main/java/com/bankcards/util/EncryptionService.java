package com.bankcards.util;

public interface EncryptionService {
    String encrypt(String value);
    String decrypt(String value);
}
