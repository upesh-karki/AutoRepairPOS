package com.autorepair.model;

import java.util.ArrayList;
import java.util.List;

public class Vehicle {

    private String vehicleNumber = "";
    private String customerName = "";
    private String phone = "";
    private String permanentNotes = "";
    private List<Repair> repairs = new ArrayList<>();

    public String getVehicleNumber() { return vehicleNumber; }
    public void setVehicleNumber(String vehicleNumber) { this.vehicleNumber = vehicleNumber != null ? vehicleNumber : ""; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName != null ? customerName : ""; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone != null ? phone : ""; }

    public String getPermanentNotes() { return permanentNotes; }
    public void setPermanentNotes(String permanentNotes) { this.permanentNotes = permanentNotes != null ? permanentNotes : ""; }

    public List<Repair> getRepairs() { return repairs; }
    public void setRepairs(List<Repair> repairs) { this.repairs = repairs != null ? repairs : new ArrayList<>(); }
}
