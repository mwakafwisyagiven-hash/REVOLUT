package com.example.revolut;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class AdminLoginActivity extends AppCompatActivity {

    private TextInputEditText inputUsername;
    private TextInputEditText inputPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_login);

        View root = findViewById(R.id.admin_login_root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        inputUsername = findViewById(R.id.input_admin_username);
        inputPassword = findViewById(R.id.input_admin_password);

        MaterialButton btnLogin = findViewById(R.id.btn_admin_login);
        MaterialButton btnBack = findViewById(R.id.btn_admin_back);

        btnLogin.setOnClickListener(v -> attemptAdminLogin());
        btnBack.setOnClickListener(v -> finish());
    }

    private void attemptAdminLogin() {
        String username = inputUsername.getText() != null ? inputUsername.getText().toString().trim() : "";
        String password = inputPassword.getText() != null ? inputPassword.getText().toString().trim() : "";

        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Tafadhali jaza sehemu zote", Toast.LENGTH_SHORT).show();
            return;
        }

        if (username.equals("ADMIN") && password.length() == 5) {
            // Go directly to Admin Panel as requested
            Intent intent = new Intent(this, AdminPanelActivity.class);
            intent.putExtra("ADMIN_SIGNATURE", "ADMIN_VERIFIED_" + password);
            startActivity(intent);
            finish();
        } else {
            if (!username.equals("ADMIN")) {
                Toast.makeText(this, "Username sio sahihi (Tumia ADMIN)", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Password lazima iwe na urefu wa 5", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showAdminSelectionMenu() {
        CharSequence[] options = {"Admin Panel (Miamala)", "User Management (Watumiaji)"};
        
        new AlertDialog.Builder(this)
            .setTitle("Chagua Sehemu ya Kwenda")
            .setItems(options, (dialog, which) -> {
                if (which == 0) {
                    startActivity(new Intent(this, AdminPanelActivity.class));
                } else {
                    startActivity(new Intent(this, AdminUserManagementActivity.class));
                }
                finish();
            })
            .setCancelable(false)
            .show();
    }
}
