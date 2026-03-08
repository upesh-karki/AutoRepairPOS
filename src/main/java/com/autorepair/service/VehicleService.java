package com.autorepair.service;

import com.autorepair.model.Part;
import com.autorepair.model.Repair;
import com.autorepair.model.Vehicle;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Business logic for vehicle and repair operations.
 */
public class VehicleService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter DATETIME_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final ExcelService excelService = new ExcelService();

    public Optional<Vehicle> searchByVehicleNumber(String vehicleNumber) {
        return excelService.findVehicleFile(vehicleNumber)
                .map(this::loadVehicle)
                .orElse(Optional.empty());
    }

    private Optional<Vehicle> loadVehicle(Path path) {
        try {
            return Optional.of(excelService.loadVehicle(path));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    public boolean vehicleExists(String vehicleNumber) {
        return excelService.findVehicleFile(vehicleNumber).isPresent();
    }

    public String normalizeVehicleNumber(String input) {
        return excelService.normalizeVehicleNumber(input);
    }

    public boolean isValidVehicleNumber(String input) {
        return excelService.isValidVehicleNumber(input);
    }

    /** Create new vehicle and save to Excel. */
    public Vehicle createVehicle(String vehicleNumber, String customerName, String phone, String permanentNotes) throws IOException {
        Vehicle v = excelService.createNewVehicle(vehicleNumber, customerName, phone, permanentNotes);
        excelService.saveVehicle(v);
        return v;
    }

    /** Update vehicle info (not repairs). */
    public void updateVehicleInfo(Vehicle vehicle) throws IOException {
        Vehicle current = excelService.findVehicleFile(vehicle.getVehicleNumber())
                .map(path -> {
                    try {
                        return excelService.loadVehicle(path);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                })
                .orElse(null);
        if (current == null) return;
        current.setCustomerName(vehicle.getCustomerName());
        current.setPhone(vehicle.getPhone());
        current.setPermanentNotes(vehicle.getPermanentNotes());
        excelService.saveVehicle(current);
    }

    /** Add a new repair and save. */
    public void addRepair(Vehicle vehicle, Repair repair) throws IOException {
        Vehicle current = excelService.findVehicleFile(vehicle.getVehicleNumber())
                .map(path -> {
                    try {
                        return excelService.loadVehicle(path);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                })
                .orElse(null);
        if (current == null) return;
        String sheetName = excelService.nextRepairSheetNameForDate(current, repair.getRepairDateFormatted());
        repair.setSheetName(sheetName);
        repair.setVehicleNumber(current.getVehicleNumber());
        repair.setCustomerName(current.getCustomerName());
        if (repair.getParts() == null) repair.setParts(new ArrayList<>());
        current.getRepairs().add(repair);
        excelService.saveVehicle(current);
    }

    /** Update existing repair by sheet name. Fails if job is locked (call unlock first for admin). */
    public void updateRepair(Vehicle vehicle, String sheetName, Repair updated, boolean adminUnlock) throws IOException {
        Vehicle current = excelService.findVehicleFile(vehicle.getVehicleNumber())
                .map(path -> {
                    try {
                        return excelService.loadVehicle(path);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                })
                .orElse(null);
        if (current == null) return;
        Repair existing = current.getRepairs().stream()
                .filter(r -> sheetName.equals(r.getSheetName()))
                .findFirst()
                .orElse(null);
        if (existing == null) return;
        if (existing.isJobLocked() && !adminUnlock) return;
        existing.setRepairDateTime(updated.getRepairDateTime());
        existing.setReferredMechanicName(updated.getReferredMechanicName());
        existing.setDiscountType(updated.getDiscountType());
        existing.setDiscountValue(updated.getDiscountValue());
        existing.setAmountPaid(updated.getAmountPaid());
        existing.setAmountOwed(updated.getAmountOwed());
        existing.setJobLocked(updated.isJobLocked());
        existing.setParts(updated.getParts());
        existing.setRepairNotes(updated.getRepairNotes());
        excelService.saveVehicle(current);
    }

    /** Set job locked flag (admin only when unlocking). */
    public void setRepairLocked(Vehicle vehicle, String sheetName, boolean locked) throws IOException {
        Vehicle current = excelService.findVehicleFile(vehicle.getVehicleNumber())
                .map(path -> {
                    try {
                        return excelService.loadVehicle(path);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                })
                .orElse(null);
        if (current == null) return;
        Repair r = current.getRepairs().stream()
                .filter(rep -> sheetName.equals(rep.getSheetName()))
                .findFirst()
                .orElse(null);
        if (r == null) return;
        r.setJobLocked(locked);
        excelService.saveVehicle(current);
    }

    public Optional<Repair> getRepairBySheetName(Vehicle vehicle, String sheetName) {
        return vehicle.getRepairs().stream()
                .filter(r -> sheetName.equals(r.getSheetName()))
                .findFirst();
    }

    /** Parse date string (YYYY-MM-DD) and optional time to LocalDateTime. */
    public static LocalDateTime parseRepairDateTime(String dateStr, String timeStr) {
        LocalDate date = dateStr != null && !dateStr.isBlank()
                ? LocalDate.parse(dateStr.trim(), DATE_FORMAT)
                : LocalDate.now();
        if (timeStr != null && !timeStr.isBlank()) {
            String[] parts = timeStr.trim().split(":");
            int hour = parts.length > 0 ? parseInt(parts[0], 0) : 0;
            int minute = parts.length > 1 ? parseInt(parts[1], 0) : 0;
            return date.atTime(hour, minute);
        }
        return date.atStartOfDay();
    }

    private static int parseInt(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
