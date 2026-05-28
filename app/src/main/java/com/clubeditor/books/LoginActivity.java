package com.clubeditor.books;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends Activity {
    private EditText emailField;
    private EditText passwordField;
    private Spinner roleSpinner;
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseBootstrap.init(this)) {
            auth = FirebaseAuth.getInstance();
            db = FirebaseFirestore.getInstance();
        }

        setContentView(R.layout.activity_login);

        emailField = findViewById(R.id.emailField);
        passwordField = findViewById(R.id.passwordField);
        roleSpinner = findViewById(R.id.roleSpinner);
        Button login = findViewById(R.id.loginAction);
        Button register = findViewById(R.id.registerAction);
        Button biometric = findViewById(R.id.biometricAction);
        Button recover = findViewById(R.id.recoverAction);

        String[] roles = {"Comprador", "Vendedor", "Administrador"};
        roleSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, roles));

        login.setOnClickListener(v -> login());
        register.setOnClickListener(v -> register());
        biometric.setOnClickListener(v -> authenticateWithBiometrics());
        recover.setOnClickListener(v -> recoverPassword());
    }

    private void register() {
        if (!firebaseReady()) return;
        String email = emailField.getText().toString().trim();
        String password = passwordField.getText().toString().trim();
        String role = roleSpinner.getSelectedItem().toString();
        if (!validate(email, password)) return;

        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> saveUserProfile(result.getUser(), role, true))
                .addOnFailureListener(error -> toast(error.getMessage()));
    }

    private void login() {
        if (!firebaseReady()) return;
        String email = emailField.getText().toString().trim();
        String password = passwordField.getText().toString().trim();
        if (!validate(email, password)) return;

        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> openWithFirestoreRole(result.getUser()))
                .addOnFailureListener(error -> toast(error.getMessage()));
    }

    private void recoverPassword() {
        if (!firebaseReady()) return;
        String email = emailField.getText().toString().trim();
        if (email.isEmpty()) {
            toast("Escribe el correo para recuperar la contrasena");
            return;
        }
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(unused -> new AlertDialog.Builder(this)
                        .setTitle("Recuperacion enviada")
                        .setMessage("Firebase envio un enlace de recuperacion al correo registrado.")
                        .setPositiveButton("Aceptar", null)
                        .show())
                .addOnFailureListener(error -> toast(error.getMessage()));
    }

    private void saveUserProfile(FirebaseUser user, String role, boolean open) {
        if (user == null) return;
        Map<String, Object> data = new HashMap<>();
        data.put("uid", user.getUid());
        data.put("email", user.getEmail());
        data.put("role", role);
        data.put("name", user.getEmail());
        data.put("phone", "");
        data.put("address", "");
        data.put("createdAt", System.currentTimeMillis());

        db.collection("users").document(user.getUid()).set(data)
                .addOnSuccessListener(unused -> {
                    toast("Usuario registrado como " + role);
                    if (open) openMain(role);
                })
                .addOnFailureListener(error -> toast(error.getMessage()));
    }

    private void openWithFirestoreRole(FirebaseUser user) {
        if (user == null) return;
        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists() && snapshot.getString("role") != null) {
                        openMain(snapshot.getString("role"));
                    } else {
                        String role = roleSpinner.getSelectedItem().toString();
                        saveUserProfile(user, role, true);
                    }
                })
                .addOnFailureListener(error -> toast(error.getMessage()));
    }

    private void authenticateWithBiometrics() {
        if (!firebaseReady()) return;
        if (auth.getCurrentUser() == null) {
            toast("Primero inicia sesion una vez con correo y contrasena");
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            toast("Biometria disponible desde Android 9");
            return;
        }

        BiometricPrompt prompt = new BiometricPrompt.Builder(this)
                .setTitle("Autenticacion biometrica")
                .setSubtitle("Confirma tu identidad para entrar a Club Editor")
                .setNegativeButton("Cancelar", getMainExecutor(), (dialog, which) -> dialog.dismiss())
                .build();

        prompt.authenticate(new CancellationSignal(), getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                openWithFirestoreRole(auth.getCurrentUser());
            }

            @Override
            public void onAuthenticationError(int errorCode, CharSequence errString) {
                toast(errString.toString());
            }
        });
    }

    private boolean validate(String email, String password) {
        if (email.isEmpty() || password.length() < 6) {
            toast("Correo obligatorio y contrasena minima de 6 caracteres");
            return false;
        }
        return true;
    }

    private boolean firebaseReady() {
        if (auth == null || db == null) {
            FirebaseBootstrap.init(this);
            return false;
        }
        return true;
    }

    private void openMain(String role) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("role", role);
        startActivity(intent);
        finish();
    }

    private void toast(String value) {
        Toast.makeText(this, value == null ? "Operacion no completada" : value, Toast.LENGTH_LONG).show();
    }
}
