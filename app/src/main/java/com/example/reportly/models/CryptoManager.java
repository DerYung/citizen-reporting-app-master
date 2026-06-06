package com.example.reportly.models;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Continuation;
import com.google.android.gms.tasks.Task;
import com.google.firebase.functions.FirebaseFunctions;
import com.google.firebase.functions.HttpsCallableResult;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages encryption and decryption using Firebase Cloud Functions.
 * This allows data to be encrypted/decrypted across different devices/users
 * using a shared secret key stored securely on the server.
 */
public class CryptoManager {
    private final FirebaseFunctions functions;

    public CryptoManager() {
        // Initialize Firebase Functions (using Asia Southeast 1 region as defined in deployment)
        functions = FirebaseFunctions.getInstance("asia-southeast1");
    }

    /**
     * Encrypts plain text using server-side encryption.
     * Returns a Task that resolves to the encrypted string (Base64).
     */
    public Task<String> encryptAsync(String plainText) {
        Map<String, Object> data = new HashMap<>();
        data.put("text", plainText);

        return functions.getHttpsCallable("encryptText")
                .call(data)
                .continueWith(new Continuation<HttpsCallableResult, String>() {
                    @Override
                    public String then(@NonNull Task<HttpsCallableResult> task) throws Exception {
                        Map<String, Object> result = (Map<String, Object>) task.getResult().getData();
                        return (String) result.get("encrypted");
                    }
                });
    }

    /**
     * Decrypts an encrypted string using server-side decryption.
     * Returns a Task that resolves to the decrypted plain text.
     */
    public Task<String> decryptAsync(String encryptedData) {
        Map<String, Object> data = new HashMap<>();
        data.put("encrypted", encryptedData);

        return functions.getHttpsCallable("decryptText")
                .call(data)
                .continueWith(new Continuation<HttpsCallableResult, String>() {
                    @Override
                    public String then(@NonNull Task<HttpsCallableResult> task) throws Exception {
                        Map<String, Object> result = (Map<String, Object>) task.getResult().getData();
                        return (String) result.get("text");
                    }
                });
    }
}
