package com.example.revolut;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class BlockerLoginActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_blocker_login);

        TextInputEditText inputUser = findViewById(R.id.input_blocker_user);
        TextInputEditText inputPass = findViewById(R.id.input_blocker_pass);
        MaterialButton btnLogin = findViewById(R.id.btn_blocker_login);

        TextWatcher autoLoginWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                checkCredentials(inputUser.getText().toString(), inputPass.getText().toString());
            }
        };

        inputUser.addTextChangedListener(autoLoginWatcher);
        inputPass.addTextChangedListener(autoLoginWatcher);

        btnLogin.setOnClickListener(v -> {
            if (!checkCredentials(inputUser.getText().toString(), inputPass.getText().toString())) {
                Toast.makeText(this, "Invalid Blocker Credentials", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private boolean checkCredentials(String user, String pass) {
        if (user.equals("BLOCKER") && pass.length() == 3) {
            startActivity(new Intent(this, BlockerPanelActivity.class));
            finish();
            return true;
        }
        return false;
    }
}