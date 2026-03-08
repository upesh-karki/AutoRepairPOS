package com.autorepair.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class Repair {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter DATETIME_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private String sheetName;           // e.g. "2025-02-08" or "2025-02-08 (2)"
    private LocalDateTime repairDateTime;
    private String vehicleNumber = "";
    private String customerName = "";
    private String referredMechanicName = "";
    private String discountType = "flat";  // "flat" or "percent"
    private BigDecimal discountValue = BigDecimal.ZERO;
    private BigDecimal amountPaid = BigDecimal.ZERO;
    private BigDecimal amountOwed = BigDecimal.ZERO;
    private boolean jobLocked = false;
    private List<Part> parts = new ArrayList<>();
    private String repairNotes = "";

    public String getSheetName() { return sheetName; }
    public void setSheetName(String sheetName) { this.sheetName = sheetName; }

    public LocalDateTime getRepairDateTime() { return repairDateTime; }
    public void setRepairDateTime(LocalDateTime repairDateTime) { this.repairDateTime = repairDateTime; }

    public String getRepairDateFormatted() {
        return repairDateTime != null ? repairDateTime.format(DATE_FORMAT) : "";
    }

    public String getRepairDateTimeFormatted() {
        return repairDateTime != null ? repairDateTime.format(DATETIME_FORMAT) : "";
    }

    public String getRepairTimeFormatted() {
        return repairDateTime != null ? repairDateTime.format(DateTimeFormatter.ofPattern("HH:mm")) : "09:00";
    }

    public String getVehicleNumber() { return vehicleNumber; }
    public void setVehicleNumber(String vehicleNumber) { this.vehicleNumber = vehicleNumber != null ? vehicleNumber : ""; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName != null ? customerName : ""; }

    public String getReferredMechanicName() { return referredMechanicName; }
    public void setReferredMechanicName(String referredMechanicName) { this.referredMechanicName = referredMechanicName != null ? referredMechanicName : ""; }

    public String getDiscountType() { return discountType; }
    public void setDiscountType(String discountType) { this.discountType = "percent".equalsIgnoreCase(discountType) ? "percent" : "flat"; }

    public BigDecimal getDiscountValue() { return discountValue; }
    public void setDiscountValue(BigDecimal discountValue) { this.discountValue = discountValue != null ? discountValue : BigDecimal.ZERO; }

    public BigDecimal getAmountPaid() { return amountPaid; }
    public void setAmountPaid(BigDecimal amountPaid) { this.amountPaid = amountPaid != null ? amountPaid : BigDecimal.ZERO; }

    public BigDecimal getAmountOwed() { return amountOwed; }
    public void setAmountOwed(BigDecimal amountOwed) { this.amountOwed = amountOwed != null ? amountOwed : BigDecimal.ZERO; }

    public boolean isJobLocked() { return jobLocked; }
    public void setJobLocked(boolean jobLocked) { this.jobLocked = jobLocked; }

    public List<Part> getParts() { return parts; }
    public void setParts(List<Part> parts) { this.parts = parts != null ? parts : new ArrayList<>(); }

    public String getRepairNotes() { return repairNotes; }
    public void setRepairNotes(String repairNotes) { this.repairNotes = repairNotes != null ? repairNotes : ""; }

    public BigDecimal getPartsSubtotal() {
        return parts.stream()
                .map(Part::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getGrandTotal() {
        BigDecimal sub = getPartsSubtotal();
        if (discountType.equalsIgnoreCase("percent") && discountValue.compareTo(BigDecimal.ZERO) > 0) {
            sub = sub.multiply(BigDecimal.ONE.subtract(discountValue.movePointLeft(2)));
        } else {
            sub = sub.subtract(discountValue);
        }
        return sub.max(BigDecimal.ZERO);
    }
}
