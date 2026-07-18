package com.example.revolut;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin Location Manager for handling admin location data and operations
 */
public class AdminLocationManager {
    private static AdminLocationManager instance;
    private List<AdminLocation> adminLocations;
    private AdminLocation currentAdminLocation;

    private AdminLocationManager() {
        adminLocations = new ArrayList<>();
    }

    public static synchronized AdminLocationManager getInstance() {
        if (instance == null) {
            instance = new AdminLocationManager();
        }
        return instance;
    }

    public void addAdminLocation(AdminLocation location) {
        if (location != null) {
            adminLocations.add(location);
            if (currentAdminLocation == null) {
                currentAdminLocation = location;
            }
        }
    }

    public void setCurrentAdminLocation(AdminLocation location) {
        this.currentAdminLocation = location;
        if (location != null && !adminLocations.contains(location)) {
            adminLocations.add(location);
        }
    }

    public AdminLocation getCurrentAdminLocation() {
        return currentAdminLocation;
    }

    public List<AdminLocation> getAllAdminLocations() {
        return new ArrayList<>(adminLocations);
    }

    public List<AdminLocation> getLocationsByActivityType(String activityType) {
        List<AdminLocation> filtered = new ArrayList<>();
        for (AdminLocation location : adminLocations) {
            if (activityType.equals(location.getActivityType())) {
                filtered.add(location);
            }
        }
        return filtered;
    }

    public AdminLocation findNearestLocation(double latitude, double longitude) {
        AdminLocation nearest = null;
        double minDistance = Double.MAX_VALUE;

        AdminLocation target = new AdminLocation(latitude, longitude);

        for (AdminLocation location : adminLocations) {
            double distance = location.distanceTo(target);
            if (distance < minDistance) {
                minDistance = distance;
                nearest = location;
            }
        }

        return nearest;
    }

    public void clearLocations() {
        adminLocations.clear();
        currentAdminLocation = null;
    }

    public int getLocationCount() {
        return adminLocations.size();
    }

    public boolean hasLocations() {
        return !adminLocations.isEmpty();
    }

    // Utility method to create Tanzanian locations
    public static AdminLocation createTanzaniaLocation(String city, double lat, double lng) {
        AdminLocation location = new AdminLocation(lat, lng);
        location.setCity(city);
        location.setCountry("Tanzania");
        return location;
    }

    // Predefined Tanzanian cities
    public static AdminLocation DAR_ES_SALAAM = createTanzaniaLocation("Dar es Salaam", -6.7924, 39.2083);
    public static AdminLocation DODOMA = createTanzaniaLocation("Dodoma", -6.1630, 35.7516);
    public static AdminLocation ARUSHA = createTanzaniaLocation("Arusha", -3.3869, 36.6829);
    public static AdminLocation MWANZA = createTanzaniaLocation("Mwanza", -2.5167, 32.9000);
    public static AdminLocation ZANZIBAR = createTanzaniaLocation("Zanzibar", -6.1659, 39.2026);
}