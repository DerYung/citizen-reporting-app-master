package com.example.reportly;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.reportly.admin.AdminHostActivity;
import com.example.reportly.citizen.CitizenHostActivity;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.example.reportly.models.CryptoManager;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class  SignUp extends AppCompatActivity {

    // --- SECURITY CONFIGURATION ---
    // Change this to whatever secret password you want for Admins
    private static final String ADMIN_SECRET_CODE = "admin123";

    private TextInputEditText nameEditText;
    private TextInputEditText emailEditText;
    private TextInputEditText passwordEditText;
    private TextInputEditText confirmPasswordEditText;
    private TextInputLayout nameInputLayout;
    private TextInputLayout emailInputLayout;
    private TextInputLayout passwordInputLayout;
    private TextInputLayout confirmPasswordInputLayout;

    private static final String TAG = "SignUpActivity";
    private static final int RC_SIGN_IN = 9001;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private GoogleSignInClient mGoogleSignInClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // TODO: Initialize CryptoManager and FirebaseFirestore (DY)
        CryptoManager cryptoManager = new CryptoManager();
        db = FirebaseFirestore.getInstance();

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sign_up);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();

        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        nameEditText = findViewById(R.id.nameEditText);
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        confirmPasswordEditText = findViewById(R.id.confirmPasswordEditText);
        nameInputLayout = findViewById(R.id.nameInputLayout);
        emailInputLayout = findViewById(R.id.emailInputLayout);
        passwordInputLayout = findViewById(R.id.passwordInputLayout);
        confirmPasswordInputLayout = findViewById(R.id.confirmPasswordInputLayout);
        Button signUpButton = findViewById(R.id.signUpButton);
        TextView signInTextView = findViewById(R.id.signInTextView);
        ImageButton arrowBackButton = findViewById(R.id.arrowBack);
        Button googleLoginButton = findViewById(R.id.googleLoginButton);

        googleLoginButton.setOnClickListener(v -> signInWithGoogle());

        signUpButton.setOnClickListener(v -> {
            String name = nameEditText.getText().toString().trim();
            String email = emailEditText.getText().toString().trim();
            String password = passwordEditText.getText().toString().trim();
            String confirmPassword = confirmPasswordEditText.getText().toString().trim();

            if (TextUtils.isEmpty(name)) { nameInputLayout.setError("Name is required"); return; }
            else { nameInputLayout.setError(null); }

            if (TextUtils.isEmpty(email)) { emailInputLayout.setError("Email is required"); return; }
            else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { emailInputLayout.setError("Invalid email"); return; }
            else { emailInputLayout.setError(null); }

            if (TextUtils.isEmpty(password)) { passwordInputLayout.setError("Password required"); return; }
            else if (password.length() < 8) { passwordInputLayout.setError("Min 8 chars required"); return; }
            else { passwordInputLayout.setError(null); }

            if (!password.equals(confirmPassword)) { confirmPasswordInputLayout.setError("Mismatch"); return; }
            else { confirmPasswordInputLayout.setError(null); }

            String role = getIntent().getStringExtra("ROLE");

            // --- SECURITY CHECK ---
            if ("ADMIN".equals(role)) {
                // If Admin, trigger the secret dialog
                showAdminProtectionDialog(name, email, password, role);
            } else {
                // If Citizen, proceed normally
                registerNewUser(name, email, password, role);
            }
        });

        signInTextView.setOnClickListener(v -> startActivity(new Intent(SignUp.this, SignIn.class)));
        arrowBackButton.setOnClickListener(v -> onBackPressed());
    }

    // --- NEW: Security Dialog for Admins ---
    private void showAdminProtectionDialog(String name, String email, String password, String role) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Admin Security Check");
        builder.setMessage("Please enter the Admin Secret Key to continue registration:");

        // Set up the input
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        builder.setView(input);

        // Set up the buttons
        builder.setPositiveButton("Verify", (dialog, which) -> {
            String enteredKey = input.getText().toString();
            if (ADMIN_SECRET_CODE.equals(enteredKey)) {
                // Correct Key! Proceed to register.
                registerNewUser(name, email, password, role);
            } else {
                // Wrong Key!
                Toast.makeText(SignUp.this, "INCORRECT ADMIN KEY. Access Denied.", Toast.LENGTH_LONG).show();
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void registerNewUser(String name, String email, String password, String role) {
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            updateUserProfile(user, name);
                            saveUserRoleToFirestore(user, name, email, role);
                        }
                    } else {
                        String errorMsg = task.getException() != null ? task.getException().getMessage() : "Registration failed";
                        if (errorMsg != null && errorMsg.toLowerCase().contains("email")) {
                            emailInputLayout.setError("Email already in use");
                        } else {
                            Toast.makeText(SignUp.this, "Error: " + errorMsg, Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }

    private void saveUserRoleToFirestore(FirebaseUser user, String name, String email, String role) {
        String collectionName = "ADMIN".equals(role) ? "admins" : "citizens";
        Map<String, Object> userData = new HashMap<>();
        userData.put("uid", user.getUid());
        userData.put("email", email);
        userData.put("displayName", name);
        userData.put("role", role);
        userData.put("createdAt", FieldValue.serverTimestamp());
        userData.put("isGoogleUser", false);

        db.collection(collectionName).document(user.getUid())
                .set(userData)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(SignUp.this, "Registration successful!", Toast.LENGTH_LONG).show();
                    navigateToHostActivity(role);
                })
                .addOnFailureListener(e -> Toast.makeText(SignUp.this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void navigateToHostActivity(String role) {
        Intent intent;
        if ("CITIZEN".equals(role)) {
            intent = new Intent(SignUp.this, CitizenHostActivity.class);
        } else if ("ADMIN".equals(role)) {
            intent = new Intent(SignUp.this, AdminHostActivity.class);
        } else {
            intent = new Intent(SignUp.this, CitizenHostActivity.class);
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }

    // --- Google Sign In Methods (Standard) ---
    private void signInWithGoogle() {
        Intent signInIntent = mGoogleSignInClient.getSignInIntent();
        startActivityForResult(signInIntent, RC_SIGN_IN);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                String role = getIntent().getStringExtra("ROLE");
                firebaseAuthWithGoogle(account.getIdToken(), role);
            } catch (ApiException e) {
                Log.w(TAG, "Google sign in failed", e);
            }
        }
    }

    private void firebaseAuthWithGoogle(String idToken, String role) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        saveGoogleUserToFirestore(user, role);
                    } else {
                        Toast.makeText(SignUp.this, "Google Auth Failed.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void saveGoogleUserToFirestore(FirebaseUser user, String role) {
        // NOTE: Google Sign In currently bypasses the Admin Key check.
        // If you want to secure Google Sign In too, we need more complex logic.
        // For now, this secures the main Manual Registration.
        String collectionName = "ADMIN".equals(role) ? "admins" : "citizens";
        DocumentReference docRef = db.collection(collectionName).document(user.getUid());
        docRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                docRef.update("lastLogin", FieldValue.serverTimestamp())
                        .addOnSuccessListener(aVoid -> navigateToHostActivity(role));
            } else {
                Map<String, Object> userData = new HashMap<>();
                userData.put("uid", user.getUid());
                userData.put("email", user.getEmail());
                userData.put("displayName", user.getDisplayName());
                userData.put("role", role);
                userData.put("createdAt", FieldValue.serverTimestamp());
                userData.put("isGoogleUser", true);
                docRef.set(userData).addOnSuccessListener(aVoid -> navigateToHostActivity(role));
            }
        });
    }

    private void updateUserProfile(FirebaseUser user, String name) {
        UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder().setDisplayName(name).build();
        user.updateProfile(profileUpdates);
    }
}