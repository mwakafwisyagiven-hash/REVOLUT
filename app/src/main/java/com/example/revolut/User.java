package com.example.revolut;

import java.io.Serializable;
import java.util.Date;

/**
 * User model class for admin panel user management
 */
public class User implements Serializable {
    private String userId;
    private String username;
    private String email;
    private String phone;
    private String password;
    private String role; // USER, ADMIN, SUPPORT
    private String status; // ACTIVE, INACTIVE, SUSPENDED
    private boolean isVerified;
    private Date createdDate;
    private Date lastLoginDate;
    private String createdByAdmin;
    private long totalTransactions;
    private double totalTransactionAmount;
    private boolean transactionAllowed = true;
    private boolean systemAlertActive = false;
    private String adminNotes;

    public User() {
    }

    public User(String username, String email, String phone, String password, String role) {
        this.userId = "USER_" + System.currentTimeMillis();
        this.username = username;
        this.email = email;
        this.phone = phone;
        this.password = password;
        this.role = role;
        this.status = "ACTIVE";
        this.isVerified = false;
        this.createdDate = new Date();
        this.totalTransactions = 0;
        this.totalTransactionAmount = 0.0;
    }

    // Getters and Setters
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isVerified() {
        return isVerified;
    }

    public void setVerified(boolean verified) {
        isVerified = verified;
    }

    public Date getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(Date createdDate) {
        this.createdDate = createdDate;
    }

    public Date getLastLoginDate() {
        return lastLoginDate;
    }

    public void setLastLoginDate(Date lastLoginDate) {
        this.lastLoginDate = lastLoginDate;
    }

    public String getCreatedByAdmin() {
        return createdByAdmin;
    }

    public void setCreatedByAdmin(String createdByAdmin) {
        this.createdByAdmin = createdByAdmin;
    }

    public long getTotalTransactions() {
        return totalTransactions;
    }

    public void setTotalTransactions(long totalTransactions) {
        this.totalTransactions = totalTransactions;
    }

    public double getTotalTransactionAmount() {
        return totalTransactionAmount;
    }

    public void setTotalTransactionAmount(double totalTransactionAmount) {
        this.totalTransactionAmount = totalTransactionAmount;
    }

    public boolean isTransactionAllowed() { return transactionAllowed; }
    public void setTransactionAllowed(boolean transactionAllowed) { this.transactionAllowed = transactionAllowed; }
    public boolean isSystemAlertActive() { return systemAlertActive; }
    public void setSystemAlertActive(boolean systemAlertActive) { this.systemAlertActive = systemAlertActive; }

    public String getAdminNotes() {
        return adminNotes;
    }

    public void setAdminNotes(String adminNotes) {
        this.adminNotes = adminNotes;
    }

    @Override
    public String toString() {
        return "User{" +
                "userId='" + userId + '\'' +
                ", username='" + username + '\'' +
                ", email='" + email + '\'' +
                ", role='" + role + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}
