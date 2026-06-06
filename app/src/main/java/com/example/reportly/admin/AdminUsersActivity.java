package com.example.reportly.admin;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.adapters.AdminUserAdapter;
import com.example.reportly.utils.AuditManager;
import com.example.reportly.models.UserModel;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class AdminUsersActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private AdminUserAdapter adapter;
    private List<UserModel> userList;
    private List<UserModel> fullUserList; // Master list for searching
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_users);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 1. Back Button Logic
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        // 2. Setup RecyclerView
        recyclerView = findViewById(R.id.recycler_users);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        userList = new ArrayList<>();
        fullUserList = new ArrayList<>();

        // Connect Adapter with Block Button Logic
        adapter = new AdminUserAdapter(this, userList, (user, position) -> {
            toggleBlockUser(user);
        });
        recyclerView.setAdapter(adapter);

        // 3. Initialize Database
        db = FirebaseFirestore.getInstance();
        fetchUsers();

        // 4. Search Logic
        EditText searchBar = findViewById(R.id.et_search_users);
        searchBar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterUsers(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void fetchUsers() {
        // Fetch from "citizens" collection based on your screenshot
        db.collection("citizens").get().addOnSuccessListener(snapshots -> {
            userList.clear();
            fullUserList.clear();

            for (DocumentSnapshot doc : snapshots) {
                try {
                    UserModel user = doc.toObject(UserModel.class);
                    if (user != null) {
                        // Ensure UID is set (sometimes it's only in the document ID)
                        if (user.getUid() == null) {
                            user.setUid(doc.getId());
                        }
                        userList.add(user);
                        fullUserList.add(user);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            adapter.notifyDataSetChanged();

        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Error loading users: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    private void filterUsers(String text) {
        List<UserModel> filtered = new ArrayList<>();
        String searchText = text.toLowerCase().trim();

        for (UserModel user : fullUserList) {
            boolean nameMatch = user.getDisplayName() != null && user.getDisplayName().toLowerCase().contains(searchText);
            boolean emailMatch = user.getEmail() != null && user.getEmail().toLowerCase().contains(searchText);

            if (nameMatch || emailMatch) {
                filtered.add(user);
            }
        }
        adapter.setFilteredList(filtered);
    }

    private void toggleBlockUser(UserModel user) {
        // Flip the status
        boolean newStatus = !user.isBlocked();
        String actionType = newStatus ? "BLOCK_USER" : "UNBLOCK_USER";

        // Update Firebase
        db.collection("citizens").document(user.getUid())
                .update("isBlocked", newStatus)
                .addOnSuccessListener(aVoid -> {
                    // 1. Update Local List
                    user.setBlocked(newStatus);
                    adapter.notifyDataSetChanged();

                    // 2. Show Toast
                    String msg = newStatus ? "User Blocked!" : "User Active Again";
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();

                    // 3. --- LOG TO AUDIT SYSTEM ---
                    String details = newStatus
                            ? "Admin blocked user: " + user.getEmail()
                            : "Admin unblocked user: " + user.getEmail();

                    AuditManager.logAction(actionType, user.getUid(), details);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Action Failed", Toast.LENGTH_SHORT).show();
                });
    }
}