package com.example.revolut;

import java.io.Serializable;
import java.util.Date;

/**
 * Incident Notification model for reporting and tracking incidents
 */
public class IncidentNotification implements Serializable {
    private String incidentId;
    private String title;
    private String description;
    private String severity; // LOW, MEDIUM, HIGH, CRITICAL
    private String type; // FRAUD, UNAUTHORIZED_ACCESS, SYSTEM_ERROR, SUSPICIOUS_ACTIVITY, etc.
    private String status; // OPEN, IN_PROGRESS, RESOLVED, CLOSED
    private String reportedBy; // User or Admin who reported
    private String assignedTo; // Admin assigned to handle
    private Date createdDate;
    private Date resolvedDate;
    private String resolution;
    private String location;
    private double amount; // If transaction-related
    private String userId; // Affected user
    private String adminSignature; // Admin who signed/confirmed
    private boolean isReadByUser; // Whether the user has seen the reply/resolution

    public IncidentNotification() {
        this.incidentId = "INC_" + System.currentTimeMillis();
        this.createdDate = new Date();
        this.status = "OPEN";
        this.isReadByUser = false;
    }

    public IncidentNotification(String title, String description, String severity, String type) {
        this();
        this.title = title;
        this.description = description;
        this.severity = severity;
        this.type = type;
    }

    // Getters and Setters
    public String getIncidentId() {
        return incidentId;
    }

    public void setIncidentId(String incidentId) {
        this.incidentId = incidentId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getReportedBy() {
        return reportedBy;
    }

    public void setReportedBy(String reportedBy) {
        this.reportedBy = reportedBy;
    }

    public String getAssignedTo() {
        return assignedTo;
    }

    public void setAssignedTo(String assignedTo) {
        this.assignedTo = assignedTo;
    }

    public Date getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(Date createdDate) {
        this.createdDate = createdDate;
    }

    public Date getResolvedDate() {
        return resolvedDate;
    }

    public void setResolvedDate(Date resolvedDate) {
        this.resolvedDate = resolvedDate;
    }

    public String getResolution() {
        return resolution;
    }

    public void setResolution(String resolution) {
        this.resolution = resolution;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getAdminSignature() {
        return adminSignature;
    }

    public void setAdminSignature(String adminSignature) {
        this.adminSignature = adminSignature;
    }

    public boolean isReadByUser() {
        return isReadByUser;
    }

    public void setReadByUser(boolean readByUser) {
        isReadByUser = readByUser;
    }

    @Override
    public String toString() {
        return "IncidentNotification{" +
                "incidentId='" + incidentId + '\'' +
                ", title='" + title + '\'' +
                ", severity='" + severity + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}
