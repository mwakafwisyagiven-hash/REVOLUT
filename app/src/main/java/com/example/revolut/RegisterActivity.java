package com.example.revolut;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputEditText;

import android.widget.ArrayAdapter;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

public class RegisterActivity extends AppCompatActivity {

    public static final String EXTRA_USERNAME = "registered_username";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        View root = findViewById(R.id.register_root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        MaterialAutoCompleteTextView dropdownCountry = findViewById(R.id.dropdown_reg_country);
        String[] countries = getResources().getStringArray(R.array.countries);
        dropdownCountry.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, countries));

        findViewById(R.id.btn_register_submit).setOnClickListener(v -> submit());
        findViewById(R.id.link_go_login).setOnClickListener(v -> finish());
    }

    private void submit() {
        TextInputEditText inputUser = findViewById(R.id.input_reg_username);
        TextInputEditText inputEmail = findViewById(R.id.input_reg_email);
        TextInputEditText inputPw = findViewById(R.id.input_reg_password);
        TextInputEditText inputFirst = findViewById(R.id.input_reg_first);
        TextInputEditText inputLast = findViewById(R.id.input_reg_last);
        MaterialAutoCompleteTextView dropdownCountry = findViewById(R.id.dropdown_reg_country);

        String username = text(inputUser);
        String email = text(inputEmail);
        String pw = text(inputPw);
        String first = text(inputFirst);
        String last = text(inputLast);
        String country = dropdownCountry.getText().toString();

        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(email) || TextUtils.isEmpty(pw) 
            || TextUtils.isEmpty(first) || TextUtils.isEmpty(last) || TextUtils.isEmpty(country)) {
            Toast.makeText(this, R.string.error_fill_all, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, R.string.error_email, Toast.LENGTH_SHORT).show();
            return;
        }
        if (pw.length() != 4) {
            Toast.makeText(this, R.string.error_password_short, Toast.LENGTH_SHORT).show();
            return;
        }

        // Save user to AdminManagementManager for persistence
        AdminManagementManager manager = AdminManagementManager.getInstance(this);
        User newUser = new User(username, email, "+255", pw, "USER");
        manager.addUser(newUser, "SELF_REGISTER");

        Intent data = new Intent();
        data.putExtra(EXTRA_USERNAME, username);
        setResult(RESULT_OK, data);
        Toast.makeText(this, R.string.register_success, Toast.LENGTH_SHORT).show();
        finish();
    }

    private static String text(TextInputEditText ed) {
        return ed.getText() != null ? ed.getText().toString().trim() : "";
    }
}
