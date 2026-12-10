package com.pms.model;

import java.time.LocalDate;

/** A property in the office portfolio. */
public class Property {

    public static final String STATUS_AVAILABLE = "Available";
    public static final String STATUS_RENTED = "Rented";
    public static final String STATUS_SOLD = "Sold";
    public static final String STATUS_UNDER_REPAIR = "Under Repair";
    public static final String STATUS_RESERVED = "Reserved";

    private int id;
    private String propertyCode;
    private String propertyName;
    private String propertyType;
    private int ownerId;
    private String ownerName;
    private String address;
    private String city;
    private String state;
    private String pinCode;
    private double area;
    private int bedrooms;
    private int bathrooms;
    private String floor;
    private String furnishedStatus;
    private double propertyValue;
    private double monthlyRent;
    private double securityDeposit;
    private String status;
    private String description;
    private LocalDate createdDate;
    private LocalDate updatedDate;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getPropertyCode() { return propertyCode; }
    public void setPropertyCode(String propertyCode) { this.propertyCode = propertyCode; }

    public String getPropertyName() { return propertyName; }
    public void setPropertyName(String propertyName) { this.propertyName = propertyName; }

    public String getPropertyType() { return propertyType; }
    public void setPropertyType(String propertyType) { this.propertyType = propertyType; }

    public int getOwnerId() { return ownerId; }
    public void setOwnerId(int ownerId) { this.ownerId = ownerId; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getPinCode() { return pinCode; }
    public void setPinCode(String pinCode) { this.pinCode = pinCode; }

    public double getArea() { return area; }
    public void setArea(double area) { this.area = area; }

    public int getBedrooms() { return bedrooms; }
    public void setBedrooms(int bedrooms) { this.bedrooms = bedrooms; }

    public int getBathrooms() { return bathrooms; }
    public void setBathrooms(int bathrooms) { this.bathrooms = bathrooms; }

    public String getFloor() { return floor; }
    public void setFloor(String floor) { this.floor = floor; }

    public String getFurnishedStatus() { return furnishedStatus; }
    public void setFurnishedStatus(String furnishedStatus) { this.furnishedStatus = furnishedStatus; }

    public double getPropertyValue() { return propertyValue; }
    public void setPropertyValue(double propertyValue) { this.propertyValue = propertyValue; }

    public double getMonthlyRent() { return monthlyRent; }
    public void setMonthlyRent(double monthlyRent) { this.monthlyRent = monthlyRent; }

    public double getSecurityDeposit() { return securityDeposit; }
    public void setSecurityDeposit(double securityDeposit) { this.securityDeposit = securityDeposit; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDate getCreatedDate() { return createdDate; }
    public void setCreatedDate(LocalDate createdDate) { this.createdDate = createdDate; }

    public LocalDate getUpdatedDate() { return updatedDate; }
    public void setUpdatedDate(LocalDate updatedDate) { this.updatedDate = updatedDate; }

    /** Human readable location used in search and dropdowns. */
    public String getDisplayLabel() {
        StringBuilder sb = new StringBuilder(propertyCode);
        sb.append(" - ").append(propertyName);
        if (city != null && !city.isBlank()) {
            sb.append(" (").append(city).append(")");
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        return getDisplayLabel();
    }
}
