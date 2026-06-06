package com.example.reportly.utils; // Note the package name

import android.util.Log;
import com.example.reportly.models.AuditLog; // Import your model
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class AuditManager {

    public static void logAction(String actionType, String targetId, String details) {
        FirebaseUser admin = FirebaseAuth.getInstance().getCurrentUser();

        if (admin == null) return;

        AuditLog log = new AuditLog(
                admin.getUid(),
                admin.getEmail(),
                actionType,
                targetId,
                details
        );

        FirebaseFirestore.getInstance()
                .collection("audit_logs")
                .add(log)
                .addOnSuccessListener(ref -> Log.d("Audit", "Log saved"))
                .addOnFailureListener(e -> Log.e("Audit", "Failed to save log", e));
    }
}