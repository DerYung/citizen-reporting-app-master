package com.example.reportly.admin;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.reportly.R;
import com.example.reportly.adapters.NotificationAdapter;
import com.example.reportly.models.NotificationItem;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import java.util.ArrayList;
import java.util.List;
import com.google.firebase.firestore.ListenerRegistration;

public class AdminNotificationActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private NotificationAdapter adapter;
    private List<NotificationItem> notificationList;
    private ListenerRegistration notificationListener;
    private View emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_notification);

        // Back Button Logic
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.notificationRecyclerView);
        emptyView = findViewById(R.id.emptyNotifView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        notificationList = new ArrayList<>();
        // Use NotificationAdapter with isAdminMode = true
        adapter = new NotificationAdapter(notificationList, true);
        recyclerView.setAdapter(adapter);

        loadNotifications();
    }

    private void loadNotifications() {
        notificationListener = FirebaseFirestore.getInstance()
                .collection("admin_notifications")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Toast.makeText(this, "Listen failed.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (value != null) {
                        notificationList.clear();
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            NotificationItem item = doc.toObject(NotificationItem.class);
                            if (item != null) {
                                // Set the document ID so adapter can update it
                                item.setNotificationId(doc.getId());
                                notificationList.add(item);
                            }
                        }
                        adapter.notifyDataSetChanged();

                        // Toggle empty view
                        boolean isEmpty = notificationList.isEmpty();
                        if (emptyView != null) {
                            emptyView.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
                            recyclerView.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
                        }
                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (notificationListener != null) {
            notificationListener.remove();
        }
    }
}
