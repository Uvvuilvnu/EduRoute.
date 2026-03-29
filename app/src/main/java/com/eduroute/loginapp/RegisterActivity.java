package com.eduroute.loginapp;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.eduroute.loginapp.R;

import java.util.Calendar;

public class RegisterActivity extends AppCompatActivity {

    DatabaseHelper db;
    EditText username, password;
    Button registerButton;
    SharedPreferences sharedPreferences;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        db = new DatabaseHelper(this);
        sharedPreferences = getSharedPreferences("EduRoute", MODE_PRIVATE);

        username = findViewById(R.id.etUsername);
        password = findViewById(R.id.etPassword);
        registerButton = findViewById(R.id.btnRegister);

        registerButton.setOnClickListener(v -> {
            String user = username.getText().toString().trim();
            String pass = password.getText().toString().trim();

            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Username and password cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            String userId = generateUserId(user);
            boolean success = db.addUser(user, pass, userId);

            if (success) {
                Toast.makeText(this, "User registered successfully with ID: " + userId, Toast.LENGTH_LONG).show();

                SharedPreferences.Editor editor = sharedPreferences.edit();
                editor.putBoolean("isLoggedIn", true);
                editor.putString("username", user);
                editor.apply();

                Intent intent = new Intent(RegisterActivity.this, HomeActivity.class);
                intent.putExtra("username", user);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(this, "Error registering user", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String generateUserId(String username) {
        Calendar cal = Calendar.getInstance();
        int day = cal.get(Calendar.DAY_OF_MONTH);
        int month = cal.get(Calendar.MONTH) + 1;
        int year = cal.get(Calendar.YEAR);

        char firstChar = username.toLowerCase().charAt(0);
        char lastChar = username.toLowerCase().charAt(username.length() - 1);

        int firstCharNumeric = firstChar - 'a' + 1;
        int lastCharNumeric = lastChar - 'a' + 1;

        return String.format("%02d%02d%04d%02d%02d", day, month, year, firstCharNumeric, lastCharNumeric);
    }
}
