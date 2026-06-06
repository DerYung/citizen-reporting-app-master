package com.example.reportly.citizen;

import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.RecyclerView;
import com.example.reportly.R;
import com.example.reportly.adapters.NotificationAdapter;
import com.example.reportly.models.NotificationItem;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import java.util.ArrayList;
import java.util.List;

public class CitizenNotificationActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private NotificationAdapter adapter;
    private List<NotificationItem> notificationList = new ArrayList<>();
    private View emptyView;
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_citizen_notification);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        // Setup Toolbar
        Toolbar toolbar = findViewById(R.id.notifToolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Initialize UI
        recyclerView = findViewById(R.id.rvNotifications);
        emptyView = findViewById(R.id.emptyNotifView);

        adapter = new NotificationAdapter(notificationList);
        recyclerView.setAdapter(adapter);

        fetchNotifications();
    }

    private void fetchNotifications() {
        if (auth.getCurrentUser() == null) return;
        String userId = auth.getCurrentUser().getUid();

        // Real-time listener - red dots show based on isRead field from Firestore
        // Red dot only disappears when user clicks individual notification (handled in adapter)
        db.collection("citizen_notifications")
                .document(userId)
                .collection("my_alerts")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;

                    notificationList.clear();
                    for (DocumentSnapshot doc : value.getDocuments()) {
                        NotificationItem item = doc.toObject(NotificationItem.class);
                        if (item != null) {
                            item.setNotificationId(doc.getId());
                            notificationList.add(item);
                        }
                    }
                    adapter.notifyDataSetChanged();

                    // Toggle empty view logic
                    boolean isEmpty = notificationList.isEmpty();
                    emptyView.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
                    recyclerView.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
                });
    }
}
