package ru.mirea.visitpass.android.security;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class TokenStorage {

    public static class KeyLostException extends Exception {
        public KeyLostException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String ALIAS = "visitpass_refresh";
    private static final String PREFS = "visitpass_tokens";
    private static final String KEY_REFRESH = "refresh";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_IV_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;

    private final SharedPreferences prefs;

    public TokenStorage(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public synchronized void save(String refreshToken) throws Exception {
        SecretKey key = getOrCreateKey();
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, key);
        byte[] encrypted = cipher.doFinal(refreshToken.getBytes("UTF-8"));
        String encoded = Base64.encodeToString(combine(cipher.getIV(), encrypted), Base64.NO_WRAP);
        prefs.edit().putString(KEY_REFRESH, encoded).apply();
    }

    public synchronized String load() throws KeyLostException {
        String encoded = prefs.getString(KEY_REFRESH, null);
        if (encoded == null) {
            return null;
        }
        try {
            return decrypt(encoded);
        } catch (KeyLostException e) {
            clear();
            throw e;
        } catch (Exception e) {
            clear();
            throw new KeyLostException("Cannot decrypt stored token", e);
        }
    }

    private String decrypt(String encoded) throws Exception {
        SecretKey key = getKey();
        if (key == null) {
            throw new KeyLostException("Keystore key missing", null);
        }
        byte[] combined = Base64.decode(encoded, Base64.NO_WRAP);
        if (combined.length <= GCM_IV_BYTES) {
            throw new KeyLostException("Stored token too short", null);
        }
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, combined, 0, GCM_IV_BYTES));
        byte[] encrypted = new byte[combined.length - GCM_IV_BYTES];
        System.arraycopy(combined, GCM_IV_BYTES, encrypted, 0, encrypted.length);
        return new String(cipher.doFinal(encrypted), "UTF-8");
    }

    private static byte[] combine(byte[] iv, byte[] encrypted) {
        byte[] combined = new byte[GCM_IV_BYTES + encrypted.length];
        System.arraycopy(iv, 0, combined, 0, GCM_IV_BYTES);
        System.arraycopy(encrypted, 0, combined, GCM_IV_BYTES, encrypted.length);
        return combined;
    }

    public synchronized void clear() {
        prefs.edit().remove(KEY_REFRESH).apply();
    }

    private SecretKey getKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
        keyStore.load(null);
        return (SecretKey) keyStore.getKey(ALIAS, null);
    }

    private SecretKey getOrCreateKey() throws Exception {
        SecretKey key = getKey();
        if (key != null) {
            return key;
        }
        KeyGenerator generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
        generator.init(new KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build());
        return generator.generateKey();
    }
}
