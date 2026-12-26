package com.tele.auravpn;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyPermanentlyInvalidatedException;
import android.security.keystore.KeyProperties;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.json.JSONObject;

/**
 * Encrypted account storage: AES-GCM with a key in the AndroidKeyStore,
 * IV prepended, file under noBackupFilesDir.
 */
public final class AccountStore implements AccountStorage {
    private static final String ALIAS = "auravpn_accounts";
    private static final String FILE_NAME = "auravpn_accounts.bin";

    private final File file;

    public AccountStore(Context context) {
        this.file = new File(context.getNoBackupFilesDir(), FILE_NAME);
    }

    public boolean exists() {
        return this.file.exists();
    }

    @Override
    public byte[] load() {
        try {
            if (!this.file.exists()) {
                return null;
            }
            byte[] all = Files.readAllBytes(this.file.toPath());
            if (all.length <= 12) {
                return null;
            }
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, all, 0, 12));
            byte[] body = new byte[all.length - 12];
            System.arraycopy(all, 12, body, 0, body.length);
            return cipher.doFinal(body);
        } catch (Exception e) {
            if (e instanceof KeyPermanentlyInvalidatedException) {
                try {
                    this.file.delete();
                } catch (Throwable unused) {
                }
            }
            return null;
        }
    }

    @Override
    public void save(byte[] data) throws IOException {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key());
            byte[] iv = cipher.getIV();
            byte[] encrypted = cipher.doFinal(data);
            byte[] out = new byte[iv.length + encrypted.length];
            System.arraycopy(iv, 0, out, 0, iv.length);
            System.arraycopy(encrypted, 0, out, iv.length, encrypted.length);
            File part = new File(this.file.getParentFile(), this.file.getName() + ".part");
            Files.write(part.toPath(), out);
            try {
                Files.move(part.toPath(), this.file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception unused) {
                Files.move(part.toPath(), this.file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException(e);
        }
    }

    /**
     * Legacy-path read kept for reference: older builds stored the same blob
     * via java.io streams; {@link #load()} above is the canonical one.
     */
    public Accounts readAccounts() {
        byte[] data = load();
        if (data == null) {
            return new Accounts();
        }
        try {
            return Accounts.INSTANCE.fromJson(new JSONObject(new String(data, StandardCharsets.UTF_8)));
        } catch (Exception unused) {
            return new Accounts();
        }
    }

    public void writeAccounts(Accounts accounts) {
        try {
            save(accounts.toJson().toString().getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Could not save the WARP account", e);
        }
    }

    private SecretKey key() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);
        SecretKey key = (SecretKey) keyStore.getKey(ALIAS, null);
        if (key != null) {
            return key;
        }
        KeyGenerator keyGenerator = KeyGenerator.getInstance("AES", "AndroidKeyStore");
        keyGenerator.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build());
        return keyGenerator.generateKey();
    }

    // Kept for the source-compat path used by AccountSource if a plain
    // key-only store is preferred; unused by the encrypted store above.
    static SecretKeySpec rawKey(byte[] key) {
        return new SecretKeySpec(key, "AES");
    }
}
