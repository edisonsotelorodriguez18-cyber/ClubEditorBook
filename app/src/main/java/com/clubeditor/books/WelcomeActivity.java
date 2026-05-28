package com.clubeditor.books;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

public class WelcomeActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        Button login = findViewById(R.id.loginButton);
        Button register = findViewById(R.id.registerButton);

        login.setOnClickListener(v -> startActivity(new Intent(this, LoginActivity.class)));
        register.setOnClickListener(v -> Toast.makeText(this, R.string.register_reserved, Toast.LENGTH_LONG).show());
    }
}
