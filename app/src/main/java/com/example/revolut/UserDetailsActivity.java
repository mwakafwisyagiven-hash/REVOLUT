package com.example.revolut;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class UserDetailsActivity extends AppCompatActivity {

    private TextView tvUsername, tvEmail, tvId, tvPassword, tvPhone, tvRole, tvStatus, tvVerified, tvTotalTx, tvTotalAmount, tvTxStatus;
    private MaterialButton btnResetPassword, btnBlockUser, btnSaveNotes;
    private TextInputEditText etAdminNotes;
    private RecyclerView rvTransactions;
    private User currentUser;
    private AdminManagementManager adminManager;
    private SecureCurrencyManager currencyManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_details);

        adminManager = AdminManagementManager.getInstance(this);
        currencyManager = SecureCurrencyManager.getInstance(this);
        String userId = getIntent().getStringExtra("USER_ID");

        if (userId != null) {
            currentUser = adminManager.getUserById(userId);
        }

        if (currentUser == null) {
            Toast.makeText(this, "User not found!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        setupToolbar();
        populateData();
        setupActions();
    }

    private void initViews() {
        tvUsername = findViewById(R.id.tv_det_username);
        tvEmail = findViewById(R.id.tv_det_email);
        tvId = findViewById(R.id.tv_det_id);
        tvPassword = findViewById(R.id.tv_det_password);
        tvPhone = findViewById(R.id.tv_det_phone);
        tvRole = findViewById(R.id.tv_det_role);
        tvStatus = findViewById(R.id.tv_det_status);
        tvVerified = findViewById(R.id.tv_det_verified);
        tvTotalTx = findViewById(R.id.tv_det_total_tx);
        tvTotalAmount = findViewById(R.id.tv_det_total_amount);
        tvTxStatus = findViewById(R.id.tv_det_tx_status);

        btnResetPassword = findViewById(R.id.btn_reset_password);
        btnBlockUser = findViewById(R.id.btn_block_user);
        btnSaveNotes = findViewById(R.id.btn_save_notes);
        etAdminNotes = findViewById(R.id.et_admin_notes);
        rvTransactions = findViewById(R.id.rv_user_transactions);
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("User Full Details");
        }
    }

    private void populateData() {
        tvUsername.setText(currentUser.getUsername());
        tvEmail.setText(currentUser.getEmail());
        tvId.setText(currentUser.getUserId());
        tvPassword.setText(currentUser.getPassword());
        tvPhone.setText(currentUser.getPhone() != null ? currentUser.getPhone() : "N/A");
        tvRole.setText(currentUser.getRole());
        tvStatus.setText(currentUser.getStatus());
        tvVerified.setText(currentUser.isVerified() ? "Yes" : "No");
        tvTotalTx.setText(String.valueOf(currentUser.getTotalTransactions()));
        tvTotalAmount.setText(String.format(Locale.getDefault(), "$%.2f", currentUser.getTotalTransactionAmount()));
        tvTxStatus.setText(currentUser.isTransactionAllowed() ? "ENABLED" : "RESTRICTED");
        tvTxStatus.setTextColor(currentUser.isTransactionAllowed() ? 0xFF2E7D32 : 0xFFC62828);
        etAdminNotes.setText(currentUser.getAdminNotes());

        loadTransactions();

        if ("SUSPENDED".equals(currentUser.getStatus())) {
            btnBlockUser.setText("ACTIVATE ACCOUNT");
            btnBlockUser.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            btnBlockUser.setIconTintResource(android.R.color.holo_green_dark);
        } else if (currentUser.isTransactionAllowed()) {
            btnBlockUser.setText("RESTRICT TRANSACTIONS");
            btnBlockUser.setTextColor(getResources().getColor(android.R.color.holo_orange_dark));
            btnBlockUser.setIconTintResource(android.R.color.holo_orange_dark);
        } else {
            btnBlockUser.setText("ALLOW TRANSACTIONS");
            btnBlockUser.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            btnBlockUser.setIconTintResource(android.R.color.holo_green_dark);
        }
    }

    private void loadTransactions() {
        Map<String, String> rawTransactions = currencyManager.getRecentTransactionsForUser(currentUser.getUsername(), 50);
        if (rawTransactions.isEmpty()) {
            // Try with user ID if username doesn't work (historical reasons)
            rawTransactions = currencyManager.getRecentTransactionsForUser(currentUser.getUserId(), 50);
        }

        List<TransactionRecord> records = new ArrayList<>();
        for (String data : rawTransactions.values()) {
            String[] parts = data.split("\\|");
            if (parts.length >= 5) {
                try {
                    String user = parts[0];
                    double amount = Double.parseDouble(parts[1]);
                    String from = parts[2];
                    String to = parts[3];
                    long timestamp = Long.parseLong(parts[4]);
                    records.add(new TransactionRecord(user, amount, from, to, timestamp));
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }

        // Sort by timestamp descending
        Collections.sort(records, (a, b) -> Long.compare(b.timestamp, a.timestamp));

        TransactionAdapter adapter = new TransactionAdapter(records);
        rvTransactions.setLayoutManager(new LinearLayoutManager(this));
        rvTransactions.setAdapter(adapter);
    }

    private void setupActions() {
        btnResetPassword.setOnClickListener(v -> {
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle("Reset Password");
            builder.setMessage("Are you sure you want to reset password for " + currentUser.getUsername() + "? New password will be '1234'.");
            builder.setPositiveButton("Reset", (dialog, which) -> {
                currentUser.setPassword("1234");
                adminManager.updateUser(currentUser);
                tvPassword.setText(currentUser.getPassword());
                Toast.makeText(UserDetailsActivity.this, "Password reset successfully!", Toast.LENGTH_SHORT).show();
            });
            builder.setNegativeButton("Cancel", null);
            builder.show();
        });

        btnBlockUser.setOnClickListener(v -> {
            if ("SUSPENDED".equals(currentUser.getStatus())) {
                adminManager.activateUser(currentUser.getUserId());
                Toast.makeText(this, "Account activated!", Toast.LENGTH_SHORT).show();
            } else {
                // Toggle transaction permission
                boolean newAllowed = !currentUser.isTransactionAllowed();
                adminManager.setUserTransactionPermission(currentUser.getUserId(), newAllowed);
                Toast.makeText(this, newAllowed ? "Transactions allowed" : "Transactions restricted", Toast.LENGTH_SHORT).show();
            }
            currentUser = adminManager.getUserById(currentUser.getUserId());
            populateData();
        });

        btnSaveNotes.setOnClickListener(v -> {
            String notes = etAdminNotes.getText().toString();
            currentUser.setAdminNotes(notes);
            adminManager.updateUser(currentUser);
            Toast.makeText(this, "Notes saved successfully", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}