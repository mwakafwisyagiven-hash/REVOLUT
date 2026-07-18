package com.example.revolut;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminPanelActivity extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;

    private RecyclerView recyclerView;
    private ActivityAdapter adapter;
    private List<UserActivity> activities;
    private AdminLocation currentAdminLocation;
    private AdminLocationManager locationManager;
    private SecureCurrencyManager secureManager;

    // Security monitoring
    private TabLayout tabLayout;
    private List<SecurityAlert> securityAlerts;
    private List<SecurityApproval> pendingApprovals;
    private List<IncidentNotification> userMessages;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_admin_panel);

        View root = findViewById(R.id.admin_panel_root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        MaterialToolbar toolbar = findViewById(R.id.admin_toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Command Center");
        }

        toolbar.setNavigationOnClickListener(v -> finish());

        // Initialize security manager
        secureManager = SecureCurrencyManager.getInstance(this);

        // Initialize security monitoring
        securityAlerts = new ArrayList<>();
        pendingApprovals = new ArrayList<>();
        loadSecurityData();

        tabLayout = findViewById(R.id.tab_layout_admin);
        recyclerView = findViewById(R.id.recycler_admin_activities);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Initialize location manager
        locationManager = AdminLocationManager.getInstance();

        // Generate activities from secure manager
        activities = loadRealActivities();
        adapter = new ActivityAdapter(activities);
        recyclerView.setAdapter(adapter);

        // Setup tabs for different views
        setupTabs();

        // Enable swipe to delete/complete for activities
        setupSwipeHandler();

        MaterialButton btnRefresh = findViewById(R.id.btn_refresh_activities);
        btnRefresh.setOnClickListener(v -> {
            v.animate().rotationBy(360).setDuration(600).start();
            refreshActivities();
        });

        // Setup Hub Card Click Listeners
        findViewById(R.id.hub_manage_users).setOnClickListener(v -> {
            Intent intent = new Intent(this, AdminUserManagementActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.hub_tx_control).setOnClickListener(v -> {
            if (tabLayout != null) {
                TabLayout.Tab tab = tabLayout.getTabAt(2); // Pending Approvals
                if (tab != null) tab.select();
            }
        });

        findViewById(R.id.hub_system_health).setOnClickListener(v -> {
            Intent intent = new Intent(this, ITOperationActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.hub_security_monitor).setOnClickListener(v -> {
            if (tabLayout != null) {
                TabLayout.Tab tab = tabLayout.getTabAt(1); // Security Alerts
                if (tab != null) tab.select();
            }
        });

        // Setup stats cards clicks
        findViewById(R.id.card_stat_users).setOnClickListener(v -> {
            Intent intent = new Intent(this, AdminUserManagementActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.card_stat_tx).setOnClickListener(v -> {
            if (tabLayout != null) {
                TabLayout.Tab tab = tabLayout.getTabAt(0); // Activities
                if (tab != null) tab.select();
            }
        });

        findViewById(R.id.card_stat_alerts).setOnClickListener(v -> {
            if (tabLayout != null) {
                TabLayout.Tab tab = tabLayout.getTabAt(1); // Security Alerts
                if (tab != null) tab.select();
            }
        });

        // Initialize location tracking
        initializeLocationTracking();

        // Update real stats
        updateAdminStats();
    }

    private void updateAdminStats() {
        TextView textUsers = findViewById(R.id.text_stat_users);
        TextView textTx = findViewById(R.id.text_stat_tx);
        TextView textAlerts = findViewById(R.id.text_stat_alerts);

        // Get actual counts
        AdminManagementManager mgmt = AdminManagementManager.getInstance(this);
        int userCount = mgmt.getAllUsers().size();
        int txCount = secureManager.getRecentTransactions(100).size();
        int alertCount = IncidentNotificationManager.getInstance(this).getAllIncidents().size();

        if (textUsers != null) textUsers.setText(String.valueOf(userCount));
        if (textTx != null) textTx.setText(String.valueOf(txCount));
        if (textAlerts != null) textAlerts.setText(String.valueOf(alertCount));
    }

    private void refreshData() {
        activities = loadRealActivities();
        loadSecurityData();
        updateAdminStats();
        
        // Update current tab
        if (tabLayout != null) {
            int currentTab = tabLayout.getSelectedTabPosition();
            if (currentTab == 0) showActivities();
            else if (currentTab == 1) showSecurityAlerts();
            else if (currentTab == 2) showPendingApprovals();
            else if (currentTab == 3) showUserMessages();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshActivities();
    }

    private void refreshActivities() {
        activities.clear();
        activities.addAll(loadRealActivities());
        
        loadSecurityData();
        
        // Refresh the current visible tab
        if (tabLayout != null) {
            int selectedTab = tabLayout.getSelectedTabPosition();
            switch (selectedTab) {
                case 0: showActivities(); break;
                case 1: showSecurityAlerts(); break;
                case 2: showPendingApprovals(); break;
                case 3: showUserMessages(); break;
            }
        } else {
            adapter.notifyDataSetChanged();
        }
        
        updateAdminStats();
    }

    private List<UserActivity> loadRealActivities() {
        List<UserActivity> list = new ArrayList<>();
        Map<String, String> transactions = secureManager.getRecentTransactions(50);
        
        List<Map.Entry<String, String>> entryList = new ArrayList<>(transactions.entrySet());
        // Sort by timestamp if possible, but Map doesn't guarantee order. 
        // SecureCurrencyManager uses UUID as key, so let's just reverse the list if it's based on insertion.
        // Actually, we should probably add them and then sort the UserActivity list.

        for (Map.Entry<String, String> entry : entryList) {
            String decrypted = entry.getValue();
            String[] parts = decrypted.split("\\|");
            if (parts.length >= 5) {
                try {
                    String userId = parts[0];
                    double amount = Double.parseDouble(parts[1]);
                    String from = parts[2];
                    String to = parts[3];
                    long timestamp = Long.parseLong(parts[4]);
                    
                    list.add(new UserActivity(
                        userId,
                        "Currency Exchange", 
                        "Converted " + from + " " + String.format(Locale.US, "%,.2f", amount) + " to " + to,
                        new Date(timestamp)
                    ));
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
        
        // Sort by date descending
        Collections.sort(list, (a, b) -> b.timestamp.compareTo(a.timestamp));

        // If no real data yet, keep a few mocks so it's not empty
        if (list.isEmpty()) {
            list.addAll(generateMockActivities());
        }
        
        return list;
    }

    private List<UserActivity> generateMockActivities() {
        List<UserActivity> list = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

        try {
            list.add(new UserActivity("John Doe", "Currency Conversion", "Converted TSh 50,000 to EUR", sdf.parse("2024-01-15 14:30:00")));
            list.add(new UserActivity("Jane Smith", "Bank Deposit", "Deposited TSh 200,000 via NMB", sdf.parse("2024-01-15 13:45:00")));
            list.add(new UserActivity("Mike Johnson", "Flight Payment", "Paid TSh 150,000 for flight ticket via CRDB", sdf.parse("2024-01-15 12:20:00")));
            list.add(new UserActivity("Sarah Wilson", "Bill Payment", "Paid electricity bill TSh 75,000 via NMB", sdf.parse("2024-01-15 11:10:00")));
            list.add(new UserActivity("David Brown", "Hotel Booking", "Booked hotel for TSh 120,000 via EXIM", sdf.parse("2024-01-15 10:05:00")));
            list.add(new UserActivity("Emma Davis", "Currency Conversion", "Converted USD 500 to TZS", sdf.parse("2024-01-15 09:30:00")));
            list.add(new UserActivity("Chris Miller", "Product Purchase", "Bought electronics for TSh 300,000 via PHONE", sdf.parse("2024-01-14 16:45:00")));
            list.add(new UserActivity("Lisa Garcia", "Bank Withdrawal", "Withdrew TSh 80,000 via CRDB", sdf.parse("2024-01-14 15:20:00")));
        } catch (Exception e) {
            // Fallback if parsing fails
            list.add(new UserActivity("John Doe", "Currency Conversion", "Converted TSh 50,000 to EUR", new Date()));
        }

        return list;
    }

    private void setupSwipeHandler() {
        ItemTouchHelper.SimpleCallback itemTouchHelperCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder, RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                if (tabLayout.getSelectedTabPosition() == 0) {
                    UserActivity activity = activities.get(position);
                    Toast.makeText(AdminPanelActivity.this, "Muamala wa " + activity.username + " umekamilika!", Toast.LENGTH_SHORT).show();
                    activities.remove(position);
                    adapter.notifyItemRemoved(position);
                } else {
                    // Refresh current tab if swiped on others (optional logic)
                    refreshActivities();
                }
            }
        };
        new ItemTouchHelper(itemTouchHelperCallback).attachToRecyclerView(recyclerView);
    }

    private void setupTabs() {
        if (tabLayout != null) {
            tabLayout.addTab(tabLayout.newTab().setText("Activities"));
            tabLayout.addTab(tabLayout.newTab().setText("Alerts"));
            tabLayout.addTab(tabLayout.newTab().setText("Approvals"));
            tabLayout.addTab(tabLayout.newTab().setText("Messages"));

            tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
                @Override
                public void onTabSelected(TabLayout.Tab tab) {
                    switch (tab.getPosition()) {
                        case 0:
                            showActivities();
                            break;
                        case 1:
                            showSecurityAlerts();
                            break;
                        case 2:
                            showPendingApprovals();
                            break;
                        case 3:
                            showUserMessages();
                            break;
                    }
                }

                @Override
                public void onTabUnselected(TabLayout.Tab tab) {}

                @Override
                public void onTabReselected(TabLayout.Tab tab) {}
            });
        }
    }

    private void loadSecurityData() {
        securityAlerts.clear();
        pendingApprovals.clear();
        userMessages = new ArrayList<>();

        List<IncidentNotification> allIncidents = IncidentNotificationManager.getInstance(this).getAllIncidents();
        
        for (IncidentNotification incident : allIncidents) {
            if ("TRANSACTION_APPROVAL".equals(incident.getType()) || "LOAN_APPROVAL".equals(incident.getType())) {
                pendingApprovals.add(new SecurityApproval(
                    incident.getTitle(),
                    incident.getDescription(),
                    incident.getUserId(),
                    incident.getAmount(),
                    incident.getCreatedDate(),
                    incident.getIncidentId()
                ));
            } else if ("MESSAGE".equals(incident.getType())) {
                userMessages.add(incident);
            } else {
                securityAlerts.add(new SecurityAlert(
                    incident.getTitle(),
                    incident.getDescription(),
                    incident.getSeverity(),
                    incident.getCreatedDate()
                ));
            }
        }

        // If no real data yet, add a few mocks
        if (securityAlerts.isEmpty() && pendingApprovals.isEmpty() && userMessages.isEmpty()) {
            securityAlerts.add(new SecurityAlert("High Amount Transaction", "User attempted TSh 5,000,000 conversion", "WARNING", new Date()));
            securityAlerts.add(new SecurityAlert("Suspicious Activity", "Multiple failed login attempts from same IP", "CRITICAL", new Date()));
            securityAlerts.add(new SecurityAlert("Fraud Detection", "Unusual transaction pattern detected", "HIGH", new Date()));

            pendingApprovals.add(new SecurityApproval("Transaction Approval", "Large currency conversion requires approval", "user123", 2500000.0, new Date(), "MOCK_1"));
            pendingApprovals.add(new SecurityApproval("Account Verification", "New user registration needs verification", "user456", 0.0, new Date(), "MOCK_2"));
        }
    }

    private void showActivities() {
        adapter = new ActivityAdapter(activities);
        recyclerView.setAdapter(adapter);
    }

    private void showSecurityAlerts() {
        SecurityAlertAdapter alertAdapter = new SecurityAlertAdapter(securityAlerts);
        recyclerView.setAdapter(alertAdapter);
    }

    private void showPendingApprovals() {
        SecurityApprovalAdapter approvalAdapter = new SecurityApprovalAdapter(pendingApprovals);
        recyclerView.setAdapter(approvalAdapter);
    }

    private void showUserMessages() {
        UserMessageAdapter messageAdapter = new UserMessageAdapter(userMessages);
        recyclerView.setAdapter(messageAdapter);
    }

    private void initializeLocationTracking() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            getCurrentLocation();
        }
    }

    private void getCurrentLocation() {
        try {
            LocationManager locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
            if (locationManager != null) {
                Location location = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                if (location != null) {
                    currentAdminLocation = new AdminLocation(location);
                    currentAdminLocation.setActivityType("Admin Login");
                    currentAdminLocation.setAdminUsername("ADMIN");
                    currentAdminLocation.setCity("Dar es Salaam"); // Default for demo
                    currentAdminLocation.setCountry("Tanzania");

                    // Add to location manager
                    this.locationManager.setCurrentAdminLocation(currentAdminLocation);

                    Toast.makeText(this, "Admin location tracked: " +
                            currentAdminLocation.getCoordinatesString(), Toast.LENGTH_SHORT).show();
                }
            }
        } catch (SecurityException e) {
            Toast.makeText(this, "Location permission required", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getCurrentLocation();
            } else {
                Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    public AdminLocation getCurrentAdminLocation() {
        return currentAdminLocation;
    }

    private static class UserActivity {
        String username;
        String activityType;
        String description;
        Date timestamp;
        AdminLocation location;
        String adminApprovalSignature; // Admin who approved/signed this activity

        UserActivity(String username, String activityType, String description, Date timestamp) {
            this.username = username;
            this.activityType = activityType;
            this.description = description;
            this.timestamp = timestamp;
            this.adminApprovalSignature = null;
        }

        UserActivity(String username, String activityType, String description, Date timestamp, AdminLocation location) {
            this.username = username;
            this.activityType = activityType;
            this.description = description;
            this.timestamp = timestamp;
            this.location = location;
            this.adminApprovalSignature = null;
        }

        UserActivity(String username, String activityType, String description, Date timestamp,
                     AdminLocation location, String adminApprovalSignature) {
            this.username = username;
            this.activityType = activityType;
            this.description = description;
            this.timestamp = timestamp;
            this.location = location;
            this.adminApprovalSignature = adminApprovalSignature;
        }
    }

    private static class ActivityAdapter extends RecyclerView.Adapter<ActivityAdapter.ViewHolder> {

        private List<UserActivity> activities;
        private SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());

        ActivityAdapter(List<UserActivity> activities) {
            this.activities = activities;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_admin_activity, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            UserActivity activity = activities.get(position);
            holder.username.setText(activity.username);
            holder.activityType.setText(activity.activityType);
            holder.description.setText(activity.description);
            holder.timestamp.setText(sdf.format(activity.timestamp));

            // Make username clickable to go to details
            holder.username.setOnClickListener(v -> {
                AdminManagementManager mgmt = AdminManagementManager.getInstance(v.getContext());
                User user = mgmt.getUserByUsername(activity.username);
                if (user != null) {
                    Intent intent = new Intent(v.getContext(), UserDetailsActivity.class);
                    intent.putExtra("USER_ID", user.getUserId());
                    v.getContext().startActivity(intent);
                } else {
                    Toast.makeText(v.getContext(), "User data not found for " + activity.username, Toast.LENGTH_SHORT).show();
                }
            });

            // Show location if available
            if (activity.location != null && activity.location.isValid()) {
                holder.location.setText("📍 " + activity.location.getLocationString());
                holder.location.setVisibility(View.VISIBLE);
            } else {
                holder.location.setVisibility(View.GONE);
            }

            // Show admin signature if available
            if (activity.adminApprovalSignature != null && !activity.adminApprovalSignature.isEmpty()) {
                holder.adminSignature.setText("✓ Signed by: " + activity.adminApprovalSignature);
                holder.adminSignature.setVisibility(View.VISIBLE);
            } else {
                holder.adminSignature.setVisibility(View.GONE);
            }
        }

        @Override
        public int getItemCount() {
            return activities.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView username;
            TextView activityType;
            TextView description;
            TextView timestamp;
            TextView location;
            TextView adminSignature;

            ViewHolder(View itemView) {
                super(itemView);
                username = itemView.findViewById(R.id.text_activity_username);
                activityType = itemView.findViewById(R.id.text_activity_type);
                description = itemView.findViewById(R.id.text_activity_description);
                timestamp = itemView.findViewById(R.id.text_activity_timestamp);
                location = itemView.findViewById(R.id.text_activity_location);
                adminSignature = itemView.findViewById(R.id.text_activity_admin_signature);
            }
        }
    }

    // Security Alert class
    private static class SecurityAlert {
        String title;
        String description;
        String severity;
        Date timestamp;

        SecurityAlert(String title, String description, String severity, Date timestamp) {
            this.title = title;
            this.description = description;
            this.severity = severity;
            this.timestamp = timestamp;
        }
    }

    // Security Approval class
    private static class SecurityApproval {
        String type;
        String description;
        String userId;
        double amount;
        Date timestamp;
        String incidentId;

        SecurityApproval(String type, String description, String userId, double amount, Date timestamp, String incidentId) {
            this.type = type;
            this.description = description;
            this.userId = userId;
            this.amount = amount;
            this.timestamp = timestamp;
            this.incidentId = incidentId;
        }
    }

    private class UserMessageAdapter extends RecyclerView.Adapter<UserMessageAdapter.ViewHolder> {
        private List<IncidentNotification> messages;
        private SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault());

        UserMessageAdapter(List<IncidentNotification> messages) {
            this.messages = messages;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_user_message, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            IncidentNotification msg = messages.get(position);
            holder.user.setText(msg.getUserId());
            holder.content.setText(msg.getDescription());
            holder.time.setText(sdf.format(msg.getCreatedDate()));
            holder.status.setText(msg.getStatus());

            if ("RESOLVED".equals(msg.getStatus())) {
                holder.status.setBackgroundColor(0xFFDCFCE7);
                holder.status.setTextColor(0xFF166534);
                holder.layoutReply.setVisibility(View.VISIBLE);
                holder.adminReplyText.setText(msg.getResolution());
                holder.btnReply.setVisibility(View.GONE);
            } else {
                holder.status.setBackgroundColor(0xFFDBEAFE);
                holder.status.setTextColor(0xFF2563EB);
                holder.layoutReply.setVisibility(View.GONE);
                holder.btnReply.setVisibility(View.VISIBLE);
            }

            holder.btnReply.setOnClickListener(v -> {
                showReplyDialog(msg);
            });
        }

        private void showReplyDialog(IncidentNotification msg) {
            com.google.android.material.dialog.MaterialAlertDialogBuilder builder = new com.google.android.material.dialog.MaterialAlertDialogBuilder(AdminPanelActivity.this);
            builder.setTitle("Reply to " + msg.getUserId());
            
            final com.google.android.material.textfield.TextInputEditText input = new com.google.android.material.textfield.TextInputEditText(AdminPanelActivity.this);
            input.setHint("Type your response...");
            android.widget.FrameLayout container = new android.widget.FrameLayout(AdminPanelActivity.this);
            android.widget.FrameLayout.LayoutParams params = new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.leftMargin = 50; params.rightMargin = 50;
            input.setLayoutParams(params);
            container.addView(input);
            builder.setView(container);

            builder.setPositiveButton("Send", (dialog, which) -> {
                String reply = input.getText().toString();
                if (!reply.isEmpty()) {
                    String adminSig = getIntent().getStringExtra("ADMIN_SIGNATURE");
                    if (adminSig == null) adminSig = "Admin_Support";

                    IncidentNotificationManager.getInstance(AdminPanelActivity.this)
                        .resolveIncident(msg.getIncidentId(), reply, adminSig);
                    refreshActivities();
                    loadSecurityData(); // Reload data to show updated status
                    showUserMessages(); // Refresh the current view
                    Toast.makeText(AdminPanelActivity.this, "Reply sent!", Toast.LENGTH_SHORT).show();
                }
            });
            builder.setNegativeButton("Cancel", null);
            builder.show();
        }

        @Override
        public int getItemCount() {
            return messages.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView user, content, time, status, adminReplyText;
            View layoutReply;
            MaterialButton btnReply;

            ViewHolder(View itemView) {
                super(itemView);
                user = itemView.findViewById(R.id.text_message_user);
                content = itemView.findViewById(R.id.text_message_content);
                time = itemView.findViewById(R.id.text_message_time);
                status = itemView.findViewById(R.id.text_message_status);
                adminReplyText = itemView.findViewById(R.id.text_admin_reply_content);
                layoutReply = itemView.findViewById(R.id.layout_admin_reply);
                btnReply = itemView.findViewById(R.id.btn_reply_message);
            }
        }
    }

    // Security Alert Adapter
    private class SecurityAlertAdapter extends RecyclerView.Adapter<SecurityAlertAdapter.ViewHolder> {
        private List<SecurityAlert> alerts;
        private SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());

        SecurityAlertAdapter(List<SecurityAlert> alerts) {
            this.alerts = alerts;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_security_alert, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            SecurityAlert alert = alerts.get(holder.getAdapterPosition());
            holder.title.setText(alert.title);
            holder.description.setText(alert.description);
            holder.severity.setText(alert.severity);
            holder.timestamp.setText(sdf.format(alert.timestamp));

            // Set severity color
            switch (alert.severity.toUpperCase()) {
                case "CRITICAL":
                    holder.severity.setTextColor(0xFFFF4444);
                    break;
                case "HIGH":
                    holder.severity.setTextColor(0xFFFF8800);
                    break;
                case "WARNING":
                    holder.severity.setTextColor(0xFFFFDD44);
                    break;
                default:
                    holder.severity.setTextColor(0xFF888888);
                    break;
            }
        }

        @Override
        public int getItemCount() {
            return alerts.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView title;
            TextView description;
            TextView severity;
            TextView timestamp;

            ViewHolder(View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.text_alert_title);
                description = itemView.findViewById(R.id.text_alert_description);
                severity = itemView.findViewById(R.id.text_alert_severity);
                timestamp = itemView.findViewById(R.id.text_alert_timestamp);
            }
        }
    }

    // Security Approval Adapter
    private class SecurityApprovalAdapter extends RecyclerView.Adapter<SecurityApprovalAdapter.ViewHolder> {
        private List<SecurityApproval> approvals;
        private SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());

        SecurityApprovalAdapter(List<SecurityApproval> approvals) {
            this.approvals = approvals;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_security_approval, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            SecurityApproval approval = approvals.get(holder.getAdapterPosition());
            holder.type.setText(approval.type);
            holder.description.setText(approval.description);
            holder.userId.setText("User: " + approval.userId);
            holder.amount.setText(approval.amount > 0 ? "Amount: TSh " + String.format(Locale.US, "%,.0f", approval.amount) : "N/A");
            holder.timestamp.setText(sdf.format(approval.timestamp));

            holder.btnApprove.setOnClickListener(v -> {
                int currentPos = holder.getAdapterPosition();
                if (currentPos != RecyclerView.NO_POSITION) {
                    SecurityApproval currentApproval = approvals.get(currentPos);
                    
                    // Add admin signature when approving
                    String adminSig = getIntent().getStringExtra("ADMIN_SIGNATURE");
                    if (adminSig == null) adminSig = "ADMIN_MANUAL";
                    
                    // 1. Report as resolved in Incident Manager (UI update)
                    IncidentNotificationManager.getInstance(AdminPanelActivity.this)
                        .resolveIncident(currentApproval.incidentId,
                                       "Approved by Admin via Panel", adminSig);

                    // 2. Actually update the transaction status in Secure Manager or update user permissions
                    // In this demo, 'Requires Approval' usually means the transaction was pending.
                    // We'll update the user's transaction history or balance if needed.
                    SecureCurrencyManager.getInstance(AdminPanelActivity.this).incrementTransactionCount();
                    SecureCurrencyManager.getInstance(AdminPanelActivity.this).incrementDailyAmount(currentApproval.amount);
                    
                    // 3. Update the global incident status in AdminManagementManager as well
                    AdminManagementManager.getInstance(AdminPanelActivity.this)
                        .resolveIncident(currentApproval.incidentId, "Approved: " + currentApproval.description, adminSig);

                    Toast.makeText(AdminPanelActivity.this, "Transaction Approved & Finalized by " + adminSig, Toast.LENGTH_SHORT).show();
                    approvals.remove(currentPos);
                    notifyItemRemoved(currentPos);
                    updateAdminStats();
                }
            });

            holder.btnReject.setOnClickListener(v -> {
                int currentPos = holder.getAdapterPosition();
                if (currentPos != RecyclerView.NO_POSITION) {
                    SecurityApproval currentApproval = approvals.get(currentPos);
                    
                    String adminSig = getIntent().getStringExtra("ADMIN_SIGNATURE");
                    if (adminSig == null) adminSig = "ADMIN_MANUAL";

                    // Mark as resolved but REJECTED
                    AdminManagementManager.getInstance(AdminPanelActivity.this)
                        .resolveIncident(currentApproval.incidentId, "REJECTED by Admin", adminSig);

                    Toast.makeText(AdminPanelActivity.this, "Transaction REJECTED for " + currentApproval.userId, Toast.LENGTH_SHORT).show();
                    approvals.remove(currentPos);
                    notifyItemRemoved(currentPos);
                    updateAdminStats();
                }
            });
        }

        @Override
        public int getItemCount() {
            return approvals.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView type;
            TextView description;
            TextView userId;
            TextView amount;
            TextView timestamp;
            MaterialButton btnApprove;
            MaterialButton btnReject;

            ViewHolder(View itemView) {
                super(itemView);
                type = itemView.findViewById(R.id.text_approval_type);
                description = itemView.findViewById(R.id.text_approval_description);
                userId = itemView.findViewById(R.id.text_approval_user);
                amount = itemView.findViewById(R.id.text_approval_amount);
                timestamp = itemView.findViewById(R.id.text_approval_timestamp);
                btnApprove = itemView.findViewById(R.id.btn_approve);
                btnReject = itemView.findViewById(R.id.btn_reject);
            }
        }
    }
}