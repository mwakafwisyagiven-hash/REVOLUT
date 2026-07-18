package com.example.revolut;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Secure Currency Manager - Handles encrypted currency operations
 */
public class SecureCurrencyManager {
    private static final String TAG = "SecureCurrencyManager";
    private static final String KEY_ALIAS = "currency_key";
    private static final String PREFS_NAME = "secure_currency_prefs";

    private static SecureCurrencyManager instance;
    private Context context;
    private SharedPreferences securePrefs;
    private SecretKey secretKey;

    // Security settings - Increased to 1 Trillion for high-value operations
    private static final long MAX_TRANSACTION_AMOUNT = 1000000000000L; 
    private static final int MIN_TRANSACTION_AMOUNT = 1;
    private static final int MAX_DAILY_TRANSACTIONS = 100000;
    private static final long MAX_DAILY_TOTAL_AMOUNT = 1000000000000L; 
    private static final long SESSION_TIMEOUT = 30 * 60 * 1000; // 30 minutes

    public static class Transaction {
        public String id;
        public String userId;
        public double amount;
        public String currency;
        public String description;
        public String timestamp;

        public Transaction(String id, String userId, double amount, String currency, String description, String timestamp) {
            this.id = id;
            this.userId = userId;
            this.amount = amount;
            this.currency = currency;
            this.description = description;
            this.timestamp = timestamp;
        }
    }

    private SecureCurrencyManager(Context context) {
        this.context = context;
        initializeSecurity();
    }

    public static synchronized SecureCurrencyManager getInstance(Context context) {
        if (instance == null) {
            instance = new SecureCurrencyManager(context);
        }
        return instance;
    }

    private void initializeSecurity() {
        try {
            // Initialize encrypted shared preferences
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            securePrefs = EncryptedSharedPreferences.create(
                    context,
                    PREFS_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );

            // Generate encryption key
            generateSecretKey();

        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize security", e);
        }
    }

    private void generateSecretKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
            keyStore.load(null);

            if (!keyStore.containsAlias(KEY_ALIAS)) {
                KeyGenerator keyGenerator = KeyGenerator.getInstance(
                        KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");

                KeyGenParameterSpec keySpec = new KeyGenParameterSpec.Builder(
                        KEY_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .build();

                keyGenerator.init(keySpec);
                secretKey = keyGenerator.generateKey();
            } else {
                KeyStore.SecretKeyEntry entry = (KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null);
                secretKey = entry.getSecretKey();
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to generate secret key", e);
        }
    }

    public double getBalanceForUser(String userId) {
        try {
            String key = (userId == null || userId.equals("Guest")) ? "total_balance" : "balance_" + userId;
            String balanceStr = retrieveSecureData(key);
            if (balanceStr != null) {
                try {
                    return Double.parseDouble(balanceStr);
                } catch (NumberFormatException e) {
                    Log.e(TAG, "Invalid balance format for key " + key + ": " + balanceStr, e);
                }
            } else {
                // Return default 80 Million if no balance is stored yet
                return 80000000.0;
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to get balance", e);
        }
        return 80000000.0;
    }

    public void updateBalance(double amount) {
        updateBalanceForUser(null, amount);
    }

    public void updateBalanceForUser(String userId, double amount) {
        double current = getBalanceForUser(userId);
        double next = current + amount;
        if (next < 0) next = 0; // Prevent negative balance
        String key = (userId == null || userId.equals("Guest")) ? "total_balance" : "balance_" + userId;
        storeSecureData(key, String.valueOf(next));
    }

    // Currency validation and security
    public SecurityResult validateTransaction(String userId, double amount, String fromCurrency, String toCurrency) {
        SecurityResult result = new SecurityResult();

        // Check user permission
        AdminManagementManager adminMgmt = AdminManagementManager.getInstance(context);
        // Use provided userId or fallback to a default if null
        String effectiveUserId = (userId != null) ? userId : "Guest";
        
        User currentUser = adminMgmt.getUserById(effectiveUserId);
        if (currentUser == null) {
            currentUser = adminMgmt.getUserByUsername(effectiveUserId);
        }

        if (currentUser != null && !currentUser.isTransactionAllowed()) {
            result.isValid = false;
            result.errorMessage = "Miamala imezuiliwa na Admin (Transactions blocked by Admin)";
            return result;
        }

        // Check sufficient funds
        if (fromCurrency.equals("TZS") && amount > getBalanceForUser(effectiveUserId)) {
            result.isValid = false;
            result.errorMessage = "Salio halitosha (Inadequate balance)";
            return result;
        }

        // Amount validation
        if (amount < MIN_TRANSACTION_AMOUNT) {
            result.isValid = false;
            result.errorMessage = "Amount too small (minimum: TSh " + MIN_TRANSACTION_AMOUNT + ")";
            return result;
        }

        if (amount > MAX_TRANSACTION_AMOUNT) {
            result.isValid = false;
            result.errorMessage = "Amount too large (maximum: TSh " + MAX_TRANSACTION_AMOUNT + ")";
            return result;
        }

        // Daily transaction limit check
        int todayTransactions = getTodayTransactionCount();
        if (todayTransactions >= MAX_DAILY_TRANSACTIONS) {
            result.isValid = false;
            result.errorMessage = "Daily transaction limit exceeded (" + MAX_DAILY_TRANSACTIONS + ")";
            return result;
        }

        // Daily amount limit check
        double todayAmount = getTodayTotalAmount();
        if (todayAmount + amount > MAX_DAILY_TOTAL_AMOUNT) {
            result.isValid = false;
            result.errorMessage = "Daily amount limit exceeded (Max: TSh " + MAX_DAILY_TOTAL_AMOUNT + ")";
            return result;
        }

        // Currency validation
        if (!isValidCurrencyPair(fromCurrency, toCurrency)) {
            result.isValid = false;
            result.errorMessage = "Invalid currency pair";
            return result;
        }

        // Fraud detection
        if (detectSuspiciousActivity(amount) || amount > 50000000) { // Increased from 1M to 50M
            result.isValid = false;
            result.errorMessage = "Transaction requires security review";
            result.requiresApproval = true;
            return result;
        }

        result.isValid = true;
        return result;
    }

    private boolean isValidCurrencyPair(String from, String to) {
        // Allow all transactions by returning true
        return true;
    }

    private boolean detectSuspiciousActivity(double amount) {
        // Check for unusual patterns
        double averageAmount = getAverageTransactionAmount();
        return amount > averageAmount * 50; // Increased multiplier to allow larger transactions
    }

    // Encrypted storage methods
    public void storeSecureData(String key, String value) {
        try {
            String encrypted = encryptData(value);
            securePrefs.edit().putString(key, encrypted).apply();
        } catch (Exception e) {
            Log.e(TAG, "Failed to store secure data", e);
        }
    }

    public String retrieveSecureData(String key) {
        try {
            String encrypted = securePrefs.getString(key, null);
            if (encrypted != null) {
                return decryptData(encrypted);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to retrieve secure data", e);
        }
        return null;
    }

    private String encryptData(String data) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        byte[] encrypted = cipher.doFinal(data.getBytes());
        byte[] iv = cipher.getIV();

        // Combine IV and encrypted data
        byte[] combined = new byte[iv.length + encrypted.length];
        System.arraycopy(iv, 0, combined, 0, iv.length);
        System.arraycopy(encrypted, 0, combined, iv.length, encrypted.length);

        return Base64.encodeToString(combined, Base64.DEFAULT);
    }

    private String decryptData(String encryptedData) throws Exception {
        byte[] combined = Base64.decode(encryptedData, Base64.DEFAULT);
        byte[] iv = new byte[12]; // GCM IV is 12 bytes
        byte[] encrypted = new byte[combined.length - 12];

        System.arraycopy(combined, 0, iv, 0, 12);
        System.arraycopy(combined, 12, encrypted, 0, encrypted.length);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        GCMParameterSpec spec = new GCMParameterSpec(128, iv);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);

        return new String(cipher.doFinal(encrypted));
    }

    // Transaction tracking
    public void recordTransaction(String userId, double amount, String fromCurrency, String toCurrency) {
        recordTransaction(userId, amount, fromCurrency, toCurrency, 0);
    }

    public void recordTransaction(String userId, double amount, String fromCurrency, String toCurrency, double tzsEquivalent) {
        String transactionId = UUID.randomUUID().toString();
        long now = System.currentTimeMillis();
        String timestamp = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(new Date(now));
        String description = toCurrency.contains("_") ? toCurrency : "Currency Conversion: " + fromCurrency + " to " + toCurrency;
        
        String transactionData = userId + "|" + amount + "|" + fromCurrency + "|" + toCurrency + "|" + now + (tzsEquivalent != 0 ? "|" + tzsEquivalent : "");

        storeSecureData("transaction_" + transactionId, transactionData);
        incrementTransactionCount();
        
        double dailyAmount = fromCurrency.equals("TZS") ? amount : (tzsEquivalent != 0 ? tzsEquivalent : amount);
        incrementDailyAmount(dailyAmount);
        
        // Update User Statistics in AdminManagementManager
        AdminManagementManager adminMgmt = AdminManagementManager.getInstance(context);
        User user = adminMgmt.getUserById(userId);
        if (user == null) user = adminMgmt.getUserByUsername(userId);
        if (user != null) {
            user.setTotalTransactions(user.getTotalTransactions() + 1);
            user.setTotalTransactionAmount(user.getTotalTransactionAmount() + Math.abs(amount));
            adminMgmt.updateUser(user);
        }

        // Update the balance after a successful transaction
        if (toCurrency.equals("DEPOSIT") || toCurrency.contains("CONVERT_TO")) {
            updateBalanceForUser(userId, Math.abs(amount));
        } else if (fromCurrency.equals("TZS") || toCurrency.contains("PAYMENT") || 
                   toCurrency.contains("INVEST") || toCurrency.contains("VAULT") || 
                   toCurrency.contains("INSURANCE") || toCurrency.contains("TRANSFER") || 
                   toCurrency.equals("WITHDRAW")) {
            updateBalanceForUser(userId, -Math.abs(amount));
        } else if (toCurrency.equals("TZS")) {
            updateBalanceForUser(userId, tzsEquivalent != 0 ? tzsEquivalent : amount);
        }
    }

    public List<Transaction> getTransactionHistory(String userId) {
        List<Transaction> list = new ArrayList<>();
        if (securePrefs == null) return list;
        
        Map<String, ?> allPrefs = securePrefs.getAll();
        for (Map.Entry<String, ?> entry : allPrefs.entrySet()) {
            if (entry.getKey() != null && entry.getKey().startsWith("transaction_")) {
                try {
                    String decrypted = decryptData(entry.getValue().toString());
                    if (decrypted != null) {
                        String[] parts = decrypted.split("\\|");
                        if (parts.length >= 5) {
                            String txUserId = parts[0];
                            if (userId == null || txUserId.equals(userId)) {
                                double amount = Double.parseDouble(parts[1]);
                                String from = parts[2];
                                String to = parts[3];
                                long timeMillis = Long.parseLong(parts[4]);
                                String timestamp = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(new Date(timeMillis));
                                String desc = to.contains("_") ? to : "Exchange " + from + " -> " + to;
                                
                                list.add(new Transaction(entry.getKey(), txUserId, amount, from, desc, timestamp));
                            }
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Failed to parse transaction", e);
                }
            }
        }
        Collections.sort(list, (t1, t2) -> t2.timestamp.compareTo(t1.timestamp));
        return list;
    }

    public Map<String, String> getRecentTransactions(int limit) {
        return getRecentTransactionsForUser(null, limit);
    }

    public Map<String, String> getRecentTransactionsForUser(String userId, int limit) {
        Map<String, String> transactions = new HashMap<>();
        if (securePrefs == null) return transactions;
        
        Map<String, ?> allPrefs = securePrefs.getAll();

        int count = 0;
        for (Map.Entry<String, ?> entry : allPrefs.entrySet()) {
            if (entry.getKey() != null && entry.getKey().startsWith("transaction_")) {
                try {
                    Object value = entry.getValue();
                    if (value == null) continue;
                    
                    String decrypted = decryptData(value.toString());
                    if (decrypted != null && (userId == null || decrypted.startsWith(userId + "|"))) {
                        transactions.put(entry.getKey(), decrypted);
                        count++;
                        if (count >= limit) break;
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Failed to decrypt transaction", e);
                }
            }
        }

        return transactions;
    }

    public void clearTransactionHistory() {
        if (securePrefs == null) return;
        SharedPreferences.Editor editor = securePrefs.edit();
        Map<String, ?> all = securePrefs.getAll();
        for (String key : all.keySet()) {
            if (key.startsWith("transaction_")) {
                editor.remove(key);
            }
        }
        editor.apply();
    }

    // Statistics and monitoring
    private int getTodayTransactionCount() {
        return securePrefs.getInt("daily_transaction_count", 0);
    }

    public void incrementTransactionCount() {
        int current = getTodayTransactionCount();
        securePrefs.edit().putInt("daily_transaction_count", current + 1).apply();
    }

    public long getTodayTotalAmount() {
        return securePrefs.getLong("daily_total_amount_long", 0L);
    }

    public void incrementDailyAmount(double amount) {
        long current = getTodayTotalAmount();
        securePrefs.edit().putLong("daily_total_amount_long", current + (long)amount).apply();
    }

    private double getAverageTransactionAmount() {
        return securePrefs.getFloat("avg_transaction_amount", 10000f);
    }

    // Session management
    public void startSecureSession(String userId) {
        String sessionId = UUID.randomUUID().toString();
        long expiryTime = System.currentTimeMillis() + SESSION_TIMEOUT;

        storeSecureData("session_" + userId, sessionId + "|" + expiryTime);
    }

    public boolean validateSession(String userId) {
        String sessionData = retrieveSecureData("session_" + userId);
        if (sessionData == null) return false;

        String[] parts = sessionData.split("\\|");
        if (parts.length != 2) return false;

        try {
            long expiryTime = Long.parseLong(parts[1]);
            return System.currentTimeMillis() < expiryTime;
        } catch (NumberFormatException e) {
            Log.e(TAG, "Invalid session expiry format: " + parts[1], e);
            return false;
        }
    }

    public void endSession(String userId) {
        securePrefs.edit().remove("session_" + userId).apply();
    }

    // Security result class
    public static class SecurityResult {
        public boolean isValid = false;
        public boolean requiresApproval = false;
        public String errorMessage = "";
        public String securityCode = "";
    }

    // Generate security hash for transaction verification
    public String generateTransactionHash(String transactionData) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(transactionData.getBytes());
            return Base64.encodeToString(hash, Base64.NO_WRAP);
        } catch (NoSuchAlgorithmException e) {
            Log.e(TAG, "SHA-256 not available", e);
            return "";
        }
    }
}