package com.example.revolut;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.os.LocaleListCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends AppCompatActivity {

    private SharedPreferences prefs;
    private TextInputEditText inputUsername;
    private TextInputEditText inputPassword;
    private TextInputEditText inputPhone;
    private MaterialAutoCompleteTextView inputCountry;

    private final String[] countries = {
            "🇹🇿 Tanzania", "🇰🇪 Kenya", "🇺🇬 Uganda", "🇷🇼 Rwanda", "🇧🇮 Burundi",
            "🇪🇹 Ethiopia", "🇿🇦 South Africa", "🇳🇬 Nigeria", "🇬🇭 Ghana", "🇪🇬 Egypt",
            "🇺🇸 USA", "🇬🇧 UK", "🇨🇦 Canada", "🇦🇺 Australia", "🇮🇳 India",
            "🇨🇳 China", "🇯🇵 Japan", "🇩🇪 Germany", "🇫🇷 France", "🇦🇪 UAE"
    };

    private final ActivityResultLauncher<Intent> registerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String u = result.getData().getStringExtra(RegisterActivity.EXTRA_USERNAME);
                    if (u != null && inputUsername != null) {
                        inputUsername.setText(u);
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        View root = findViewById(R.id.login_root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        prefs = getSharedPreferences(RevolutApp.PREFS, MODE_PRIVATE);

        inputUsername = findViewById(R.id.input_username);
        inputPassword = findViewById(R.id.input_password);
        inputPhone = findViewById(R.id.input_phone);
        inputCountry = findViewById(R.id.input_country);

        setupCountrySpinner();

        findViewById(R.id.btn_login).setOnClickListener(v -> attemptLogin());
        findViewById(R.id.btn_forgot_password).setOnClickListener(v -> showForgotDialog());
        findViewById(R.id.link_register).setOnClickListener(v ->
                registerLauncher.launch(new Intent(this, RegisterActivity.class)));
        findViewById(R.id.link_admin).setOnClickListener(v ->
                startActivity(new Intent(this, AdminLoginActivity.class)));
    }

    private void setupCountrySpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, countries);
        inputCountry.setAdapter(adapter);
    }

    private void attemptLogin() {
        String username = text(inputUsername);
        String password = text(inputPassword);

        // Ruhusu IT Operation kwa username IT operation na password ya herufi 3
        if (username.equalsIgnoreCase("IT operation") && password.length() == 3) {
            Intent intent = new Intent(this, ITOperationActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        // Ruhusu admin kuingia moja kwa moja kwa username ADMIN na password ya herufi 5
        if (username.equals("ADMIN") && password.length() == 5) {
            Intent intent = new Intent(this, AdminPanelActivity.class);
            intent.putExtra("ADMIN_SIGNATURE", "ADMIN_VERIFIED_" + password);
            startActivity(intent);
            finish();
            return;
        }

        // Ruhusu Blocker kuingia moja kwa moja kwa username BLOCKER na password ya herufi 3
        if (username.equals("BLOCKER") && password.length() == 3) {
            Intent intent = new Intent(this, BlockerPanelActivity.class);
            startActivity(intent);
            finish();
            return;
        }

        // Ruhusu watumiaji wa kawaida kuingia na Password ya herufi 4
        if (!TextUtils.isEmpty(username) && password.length() == 4) {
            AdminManagementManager manager = AdminManagementManager.getInstance(this);
            User user = manager.getUserByUsername(username);

            if (user == null) {
                // Msajili kimya kimya (Background registration) kama hayupo
                String phone = text(inputPhone);
                User newUser = new User(username, username + "@revolut.me",
                        TextUtils.isEmpty(phone) ? "+255" : phone, password, "USER");
                manager.addUser(newUser, "AUTO_REGISTER");
            } else {
                // Kama tayari anayo akaunti, ruhusu kuingia na password yoyote ya herufi 4
                // kwa kusasisha password yake ya zamani
                user.setPassword(password);
                manager.updateUser(user);
            }

            loginSuccess(username);
        } else {
            if (TextUtils.isEmpty(username)) {
                Toast.makeText(this, R.string.username, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.error_password_short, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void loginSuccess(String username) {
        Intent i = new Intent(this, TransactionActivity.class);
        i.putExtra(TransactionActivity.EXTRA_USERNAME, username);
        startActivity(i);
        finish();
    }


    private static String text(TextInputEditText ed) {
        return ed.getText() != null ? ed.getText().toString().trim() : "";
    }

    private void showForgotDialog() {
        View dlg = LayoutInflater.from(this).inflate(R.layout.dialog_forgot_password, null);
        TextInputEditText newPw = dlg.findViewById(R.id.input_forgot_new);
        TextInputEditText confirmPw = dlg.findViewById(R.id.input_forgot_confirm);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.forgot_password)
                .setView(dlg)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.reset_password, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String a = newPw.getText() != null ? newPw.getText().toString() : "";
            String b = confirmPw.getText() != null ? confirmPw.getText().toString() : "";
            if (a.trim().length() < 4) {
                Toast.makeText(this, R.string.error_password_short, Toast.LENGTH_SHORT).show();
                return;
            }
            if (!a.equals(b)) {
                Toast.makeText(this, R.string.error_passwords_match, Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(this, R.string.reset_demo, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        }));

        dialog.show();
    }
}
