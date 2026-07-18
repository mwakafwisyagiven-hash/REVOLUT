package com.example.revolut;

import android.content.DialogInterface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

/**
 * Admin User Management Activity - manage users and incidents with admin authentication
 */
public class AdminUserManagementActivity extends AppCompatActivity {

    private RecyclerView recyclerViewUsers;
    private RecyclerView recyclerViewIncidents;
    private UserAdapter userAdapter;
    private IncidentAdapter incidentAdapter;
    private AdminManagementManager adminManager;
    private String currentAdminUsername = "ADMIN";
    private TabLayout tabLayout;
    private MaterialButton btnAddUser;
    private MaterialButton btnReportIncident;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_user_management);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.admin_user_mgmt_root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        // Setup toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar_user_mgmt);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("User Management");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // Initialize manager
        adminManager = AdminManagementManager.getInstance(this);

        // Setup views
        tabLayout = findViewById(R.id.tab_layout_user_mgmt);
        recyclerViewUsers = findViewById(R.id.recycler_users);
        recyclerViewIncidents = findViewById(R.id.recycler_incidents);
        btnAddUser = findViewById(R.id.btn_add_new_user);
        btnReportIncident = findViewById(R.id.btn_report_incident);

        recyclerViewUsers.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewIncidents.setLayoutManager(new LinearLayoutManager(this));

        setupTabs();
        setupButtons();
        loadUsers();
    }

    private void setupTabs() {
        tabLayout.addTab(tabLayout.newTab().setText("Users (" + adminManager.getAllUsers().size() + ")"));
        tabLayout.addTab(tabLayout.newTab().setText("Incidents (" + adminManager.getAllIncidents().size() + ")"));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() == 0) {
                    loadUsers();
                    recyclerViewUsers.setVisibility(View.VISIBLE);
                    recyclerViewIncidents.setVisibility(View.GONE);
                    btnAddUser.setVisibility(View.VISIBLE);
                    btnReportIncident.setVisibility(View.GONE);
                } else {
                    loadIncidents();
                    recyclerViewUsers.setVisibility(View.GONE);
                    recyclerViewIncidents.setVisibility(View.VISIBLE);
                    btnAddUser.setVisibility(View.GONE);
                    btnReportIncident.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setupButtons() {
        btnAddUser.setOnClickListener(v -> showAddUserDialog());
        btnReportIncident.setOnClickListener(v -> showReportIncidentDialog());
    }

    private void loadUsers() {
        List<User> users = adminManager.getAllUsers();
        userAdapter = new UserAdapter(users, this::onUserSelected);
        recyclerViewUsers.setAdapter(userAdapter);
    }

    private void loadIncidents() {
        List<IncidentNotification> incidents = adminManager.getAllIncidents();
        incidentAdapter = new IncidentAdapter(incidents, this::onIncidentSelected);
        recyclerViewIncidents.setAdapter(incidentAdapter);
    }

    private void showAddUserDialog() {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_user, null);
        builder.setView(dialogView);
        builder.setTitle("Add New User");

        TextInputEditText inputUsername = dialogView.findViewById(R.id.input_username);
        TextInputEditText inputEmail = dialogView.findViewById(R.id.input_email);
        TextInputEditText inputPhone = dialogView.findViewById(R.id.input_phone);
        TextInputEditText inputPassword = dialogView.findViewById(R.id.input_password);
        TextInputEditText inputRole = dialogView.findViewById(R.id.input_role);

        builder.setPositiveButton("Add User", (dialog, which) -> {
            String username = inputUsername.getText() != null ? inputUsername.getText().toString().trim() : "";
            String email = inputEmail.getText() != null ? inputEmail.getText().toString().trim() : "";
            String phone = inputPhone.getText() != null ? inputPhone.getText().toString().trim() : "";
            String password = inputPassword.getText() != null ? inputPassword.getText().toString() : "";
            String role = inputRole.getText() != null ? inputRole.getText().toString().trim() : "USER";

            if (TextUtils.isEmpty(username) || TextUtils.isEmpty(email) || TextUtils.isEmpty(phone) || TextUtils.isEmpty(password)) {
                Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
                return;
            }

            User newUser = new User(username, email, phone, password, role);
            if (adminManager.addUser(newUser, currentAdminUsername)) {
                Toast.makeText(this, "User added successfully by " + currentAdminUsername, Toast.LENGTH_SHORT).show();
                loadUsers();
                updateTabCount();
            } else {
                Toast.makeText(this, "Failed to add user", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showReportIncidentDialog() {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_report_incident, null);
        builder.setView(dialogView);
        builder.setTitle("Report Incident");

        TextInputEditText inputTitle = dialogView.findViewById(R.id.input_incident_title);
        TextInputEditText inputDescription = dialogView.findViewById(R.id.input_incident_description);
        TextInputEditText inputSeverity = dialogView.findViewById(R.id.input_incident_severity);
        TextInputEditText inputType = dialogView.findViewById(R.id.input_incident_type);
        TextInputEditText inputUserId = dialogView.findViewById(R.id.input_incident_user_id);

        // Set hints for better UX
        inputSeverity.setHint("LOW, MEDIUM, HIGH, CRITICAL");
        inputType.setHint("FRAUD, UNAUTHORIZED_ACCESS, SUSPICIOUS_ACTIVITY, etc.");

        builder.setPositiveButton("Report", (dialog, which) -> {
            String title = inputTitle.getText() != null ? inputTitle.getText().toString().trim() : "";
            String description = inputDescription.getText() != null ? inputDescription.getText().toString().trim() : "";
            String severity = inputSeverity.getText() != null ? inputSeverity.getText().toString().trim() : "MEDIUM";
            String type = inputType.getText() != null ? inputType.getText().toString().trim() : "SYSTEM_ERROR";
            String userId = inputUserId.getText() != null ? inputUserId.getText().toString().trim() : "";

            if (TextUtils.isEmpty(title) || TextUtils.isEmpty(description)) {
                Toast.makeText(this, "Please fill incident title and description", Toast.LENGTH_SHORT).show();
                return;
            }

            IncidentNotification incident = new IncidentNotification(title, description, severity, type);
            if (!TextUtils.isEmpty(userId)) {
                incident.setUserId(userId);
            }

            if (adminManager.reportIncident(incident, currentAdminUsername)) {
                Toast.makeText(this, "Incident reported and signed by " + currentAdminUsername, Toast.LENGTH_SHORT).show();
                loadIncidents();
                updateTabCount();
            } else {
                Toast.makeText(this, "Failed to report incident", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void onUserSelected(User user) {
        android.content.Intent intent = new android.content.Intent(this, UserDetailsActivity.class);
        intent.putExtra("USER_ID", user.getUserId());
        startActivity(intent);
    }

    private void onIncidentSelected(IncidentNotification incident) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle("Incident: " + incident.getIncidentId());

        StringBuilder message = new StringBuilder();
        message.append("Title: ").append(incident.getTitle()).append("\n");
        message.append("Description: ").append(incident.getDescription()).append("\n");
        message.append("Severity: ").append(incident.getSeverity()).append("\n");
        message.append("Type: ").append(incident.getType()).append("\n");
        message.append("Status: ").append(incident.getStatus()).append("\n");
        message.append("Reported By: ").append(incident.getReportedBy()).append("\n");
        if (incident.getAdminSignature() != null) {
            message.append("Admin Signature: ").append(incident.getAdminSignature());
        }

        builder.setMessage(message.toString());
        builder.setPositiveButton("Resolve", (dialog, which) -> showResolveIncidentDialog(incident));
        builder.setNegativeButton("Assign To Me", (dialog, which) -> {
            if (adminManager.resolveIncident(incident.getIncidentId(), "Assigned for investigation", currentAdminUsername)) {
                Toast.makeText(this, "Incident assigned and signed by " + currentAdminUsername, Toast.LENGTH_SHORT).show();
                loadIncidents();
            }
        });
        builder.setNeutralButton("Close", null);
        builder.show();
    }

    private void showResolveIncidentDialog(IncidentNotification incident) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_resolve_incident, null);
        builder.setView(dialogView);
        builder.setTitle("Resolve Incident");

        TextInputEditText inputResolution = dialogView.findViewById(R.id.input_resolution);

        builder.setPositiveButton("Resolve & Sign", (dialog, which) -> {
            String resolution = inputResolution.getText() != null ? inputResolution.getText().toString().trim() : "";

            if (TextUtils.isEmpty(resolution)) {
                Toast.makeText(this, "Please provide resolution details", Toast.LENGTH_SHORT).show();
                return;
            }

            if (adminManager.resolveIncident(incident.getIncidentId(), resolution, currentAdminUsername)) {
                Toast.makeText(this, "Incident resolved and signed by " + currentAdminUsername, Toast.LENGTH_SHORT).show();
                loadIncidents();
            } else {
                Toast.makeText(this, "Failed to resolve incident", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void updateTabCount() {
        tabLayout.removeAllTabs();
        tabLayout.addTab(tabLayout.newTab().setText("Users (" + adminManager.getAllUsers().size() + ")"));
        tabLayout.addTab(tabLayout.newTab().setText("Incidents (" + adminManager.getAllIncidents().size() + ")"));
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_admin_user_mgmt, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_admin_logout) {
            Toast.makeText(this, "Logging out admin session", Toast.LENGTH_SHORT).show();
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
