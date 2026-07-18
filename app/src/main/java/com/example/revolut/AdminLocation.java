package com.example.revolut;

import android.location.Location;

/**
 * Admin Location class for tracking admin activities and user locations
 */
public class AdminLocation {
    private double latitude;
    private double longitude;
    private String address;
    private String city;
    private String country;
    private long timestamp;
    private String activityType;
    private String adminUsername;

    // Default constructor
    public AdminLocation() {
        this.timestamp = System.currentTimeMillis();
    }

    // Constructor with coordinates
    public AdminLocation(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.timestamp = System.currentTimeMillis();
    }

    // Constructor with full details
    public AdminLocation(double latitude, double longitude, String address,
                        String city, String country, String activityType, String adminUsername) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.address = address;
        this.city = city;
        this.country = country;
        this.activityType = activityType;
        this.adminUsername = adminUsername;
        this.timestamp = System.currentTimeMillis();
    }

    // Constructor from Android Location object
    public AdminLocation(Location location) {
        if (location != null) {
            this.latitude = location.getLatitude();
            this.longitude = location.getLongitude();
            this.timestamp = location.getTime();
        }
    }

    // Getters and Setters
    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getActivityType() {
        return activityType;
    }

    public void setActivityType(String activityType) {
        this.activityType = activityType;
    }

    public String getAdminUsername() {
        return adminUsername;
    }

    public void setAdminUsername(String adminUsername) {
        this.adminUsername = adminUsername;
    }

    // Utility methods
    public String getCoordinatesString() {
        return latitude + ", " + longitude;
    }

    public String getLocationString() {
        StringBuilder sb = new StringBuilder();
        if (address != null && !address.isEmpty()) {
            sb.append(address);
        }
        if (city != null && !city.isEmpty()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(city);
        }
        if (country != null && !country.isEmpty()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(country);
        }
        return sb.toString();
    }

    public boolean isValid() {
        return latitude != 0.0 && longitude != 0.0;
    }

    public double distanceTo(AdminLocation other) {
        if (other == null || !other.isValid() || !this.isValid()) {
            return Double.MAX_VALUE;
        }

        final int R = 6371; // Radius of the earth in km

        double latDistance = Math.toRadians(other.latitude - this.latitude);
        double lonDistance = Math.toRadians(other.longitude - this.longitude);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(this.latitude)) * Math.cos(Math.toRadians(other.latitude))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double distance = R * c * 1000; // convert to meters

        return distance;
    }

    @Override
    public String toString() {
        return "AdminLocation{" +
                "latitude=" + latitude +
                ", longitude=" + longitude +
                ", address='" + address + '\'' +
                ", city='" + city + '\'' +
                ", country='" + country + '\'' +
                ", timestamp=" + timestamp +
                ", activityType='" + activityType + '\'' +
                ", adminUsername='" + adminUsername + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        AdminLocation that = (AdminLocation) o;

        if (Double.compare(that.latitude, latitude) != 0) return false;
        if (Double.compare(that.longitude, longitude) != 0) return false;
        if (timestamp != that.timestamp) return false;
        if (address != null ? !address.equals(that.address) : that.address != null) return false;
        if (city != null ? !city.equals(that.city) : that.city != null) return false;
        if (country != null ? !country.equals(that.country) : that.country != null) return false;
        if (activityType != null ? !activityType.equals(that.activityType) : that.activityType != null)
            return false;
        return adminUsername != null ? adminUsername.equals(that.adminUsername) : that.adminUsername == null;
    }

    @Override
    public int hashCode() {
        int result;
        long temp;
        temp = Double.doubleToLongBits(latitude);
        result = (int) (temp ^ (temp >>> 32));
        temp = Double.doubleToLongBits(longitude);
        result = 31 * result + (int) (temp ^ (temp >>> 32));
        result = 31 * result + (address != null ? address.hashCode() : 0);
        result = 31 * result + (city != null ? city.hashCode() : 0);
        result = 31 * result + (country != null ? country.hashCode() : 0);
        result = 31 * result + (int) (timestamp ^ (timestamp >>> 32));
        result = 31 * result + (activityType != null ? activityType.hashCode() : 0);
        result = 31 * result + (adminUsername != null ? adminUsername.hashCode() : 0);
        return result;
    }
}