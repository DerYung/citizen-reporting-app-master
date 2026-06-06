package com.example.reportly.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;


import com.example.reportly.SplashScreen;
import com.example.reportly.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class AdminHostActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private DrawerLayout drawerLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_host);

        // Initialize the DrawerLayout variable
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

        //unable the item in the middle and replace with floating button
        bottomNavigationView.setBackground(null);
        bottomNavigationView.getMenu().getItem(2).setEnabled(false);

        findViewById(R.id.fab).setOnClickListener(view -> {
            Intent intent = new Intent(AdminHostActivity.this, AdminCreateReportActivity.class);

            startActivity(intent);
        });

        NavigationView navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this); // Listen for sidebar clicks

        updateNavHeader();

    }

    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.nav_dashboard) {
            // Already there
        } else if (id == R.id.nav_users) {
            Intent intent = new Intent(this, AdminUsersActivity.class);
            startActivity(intent);
        } else if (id == R.id.nav_audit) {
            // Remove the Toast and add this:
            Intent intent = new Intent(this, AuditLogActivity.class);
            startActivity(intent);
        } else if (id == R.id.nav_about) {
            // Show a professional Dialog instead of a Toast
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("About ReportLY")
                    .setMessage("Version 1.0.0\n\nReportLY helps admins manage citizen reports efficiently.\n\n© 2025 ReportLY Inc.")
                    .setIcon(R.mipmap.ic_launcher)
                    .setPositiveButton("Close", null)
                    .show();

        } else if (id == R.id.nav_logout) {
            // 1. Show confirmation dialog before kicking them out
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to logout?")
                    .setPositiveButton("Yes, Logout", (dialog, which) -> {
                        performLogout();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }

        if (drawerLayout != null) {
            drawerLayout.closeDrawer(GravityCompat.START);
        }
        return true;
    }

    // FIX 4: Public method for Fragment to access
    public void openDrawer() {
        if (drawerLayout != null) {
            drawerLayout.openDrawer(GravityCompat.START);
        }
    }

    private void performLogout() {
        // 1. Sign out from Firebase
        FirebaseAuth.getInstance().signOut();

        // 2. Clear "Remember Me" preferences
        getSharedPreferences("ReportLY_Prefs", MODE_PRIVATE).edit().clear().apply();

        // 3. Redirect to MAIN ACTIVITY (The one that hosts the Role Selection)
        Intent intent = new Intent(this, SplashScreen.class);

        // 4. Clear the back stack so they can't return to the Admin Dashboard
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        startActivity(intent);
        finish();
    }

    // Add this method to AdminHostActivity.java
    private void updateNavHeader() {
        NavigationView navigationView = findViewById(R.id.nav_view);
        // If not using binding: NavigationView navigationView = findViewById(R.id.nav_view);

        // 1. Get the Header View at index 0
        View headerView = navigationView.getHeaderView(0);

        // 2. Find the views inside the header!
        ImageView navProfileImage = headerView.findViewById(R.id.profile_image);
        TextView navUsername = headerView.findViewById(R.id.nav_header_title);
        TextView navUserEmail = headerView.findViewById(R.id.nav_header_subtitle);

        // 3. Get Current User Info
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user != null) {
            // Set Email immediately from Firebase Auth
            navUserEmail.setText(user.getEmail());

            // 4. Fetch detailed info (Name & Photo URL) from Firestore collection
            FirebaseFirestore.getInstance().collection("admins").document(user.getUid())
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {

                            String fullName = documentSnapshot.getString("displayName"); // Make sure field name matches your DB
                            if (fullName != null && !fullName.isEmpty()) {
                                navUsername.setText(fullName);
                            }

                            // Get Photo URL and load it
                            String photoUrl = documentSnapshot.getString("profileImage"); // Make sure field name matches your DB
                            if (photoUrl != null && !photoUrl.isEmpty()) {
                                // Using Glide library to load image (Recommended)
                                // Make sure you have Glide added to build.gradle dependencies
                            /*
                            Glide.with(this)
                                    .load(photoUrl)
                                    .placeholder(R.drawable.default_profile_icon) // Add a default drawable
                                    .circleCrop()
                                    .into(navProfileImage);
                             */
                                // If you don't have Glide, comment out the block above.
                            }
                        }
                    })
                    .addOnFailureListener(e -> {
                        // Handle error silently or log it
                        navUsername.setText("Admin User");
                    });
        }
    }
}