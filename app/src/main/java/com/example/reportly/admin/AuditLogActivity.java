package com.example.reportly.admin;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.adapters.AuditLogAdapter;
import com.example.reportly.models.AuditLog;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class AuditLogActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private AuditLogAdapter adapter;
    private List<AuditLog> logList;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_audit_log);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 2. BACK BUTTON LOGIC
        findViewById(R.id.btn_back).setOnClickListener(v -> {
            finish();
        });

        // Initialize UI
        recyclerView = findViewById(R.id.recyclerViewAudit);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        logList = new ArrayList<>();
        adapter = new AuditLogAdapter(logList);
        recyclerView.setAdapter(adapter);

        // Initialize Firebase
        db = FirebaseFirestore.getInstance();

        fetchAuditLogs();
    }

    private void fetchAuditLogs() {
        db.collection("audit_logs")
                .orderBy("timestamp", Query.Direction.DESCENDING) // Show newest first
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        List<AuditLog> logs = queryDocumentSnapshots.toObjects(AuditLog.class);
                        logList.clear();
                        logList.addAll(logs);
                        adapter.notifyDataSetChanged();
                    } else {
                        Toast.makeText(this, "No audit logs found.", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error fetching logs: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}