package com.example.revolut;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Manager for incident notifications - handles creation, tracking, and resolution of incidents
 */
public class IncidentNotificationManager {
    private static final String TAG = "IncidentNotificationManager";
    private static final String PREFS_NAME = "incident_notifications";
    private static IncidentNotificationManager instance;
    
    private Context context;
    private List<IncidentNotification> incidents;
    private SharedPreferences prefs;

    private IncidentNotificationManager(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.incidents = new ArrayList<>();
        loadIncidentsFromStorage();
    }

    public static synchronized IncidentNotificationManager getInstance(Context context) {
        if (instance == null) {
            instance = new IncidentNotificationManager(context);
        }
        return instance;
    }

    /**
     * Report a new incident
     */
    public String reportIncident(String title, String description, String severity, String type, 
                                  String reportedBy, String userId, double amount) {
        IncidentNotification incident = new IncidentNotification(title, description, severity, type);
        incident.setReportedBy(reportedBy);
        incident.setUserId(userId);
        incident.setAmount(amount);
        incident.setStatus("OPEN");
        
        incidents.add(0, incident); // Add to top of list
        saveIncidentsToStorage();
        
        Log.d(TAG, "Incident reported: " + incident.getIncidentId());
        return incident.getIncidentId();
    }

    /**
     * Get all open incidents
     */
    public List<IncidentNotification> getOpenIncidents() {
        List<IncidentNotification> openIncidents = new ArrayList<>();
        for (IncidentNotification incident : incidents) {
            if (incident.getStatus().equals("OPEN")) {
                openIncidents.add(incident);
            }
        }
        return openIncidents;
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
     * Get critical incidents that need immediate attention
     */
    public List<IncidentNotification> getCriticalIncidents() {
        List<IncidentNotification> critical = new ArrayList<>();
        for (IncidentNotification incident : incidents) {
            if ((incident.getSeverity().equals("CRITICAL") || incident.getSeverity().equals("HIGH")) 
                    && !incident.getStatus().equals("CLOSED")) {
                critical.add(incident);
            }
        }
        return critical;
    }

    /**
     * Assign incident to admin
     */
    public boolean assignIncidentToAdmin(String incidentId, String adminUsername) {
        for (IncidentNotification incident : incidents) {
            if (incident.getIncidentId().equals(incidentId)) {
                incident.setAssignedTo(adminUsername);
                incident.setStatus("IN_PROGRESS");
                saveIncidentsToStorage();
                Log.d(TAG, "Incident " + incidentId + " assigned to " + adminUsername);
                return true;
            }
        }
        return false;
    }

    /**
     * Resolve incident with admin signature
     */
    public boolean resolveIncident(String incidentId, String resolution, String adminSignature) {
        for (IncidentNotification incident : incidents) {
            if (incident.getIncidentId().equals(incidentId)) {
                incident.setStatus("RESOLVED");
                incident.setResolution(resolution);
                incident.setResolvedDate(new Date());
                incident.setAdminSignature(adminSignature);
                incident.setReadByUser(false); // Reset read status for new resolution
                saveIncidentsToStorage();
                Log.d(TAG, "Incident " + incidentId + " resolved by " + adminSignature);
                return true;
            }
        }
        return false;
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
     * Get all incidents for a user (where they are the recipient/target)
     */
    public List<IncidentNotification> getUserIncidents(String userId) {
        List<IncidentNotification> userIncidents = new ArrayList<>();
        for (IncidentNotification incident : incidents) {
            if (userId.equals(incident.getUserId())) {
                userIncidents.add(incident);
            }
        }
        return userIncidents;
    }

    /**
     * Get all incidents reported by a user (where they are the sender)
     */
    public List<IncidentNotification> getReportedIncidents(String userId) {
        List<IncidentNotification> reportedIncidents = new ArrayList<>();
        for (IncidentNotification incident : incidents) {
            if (userId.equals(incident.getReportedBy())) {
                reportedIncidents.add(incident);
            }
        }
        return reportedIncidents;
    }

    /**
     * Get unread notifications for a user (includes new incoming and replies)
     */
    public List<IncidentNotification> getUnreadUserNotifications(String userId) {
        List<IncidentNotification> unread = new ArrayList<>();
        for (IncidentNotification incident : incidents) {
            if (incident.isReadByUser()) continue;

            // 1. New incoming items (where user is target but didn't report it)
            if (userId.equals(incident.getUserId()) && "OPEN".equals(incident.getStatus()) && !userId.equals(incident.getReportedBy())) {
                unread.add(incident);
            }
            // 2. Replies/Resolutions to things user reported
            else if (userId.equals(incident.getReportedBy()) && "RESOLVED".equals(incident.getStatus())) {
                unread.add(incident);
            }
        }
        return unread;
    }

    /**
     * Mark all relevant notifications as read for the user
     */
    public void markAllAsRead(String userId) {
        boolean changed = false;
        for (IncidentNotification incident : incidents) {
            if (incident.isReadByUser()) continue;

            // Mark as read if user is the current "viewer" based on status
            if (userId.equals(incident.getUserId()) && "OPEN".equals(incident.getStatus())) {
                incident.setReadByUser(true);
                changed = true;
            } else if (userId.equals(incident.getReportedBy()) && "RESOLVED".equals(incident.getStatus())) {
                incident.setReadByUser(true);
                changed = true;
            }
        }
        if (changed) {
            saveIncidentsToStorage();
        }
    }

    /**
     * Mark specific incident as read
     */
    public void markAsRead(String incidentId) {
        for (IncidentNotification incident : incidents) {
            if (incident.getIncidentId().equals(incidentId)) {
                incident.setReadByUser(true);
                saveIncidentsToStorage();
                break;
            }
        }
    }

    /**
     * Get total open incident count
     */
    public int getOpenIncidentCount() {
        int count = 0;
        for (IncidentNotification incident : incidents) {
            if (incident.getStatus().equals("OPEN")) {
                count++;
            }
        }
        return count;
    }

    /**
     * Get total critical incident count
     */
    public int getCriticalIncidentCount() {
        int count = 0;
        for (IncidentNotification incident : incidents) {
            if ((incident.getSeverity().equals("CRITICAL") || incident.getSeverity().equals("HIGH")) 
                    && !incident.getStatus().equals("CLOSED")) {
                count++;
            }
        }
        return count;
    }

    /**
     * Save incidents to SharedPreferences (demo storage)
     */
    private void saveIncidentsToStorage() {
        try {
            SharedPreferences.Editor editor = prefs.edit();
            Gson gson = new Gson();
            String json = gson.toJson(incidents);
            editor.putString("incidents_json", json);
            editor.apply();
            Log.d(TAG, "Saved " + incidents.size() + " incidents to storage");
        } catch (Exception e) {
            Log.e(TAG, "Error saving incidents", e);
        }
    }

    /**
     * Load incidents from SharedPreferences (demo)
     */
    private void loadIncidentsFromStorage() {
        try {
            String json = prefs.getString("incidents_json", null);
            if (json != null) {
                Gson gson = new Gson();
                Type type = new TypeToken<ArrayList<IncidentNotification>>() {}.getType();
                incidents = gson.fromJson(json, type);
                Log.d(TAG, "Loaded " + (incidents != null ? incidents.size() : 0) + " incidents from storage");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error loading incidents", e);
        }

        if (incidents == null) {
            incidents = new ArrayList<>();
        }

        if (incidents.isEmpty()) {
            addDemoIncidents();
        }
    }

    /**
     * Add demo incidents for testing
     */
    private void addDemoIncidents() {
        IncidentNotification incident1 = new IncidentNotification(
            "Suspicious Login Attempt",
            "Multiple failed login attempts detected from IP 192.168.1.100",
            "HIGH",
            "UNAUTHORIZED_ACCESS"
        );
        incident1.setReportedBy("SYSTEM");
        incident1.setUserId("user_001");
        incident1.setLocation("Dar es Salaam");
        incidents.add(incident1);

        IncidentNotification incident2 = new IncidentNotification(
            "Fraud Alert",
            "Unusual transaction amount detected: TSh 5,000,000 to foreign account",
            "CRITICAL",
            "FRAUD"
        );
        incident2.setReportedBy("SYSTEM");
        incident2.setUserId("user_002");
        incident2.setAmount(5000000);
        incidents.add(incident2);

        IncidentNotification incident3 = new IncidentNotification(
            "Account Verification Failed",
            "User registration with duplicate email address",
            "MEDIUM",
            "SYSTEM_ERROR"
        );
        incident3.setReportedBy("ADMIN");
        incident3.setUserId("user_003");
        incidents.add(incident3);
    }

    /**
     * Get all incidents
     */
    public List<IncidentNotification> getAllIncidents() {
        return new ArrayList<>(incidents);
    }

    /**
     * Clear demo incidents
     */
    public void clearAll() {
        incidents.clear();
        saveIncidentsToStorage();
    }
}
