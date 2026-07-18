package com.example.revolut;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;
import java.util.Date;

/**
 * Manager class for handling user administration and incident notifications
 */
public class AdminManagementManager {
    private static AdminManagementManager instance;
    private Context context;
    private List<User> users;
    private List<IncidentNotification> incidents;
    private SharedPreferences sharedPreferences;
    private static final String PREF_NAME = "AdminManagementPrefs";
    private static final String KEY_USERS = "saved_users";

    private AdminManagementManager(Context context) {
        this.context = context.getApplicationContext();
        this.sharedPreferences = this.context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.users = new ArrayList<>();
        this.incidents = new ArrayList<>();
        loadUsersFromPrefs();
        if (users.isEmpty()) {
            loadSampleData();
            saveUsersToPrefs();
        }
    }

    private void saveUsersToPrefs() {
        StringBuilder sb = new StringBuilder();
        for (User u : users) {
            sb.append(u.getUserId()).append("|")
              .append(u.getUsername()).append("|")
              .append(u.getEmail()).append("|")
              .append(u.getPhone()).append("|")
              .append(u.getPassword()).append("|")
              .append(u.getRole()).append("|")
              .append(u.getStatus()).append("|")
              .append(u.isVerified()).append("|")
              .append(u.getTotalTransactions()).append("|")
              .append(u.getTotalTransactionAmount()).append("|")
              .append(u.isTransactionAllowed()).append("|")
              .append(u.getAdminNotes() != null ? u.getAdminNotes() : "").append(";");
        }
        sharedPreferences.edit().putString(KEY_USERS, sb.toString()).apply();
    }

    private void loadUsersFromPrefs() {
        String data = sharedPreferences.getString(KEY_USERS, "");
        if (!data.isEmpty()) {
            users.clear();
            String[] userStrings = data.split(";");
            for (String s : userStrings) {
                String[] parts = s.split("\\|");
                if (parts.length >= 5) {
                    if (parts.length >= 10) {
                        User u = new User(parts[1], parts[2], parts[3], parts[4], parts[5]);
                        u.setUserId(parts[0]);
                        u.setStatus(parts[6]);
                        u.setVerified(Boolean.parseBoolean(parts[7]));
                        u.setTotalTransactions(Long.parseLong(parts[8]));
                        u.setTotalTransactionAmount(Double.parseDouble(parts[9]));
                        if (parts.length >= 12) {
                            u.setTransactionAllowed(Boolean.parseBoolean(parts[10]));
                            u.setAdminNotes(parts[11]);
                        } else if (parts.length >= 11) {
                            u.setAdminNotes(parts[10]);
                        }
                        users.add(u);
                    } else {
                        // Migration for old format
                        users.add(new User(parts[0], parts[1], parts[2], parts[3], parts[4]));
                    }
                }
            }
        }
    }

    public static synchronized AdminManagementManager getInstance(Context context) {
        if (instance == null) {
            instance = new AdminManagementManager(context);
        }
        return instance;
    }

    // ==================== USER MANAGEMENT ====================

    /**
     * Add new user to the system (signed by admin)
     */
    public boolean addUser(User user, String adminUsername) {
        if (user == null || user.getUsername() == null || user.getUsername().isEmpty()) {
            return false;
        }
        user.setCreatedByAdmin(adminUsername);
        user.setCreatedDate(new Date());
        users.add(user);
        saveUsersToPrefs();
        return true;
    }

    /**
     * Get all users
     */
    public List<User> getAllUsers() {
        return new ArrayList<>(users);
    }

    /**
     * Get user by ID
     */
    public User getUserById(String userId) {
        for (User user : users) {
            if (user.getUserId().equals(userId)) {
                return user;
            }
        }
        return null;
    }

    /**
     * Get user by username
     */
    public User getUserByUsername(String username) {
        for (User user : users) {
            if (user.getUsername().equalsIgnoreCase(username)) {
                return user;
            }
        }
        return null;
    }

    /**
     * Update user details
     */
    public boolean updateUser(User user) {
        for (int i = 0; i < users.size(); i++) {
            if (users.get(i).getUserId().equals(user.getUserId())) {
                users.set(i, user);
                saveUsersToPrefs();
                return true;
            }
        }
        return false;
    }

    /**
     * Delete user (set status to SUSPENDED)
     */
    public boolean deleteUser(String userId) {
        User user = getUserById(userId);
        if (user != null) {
            user.setStatus("SUSPENDED");
            return updateUser(user);
        }
        return false;
    }

    /**
     * Reactive user (set status to ACTIVE)
     */
    public boolean activateUser(String userId) {
        User user = getUserById(userId);
        if (user != null) {
            user.setStatus("ACTIVE");
            return updateUser(user);
        }
        return false;
    }

    /**
     * Block/Unblock miamala for user
     */
    public boolean setUserTransactionPermission(String userId, boolean allowed) {
        User user = getUserById(userId);
        if (user != null) {
            user.setTransactionAllowed(allowed);
            return updateUser(user);
        }
        return false;
    }

    /**
     * Verify user account
     */
    public boolean verifyUser(String userId, String adminUsername) {
        User user = getUserById(userId);
        if (user != null) {
            user.setVerified(true);
            user.setCreatedByAdmin(adminUsername);
            return updateUser(user);
        }
        return false;
    }

    /**
     * Get count of users by status
     */
    public int getUserCountByStatus(String status) {
        int count = 0;
        for (User user : users) {
            if (user.getStatus().equals(status)) {
                count++;
            }
        }
        return count;
    }

    // ==================== INCIDENT MANAGEMENT ====================

    /**
     * Report new incident
     */
    public boolean reportIncident(IncidentNotification incident, String adminUsername) {
        if (incident == null) {
            return false;
        }
        incident.setReportedBy(adminUsername);
        incident.setCreatedDate(new Date());
        incidents.add(incident);
        return true;
    }

    /**
     * Get all incidents
     */
    public List<IncidentNotification> getAllIncidents() {
        return new ArrayList<>(incidents);
    }

    /**
     * Get incidents by severity
     */
    public List<IncidentNotification> getIncidentsBySeverity(String severity) {
        List<IncidentNotification> result = new ArrayList<>();
        for (IncidentNotification incident : incidents) {
            if (incident.getSeverity().equals(severity)) {
                result.add(incident);
            }
        }
        return result;
    }

    /**
     * Get incidents by status
     */
    public List<IncidentNotification> getIncidentsByStatus(String status) {
        List<IncidentNotification> result = new ArrayList<>();
        for (IncidentNotification incident : incidents) {
            if (incident.getStatus().equals(status)) {
                result.add(incident);
            }
        }
        return result;
    }

    /**
     * Get incident by ID
     */
    public IncidentNotification getIncidentById(String incidentId) {
        for (IncidentNotification incident : incidents) {
            if (incident.getIncidentId().equals(incidentId)) {
                return incident;
            }
        }
        return null;
    }

    /**
     * Update incident (sign/resolve by admin)
     */
    public boolean updateIncident(IncidentNotification incident, String adminSignature) {
        for (int i = 0; i < incidents.size(); i++) {
            if (incidents.get(i).getIncidentId().equals(incident.getIncidentId())) {
                incident.setAdminSignature(adminSignature);
                incidents.set(i, incident);
                return true;
            }
        }
        return false;
    }

    /**
     * Resolve incident
     */
    public boolean resolveIncident(String incidentId, String resolution, String adminUsername) {
        IncidentNotification incident = getIncidentById(incidentId);
        if (incident != null) {
            incident.setStatus("RESOLVED");
            incident.setResolution(resolution);
            incident.setResolvedDate(new Date());
            incident.setAdminSignature(adminUsername);
            return updateIncident(incident, adminUsername);
        }
        return false;
    }

    /**
     * Get critical and high severity incidents
     */
    public List<IncidentNotification> getCriticalIncidents() {
        List<IncidentNotification> result = new ArrayList<>();
        for (IncidentNotification incident : incidents) {
            if (incident.getSeverity().equals("CRITICAL") || incident.getSeverity().equals("HIGH")) {
                if (!incident.getStatus().equals("RESOLVED")) {
                    result.add(incident);
                }
            }
        }
        return result;
    }

    /**
     * Get incident count by status
     */
    public int getIncidentCountByStatus(String status) {
        int count = 0;
        for (IncidentNotification incident : incidents) {
            if (incident.getStatus().equals(status)) {
                count++;
            }
        }
        return count;
    }

    // ==================== UTILITY METHODS ====================

    /**
     * Load sample data for demo
     */
    private void loadSampleData() {
        // Add sample users
        users.add(new User("john_doe", "john@example.com", "+255712345678", "1234", "USER"));
        users.add(new User("jane_smith", "jane@example.com", "+255712345679", "1234", "USER"));
        users.add(new User("mike_johnson", "mike@example.com", "+255712345680", "1234", "USER"));
        users.add(new User("sarah_wilson", "sarah@example.com", "+255712345681", "1234", "USER"));

        // Mark some as verified
        if (users.size() > 0) users.get(0).setVerified(true);
        if (users.size() > 1) users.get(1).setVerified(true);

        // Add sample incidents
        IncidentNotification incident1 = new IncidentNotification(
            "Unauthorized Access Attempt",
            "Multiple login attempts detected from unknown IP address",
            "HIGH",
            "UNAUTHORIZED_ACCESS"
        );
        incident1.setReportedBy("System");
        incident1.setStatus("IN_PROGRESS");
        incidents.add(incident1);

        IncidentNotification incident2 = new IncidentNotification(
            "Suspicious Transaction Pattern",
            "User attempted multiple large transactions within short time",
            "MEDIUM",
            "SUSPICIOUS_ACTIVITY"
        );
        incident2.setReportedBy("System");
        incidents.add(incident2);

        IncidentNotification incident3 = new IncidentNotification(
            "Fraud Detection Alert",
            "Transaction blocked due to fraud risk assessment",
            "CRITICAL",
            "FRAUD"
        );
        incident3.setReportedBy("System");
        incident3.setStatus("IN_PROGRESS");
        incidents.add(incident3);
    }

    /**
     * Clear all data (use with caution)
     */
    public void clearAllData() {
        users.clear();
        incidents.clear();
    }
}
