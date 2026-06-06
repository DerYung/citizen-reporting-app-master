package com.example.reportly;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Switch;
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
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

public class SignIn extends AppCompatActivity {

    private TextInputEditText emailEditText;
    private TextInputEditText passwordEditText;
    private TextInputLayout emailInputLayout;
    private TextInputLayout passwordInputLayout;
    private ProgressBar progressBar;

    private Switch rememberMeSwitch;
    private TextView forgotPasswordTextView;
    private TextView signInText; // Header Title

    private static final int RC_SIGN_IN = 9001;
    private static final String TAG = "SignInActivity";

    private FirebaseAuth mAuth;
    private GoogleSignInClient mGoogleSignInClient;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sign_in);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Setup Google Sign In
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        // UI Bindings
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        emailInputLayout = findViewById(R.id.emailInputLayout);
        passwordInputLayout = findViewById(R.id.passwordInputLayout);
        Button signInButton = findViewById(R.id.actionButton);
        TextView signUpTextView = findViewById(R.id.signUpTextView);
        Button googleLoginButton = findViewById(R.id.googleLoginButton);
        progressBar = findViewById(R.id.progressBar);

        rememberMeSwitch = findViewById(R.id.rememberMeSwitch);
        forgotPasswordTextView = findViewById(R.id.forgotPasswordTextView);
        signInText = findViewById(R.id.signInText);

        // Dynamic Title Logic (Citizen Login vs Admin Portal)
        String role = getIntent().getStringExtra("ROLE");
        if ("ADMIN".equals(role)) {
            signInText.setText("Admin Portal");
        } else {
            signInText.setText("Citizen Login");
        }

        // Auto Login Check
        checkAutoLogin();

        // Listeners
        googleLoginButton.setOnClickListener(v -> signInWithGoogle());

        signInButton.setOnClickListener(v -> {
            String email = emailEditText.getText().toString().trim();
            String password = passwordEditText.getText().toString().trim();
            String currentRole = getIntent().getStringExtra("ROLE");

            // 1. Check Empty Email
            if (TextUtils.isEmpty(email)) {
                emailInputLayout.setError("Email is required");
                return;
            }

            // 2. Check Valid Email Format
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailInputLayout.setError("Enter a valid email");
                return;
            } else {
                emailInputLayout.setError(null);
            }

            // 3. Check Empty Password
            if (TextUtils.isEmpty(password)) {
                passwordInputLayout.setError("Password is required");
                return;
            }

            // 4. Check Password Length
            if (password.length() < 8) {
                passwordInputLayout.setError("Password must be > 8 characters");
                return;
            } else {
                passwordInputLayout.setError(null);
            }

            signInWithEmail(email, password, currentRole);
        });

        signUpTextView.setOnClickListener(v -> {
            Intent intent = new Intent(SignIn.this, SignUp.class);
            intent.putExtra("ROLE", getIntent().getStringExtra("ROLE"));
            startActivity(intent);
        });

        forgotPasswordTextView.setOnClickListener(v -> showForgotPasswordDialog());
    }

    // --- Email Sign In ---
    private void signInWithEmail(String email, String password, String role) {
        showLoading(true);

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        checkUserAccessLevel(user, role);
                    } else {
                        showLoading(false);
                        // Use helper to show friendly error message
                        String friendlyMsg = getFriendlyErrorMessage(task.getException());
                        Toast.makeText(SignIn.this, friendlyMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    // --- Google Sign In ---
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
                Toast.makeText(this, "Google sign in failed.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void firebaseAuthWithGoogle(String idToken, String role) {
        showLoading(true);
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        checkUserAccessLevel(user, role);
                    } else {
                        showLoading(false);
                        Toast.makeText(SignIn.this, "Google Authentication Failed.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // --- Access Level Check & Save Preferences ---
    private void checkUserAccessLevel(FirebaseUser user, String role) {
        String collectionName;
        if ("ADMIN".equals(role)) {
            collectionName = "admins";
        } else {
            collectionName = "citizens";
        }

        DocumentReference docRef = db.collection(collectionName).document(user.getUid());

        docRef.get().addOnSuccessListener(documentSnapshot -> {
            // 1. Check if account exists
            if (documentSnapshot.exists()) {

                // --- NEW: Block Check Logic ---
                Boolean isBlocked = documentSnapshot.getBoolean("isBlocked");
                if (isBlocked != null && isBlocked) {
                    // User is blocked: Kick them out immediately
                    mAuth.signOut();
                    showLoading(false); // Hide the loading spinner
                    showAccountSuspendedDialog(); // Show the popup
                    return; // Stop the function here
                }
                // ------------------------------------

                Log.d(TAG, "Login authorized as " + role);

                // Save Preferences (Existing logic)
                SharedPreferences preferences = getSharedPreferences("ReportLY_Prefs", MODE_PRIVATE);
                SharedPreferences.Editor editor = preferences.edit();

                boolean isRemembered = (rememberMeSwitch != null) && rememberMeSwitch.isChecked();
                editor.putBoolean("rememberMe", isRemembered);

                if (isRemembered) {
                    editor.putString("userRole", role);
                    editor.putString("savedEmail", emailEditText.getText().toString());
                    editor.putString("savedPassword", passwordEditText.getText().toString());
                } else {
                    editor.remove("savedEmail");
                    editor.remove("savedPassword");
                    editor.remove("userRole");
                }
                editor.apply();

                docRef.update("lastLogin", FieldValue.serverTimestamp());
                navigateToHostActivity(role);

            } else {
                showLoading(false);
                Toast.makeText(SignIn.this, "Account not found in " + role + " database. Please Sign Up.", Toast.LENGTH_LONG).show();
                mAuth.signOut();
            }
        }).addOnFailureListener(e -> {
            showLoading(false);
            Toast.makeText(SignIn.this, "Database error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    // Add this helper method to SignIn.java to show the alert
    private void showAccountSuspendedDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Account Suspended")
                .setMessage("Your account has been blocked by an administrator due to policy violations. You cannot access the application.")
                .setCancelable(false)
                .setPositiveButton("OK", (dialog, which) -> {
                    dialog.dismiss();
                })
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }

    // --- Auto Fill Logic ---
    private void checkAutoLogin() {
        SharedPreferences preferences = getSharedPreferences("ReportLY_Prefs", MODE_PRIVATE);
        boolean isRemembered = preferences.getBoolean("rememberMe", false);

        if (isRemembered) {
            String savedEmail = preferences.getString("savedEmail", "");
            String savedPassword = preferences.getString("savedPassword", "");
            boolean savedSwitchState = preferences.getBoolean("rememberMe", false);

            emailEditText.setText(savedEmail);
            passwordEditText.setText(savedPassword);

            if (rememberMeSwitch != null) {
                rememberMeSwitch.setChecked(savedSwitchState);
            }
        }
    }

    // --- Forgot Password Dialog ---
    private void showForgotPasswordDialog() {
        EditText resetMail = new EditText(this);
        resetMail.setHint("Enter your registered email");
        int padding = 40;
        resetMail.setPadding(padding, padding, padding, padding);

        AlertDialog.Builder passwordResetDialog = new AlertDialog.Builder(this);
        passwordResetDialog.setTitle("Reset Password?");
        passwordResetDialog.setMessage("Enter your email to receive the reset link.");
        passwordResetDialog.setView(resetMail);

        passwordResetDialog.setPositiveButton("Send", (dialog, which) -> {
            String mail = resetMail.getText().toString().trim();
            if (TextUtils.isEmpty(mail)) {
                Toast.makeText(SignIn.this, "Please enter your email.", Toast.LENGTH_SHORT).show();
                return;
            }

            mAuth.sendPasswordResetEmail(mail)
                    .addOnSuccessListener(aVoid -> Toast.makeText(SignIn.this, "Reset link sent to your email.", Toast.LENGTH_LONG).show())
                    .addOnFailureListener(e -> Toast.makeText(SignIn.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        passwordResetDialog.setNegativeButton("Cancel", (dialog, which) -> {
            // Close dialog
        });

        passwordResetDialog.create().show();
    }

    // --- Helper: Translate Errors ---
    private String getFriendlyErrorMessage(Exception e) {
        if (e == null) return "Login failed.";
        String msg = e.getMessage();
        if (msg.toLowerCase().contains("password")) {
            return "Incorrect password.";
        } else if (msg.toLowerCase().contains("no user record") || msg.toLowerCase().contains("identifier")) {
            return "Account does not exist. Please Sign Up.";
        } else if (msg.toLowerCase().contains("network")) {
            return "Network error. Check your internet.";
        } else if (msg.toLowerCase().contains("badly formatted")) {
            return "Invalid email format.";
        }
        return "Error: " + msg;
    }

    private void navigateToHostActivity(String role) {
        Intent intent;
        if ("CITIZEN".equals(role)) {
            intent = new Intent(SignIn.this, CitizenHostActivity.class);
        } else if ("ADMIN".equals(role)) {
            intent = new Intent(SignIn.this, AdminHostActivity.class);
        } else {
            intent = new Intent(SignIn.this, CitizenHostActivity.class);
        }
        startActivity(intent);
        finish();
    }

    private void showLoading(boolean isLoading) {
        if (progressBar == null) return;

        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            findViewById(R.id.actionButton).setEnabled(false);
            findViewById(R.id.googleLoginButton).setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            findViewById(R.id.actionButton).setEnabled(true);
            findViewById(R.id.googleLoginButton).setEnabled(true);
        }
    }
}