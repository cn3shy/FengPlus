package com.fengplus.shop.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MailSecretCipherTest {

    @Test
    void encryptsWithRandomIvAndDecrypts() {
        MailSecretCipher cipher = new MailSecretCipher("", "unit-test-secret");

        String first = cipher.encrypt("smtp-authorization-code");
        String second = cipher.encrypt("smtp-authorization-code");

        assertNotEquals("smtp-authorization-code", first);
        assertNotEquals(first, second);
        assertEquals("smtp-authorization-code", cipher.decrypt(first));
        assertEquals("smtp-authorization-code", cipher.decrypt(second));
    }

    @Test
    void rejectsCiphertextWhenKeyChanges() {
        MailSecretCipher first = new MailSecretCipher("key-a", "fallback");
        MailSecretCipher second = new MailSecretCipher("key-b", "fallback");
        String encrypted = first.encrypt("secret");

        assertThrows(IllegalStateException.class, () -> second.decrypt(encrypted));
    }
}
