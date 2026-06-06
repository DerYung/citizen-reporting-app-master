package com.example.reportly.citizen;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.example.reportly.R;
import com.example.reportly.SignIn;
import com.example.reportly.SplashScreen;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class CitizenHostActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private DrawerLayout drawerLayout;
    private Bundle searchFilterParams;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_citizen_host);

        // Initialize the DrawerLayout
        drawerLayout = findViewById(R.id.drawer_layout);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        NavController navController = navHostFragment.getNavController();

        BottomNavigationView bottomNavigationView = findViewById(R.id.bottom_navigation_view);
        NavigationUI.setupWithNavController(bottomNavigationView, navController);

        // Disable the item in the middle and replace with floating button
        bottomNavigationView.setBackground(null);
        bottomNavigationView.getMenu().getItem(2).setEnabled(false);

        findViewById(R.id.fab).setOnClickListener(view -> {
            Intent intent = new Intent(CitizenHostActivity.this, CitizenReportFormActivity.class);
            startActivity(intent);
        });

        // Setup Navigation Drawer
        NavigationView navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this);

        // Update the navigation header with user info
        updateNavHeader();

        checkRealTimeStatus();
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.nav_notifications) {
            Intent intent = new Intent(this, CitizenNotificationActivity.class);
            startActivity(intent);
        } else if (id == R.id.nav_report_history) {
            // Navigate to Track Reports tab in bottom nav
            BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation_view);
            if (bottomNav != null) {
                bottomNav.setSelectedItemId(R.id.nav_report);
            }
        } else if (id == R.id.nav_help) {
            // Show Help & FAQ dialog
            new AlertDialog.Builder(this)
                    .setTitle("Help & FAQ")
                    .setMessage("Need assistance?\n\n" +
                            "• To submit a report, tap the + button\n" +
                            "• Track your reports in the Report tab\n" +
                            "• View resources for citizen rights\n\n" +
                            "For more help, contact support@reportly.com")
                    .setPositiveButton("Close", null)
                    .show();
        } else if (id == R.id.nav_about) {
            new AlertDialog.Builder(this)
                    .setTitle("About ReportLY")
                    .setMessage("Version 1.0.0\n\n" +
                            "ReportLY empowers citizens to report issues and track their resolution.\n\n" +
                            "© 2025 ReportLY Inc.")
                    .setIcon(R.mipmap.ic_launcher)
                    .setPositiveButton("Close", null)
                    .show();
        } else if (id == R.id.nav_privacy) {
            new AlertDialog.Builder(this)
                    .setTitle("Privacy Policy")
                    .setMessage("Your privacy is important to us.\n\n" +
                            "• We collect only necessary information\n" +
                            "• Your data is securely stored\n" +
                            "• We never share your personal information\n\n" +
                            "For full policy, visit reportly.com/privacy")
                    .setPositiveButton("Close", null)
                    .show();
        } else if (id == R.id.nav_logout) {
            new AlertDialog.Builder(this)
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to logout?")
                    .setPositiveButton("Yes, Logout", (dialog, which) -> {
                        performLogout();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }

        // Close the drawer after selection
        if (drawerLayout != null) {
            drawerLayout.closeDrawer(GravityCompat.START);
        }
        return true;
    }

    // Public method for Fragment to open the drawer
    public void openDrawer() {
        if (drawerLayout != null) {
            drawerLayout.openDrawer(GravityCompat.START);
        }
    }

    // Methods for passing search/filter params between fragments
    public void setSearchFilterParams(Bundle params) {
        this.searchFilterParams = params;
    }

    public Bundle getSearchFilterParams() {
        Bundle params = this.searchFilterParams;
        this.searchFilterParams = null; // Clear after retrieval
        return params;
    }

    private void performLogout() {
        // 1. Sign out from Firebase
        FirebaseAuth.getInstance().signOut();

        // 2. Clear "Remember Me" preferences
        getSharedPreferences("ReportLY_Prefs", MODE_PRIVATE).edit().clear().apply();

        // 3. Redirect to Splash Screen
        Intent intent = new Intent(this, SplashScreen.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void updateNavHeader() {
        NavigationView navigationView = findViewById(R.id.nav_view);
        View headerView = navigationView.getHeaderView(0);

        ImageView navProfileImage = headerView.findViewById(R.id.profile_image);
        TextView navUsername = headerView.findViewById(R.id.nav_header_title);
        TextView navUserEmail = headerView.findViewById(R.id.nav_header_subtitle);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user != null) {
            // Set email immediately from Firebase Auth
            navUserEmail.setText(user.getEmail());

            // Fetch detailed info from Firestore
            FirebaseFirestore.getInstance().collection("citizens").document(user.getUid())
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String fullName = documentSnapshot.getString("displayName");
                            if (fullName != null && !fullName.isEmpty()) {
                                navUsername.setText(fullName);
                            }

                            // Optional: Load profile image with Glide if available
                            // String photoUrl = documentSnapshot.getString("profileImage");
                            // if (photoUrl != null && !photoUrl.isEmpty()) {
                            //     Glide.with(this).load(photoUrl).circleCrop().into(navProfileImage);
                            // }
                        }
                    })
                    .addOnFailureListener(e -> {
                        navUsername.setText("Citizen User");
                    });
        }
    }

    private void checkRealTimeStatus() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            FirebaseFirestore.getInstance()
                    .collection("citizens")
                    .document(currentUser.getUid())
                    .addSnapshotListener(this, (documentSnapshot, e) -> {
                        if (e != null) return;

                        if (documentSnapshot != null && documentSnapshot.exists()) {
                            Boolean isBlocked = documentSnapshot.getBoolean("isBlocked");

                            if (isBlocked != null && isBlocked) {
                                FirebaseAuth.getInstance().signOut();

                                SharedPreferences prefs = getSharedPreferences("ReportLY_Prefs", MODE_PRIVATE);
                                prefs.edit().clear().apply();

                                Toast.makeText(this, "Session Expired: Your account has been suspended.", Toast.LENGTH_LONG).show();

                                Intent intent = new Intent(CitizenHostActivity.this, SignIn.class);
                                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(intent);
                                finish();
                            }
                        }
                    });
        }
    }
}