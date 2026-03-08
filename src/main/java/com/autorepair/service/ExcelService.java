package com.autorepair.service;

import com.autorepair.AppConfig;
import com.autorepair.model.Part;
import com.autorepair.model.Repair;
import com.autorepair.model.Vehicle;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Reads and writes vehicle/repair data to/from Excel (.xlsx) files.
 * One vehicle number = one file; filename = 4-digit vehicle number only (e.g. 1234.xlsx).
 * Safe write: temp file → close → backup original → replace. Only one write at a time.
 */
public class ExcelService {

    private static final String SHEET_VEHICLE = "Vehicle";
    private static final DateTimeFormatter DATETIME_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    /** Only one Excel file may be open for writing at a time. */
    private static final Object WRITE_LOCK = new Object();

    public Path getDataDirectory() {
        Path dir = AppConfig.getDataDirectory();
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new RuntimeException("Could not create data directory: " + dir, e);
        }
        return dir;
    }

    public Optional<Path> findVehicleFile(String vehicleNumber) {
        if (vehicleNumber == null || vehicleNumber.isBlank()) return Optional.empty();
        String normalized = normalizeVehicleNumber(vehicleNumber);
        if (normalized == null) return Optional.empty();
        Path file = getDataDirectory().resolve(normalized + ".xlsx");
        return Files.isRegularFile(file) ? Optional.of(file) : Optional.empty();
    }

    /**
     * Normalize to 4-digit string, or null if invalid.
     */
    public String normalizeVehicleNumber(String input) {
        if (input == null || input.isBlank()) return null;
        String digits = input.replaceAll("\\D", "");
        if (digits.length() < 4) return null;
        if (digits.length() > 4) digits = digits.substring(0, 4);
        return digits;
    }

    public boolean isValidVehicleNumber(String input) {
        return normalizeVehicleNumber(input) != null;
    }

    public Vehicle loadVehicle(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file); Workbook wb = new XSSFWorkbook(in)) {
            Vehicle v = new Vehicle();
            Sheet sheet = wb.getSheet(SHEET_VEHICLE);
            if (sheet == null) return v;

            v.setVehicleNumber(getCellString(sheet, 1, 0));
            v.setCustomerName(getCellString(sheet, 1, 1));
            v.setPhone(getCellString(sheet, 1, 2));
            v.setPermanentNotes(getCellString(sheet, 1, 3));

            List<Repair> repairs = new ArrayList<>();
            int row = 5;
            while (row <= sheet.getLastRowNum()) {
                String sheetName = getCellString(sheet, 1, row);
                if (sheetName == null || sheetName.isBlank()) break;
                Repair r = loadRepairSheet(wb, sheetName, v.getVehicleNumber(), v.getCustomerName());
                if (r != null) repairs.add(r);
                row++;
            }
            v.setRepairs(repairs);
            return v;
        }
    }

    private Repair loadRepairSheet(Workbook wb, String sheetName, String vehicleNumber, String customerName) {
        Sheet sheet = wb.getSheet(sheetName);
        if (sheet == null) return null;
        Repair r = new Repair();
        r.setSheetName(sheetName);
        r.setVehicleNumber(vehicleNumber);
        r.setCustomerName(customerName);

        String dateTimeStr = getCellString(sheet, 1, 0);
        if (dateTimeStr != null && !dateTimeStr.isBlank()) {
            try {
                r.setRepairDateTime(LocalDateTime.parse(dateTimeStr, DATETIME_FORMAT));
            } catch (Exception ignored) {}
        }
        r.setCustomerName(getCellString(sheet, 1, 2) != null ? getCellString(sheet, 1, 2) : customerName);
        r.setReferredMechanicName(getCellString(sheet, 1, 3));
        String discType = getCellString(sheet, 1, 4);
        if (discType != null && discType.toLowerCase().startsWith("percent")) r.setDiscountType("percent");
        else r.setDiscountType("flat");
        r.setDiscountValue(getCellBigDecimal(sheet, 2, 4));
        r.setAmountPaid(getCellBigDecimal(sheet, 1, 5));
        r.setAmountOwed(getCellBigDecimal(sheet, 1, 6));
        r.setJobLocked("TRUE".equalsIgnoreCase(getCellString(sheet, 1, 7)));

        List<Part> parts = new ArrayList<>();
        int partsStartRow = 9;
        if (sheet.getLastRowNum() >= partsStartRow) {
            for (int i = partsStartRow; i <= sheet.getLastRowNum(); i++) {
                String partName = getCellString(sheet, 0, i);
                if (partName == null && getCellBigDecimal(sheet, 1, i) == null && getCellBigDecimal(sheet, 2, i) == null)
                    break;
                Part p = new Part();
                p.setPartName(partName != null ? partName : "");
                p.setUnitPrice(getCellBigDecimal(sheet, 1, i) != null ? getCellBigDecimal(sheet, 1, i) : BigDecimal.ZERO);
                p.setQuantity(getCellInt(sheet, 2, i));
                p.setLineTotal(getCellBigDecimal(sheet, 3, i) != null ? getCellBigDecimal(sheet, 3, i) : BigDecimal.ZERO);
                parts.add(p);
            }
        }
        r.setParts(parts);

        // "Repair Notes" label row is partsStartRow + parts.size() + 1; value is on the next row (col 0)
        int notesLabelRow = partsStartRow + parts.size() + 1;
        if (sheet.getLastRowNum() >= notesLabelRow + 1 && "Repair Notes".equalsIgnoreCase(getCellString(sheet, 0, notesLabelRow))) {
            String notes = getCellString(sheet, 0, notesLabelRow + 1);
            r.setRepairNotes(notes != null ? notes : "");
        }
        return r;
    }

    private static String getCellString(Sheet sheet, int col, int row) {
        Row r = sheet.getRow(row);
        if (r == null) return null;
        Cell c = r.getCell(col);
        if (c == null) return null;
        return switch (c.getCellType()) {
            case STRING -> c.getStringCellValue();
            case NUMERIC -> String.valueOf(c.getNumericCellValue());
            default -> null;
        };
    }

    private static BigDecimal getCellBigDecimal(Sheet sheet, int col, int row) {
        Row r = sheet.getRow(row);
        if (r == null) return null;
        Cell c = r.getCell(col);
        if (c == null) return null;
        if (c.getCellType() == CellType.NUMERIC) return BigDecimal.valueOf(c.getNumericCellValue());
        if (c.getCellType() == CellType.STRING) {
            String s = c.getStringCellValue();
            if (s == null || s.isBlank()) return null;
            try { return new BigDecimal(s.trim()); } catch (NumberFormatException e) { return null; }
        }
        return null;
    }

    private static int getCellInt(Sheet sheet, int col, int row) {
        Row r = sheet.getRow(row);
        if (r == null) return 0;
        Cell c = r.getCell(col);
        if (c == null) return 0;
        if (c.getCellType() == CellType.NUMERIC) return (int) c.getNumericCellValue();
        if (c.getCellType() == CellType.STRING) {
            try { return Integer.parseInt(c.getStringCellValue().trim()); } catch (NumberFormatException e) { return 0; }
        }
        return 0;
    }

    /** Save vehicle (and its repairs) to Excel. Uses safe write: temp → backup → replace. */
    public void saveVehicle(Vehicle vehicle) throws IOException {
        String num = normalizeVehicleNumber(vehicle.getVehicleNumber());
        if (num == null) throw new IllegalArgumentException("Invalid vehicle number");
        Path dir = getDataDirectory();
        Path target = dir.resolve(num + ".xlsx");

        synchronized (WRITE_LOCK) {
            Path temp = Files.createTempFile(dir, "repair_", ".xlsx");
            try {
                try (Workbook wb = buildWorkbook(vehicle)) {
                    try (OutputStream out = Files.newOutputStream(temp)) {
                        wb.write(out);
                    }
                }
                if (Files.exists(target)) {
                    Path backup = target.resolveSibling(num + ".xlsx.bak");
                    Files.copy(target, backup, StandardCopyOption.REPLACE_EXISTING);
                }
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        }
    }

    private Workbook buildWorkbook(Vehicle vehicle) {
        Workbook wb = new XSSFWorkbook();
        Sheet vehicleSheet = wb.createSheet(SHEET_VEHICLE);
        int rowIdx = 0;
        setCell(vehicleSheet, 0, rowIdx++, "Vehicle Number", vehicle.getVehicleNumber());
        setCell(vehicleSheet, 0, rowIdx++, "Customer Name", vehicle.getCustomerName());
        setCell(vehicleSheet, 0, rowIdx++, "Phone", vehicle.getPhone());
        setCell(vehicleSheet, 0, rowIdx++, "Permanent Notes", vehicle.getPermanentNotes());
        setCell(vehicleSheet, 0, rowIdx++, "Repair Sheets", null);
        for (Repair r : vehicle.getRepairs()) {
            if (r.getSheetName() != null && !r.getSheetName().isBlank()) {
                setCell(vehicleSheet, 1, rowIdx++, null, r.getSheetName());
            }
        }

        for (Repair r : vehicle.getRepairs()) {
            if (r.getSheetName() == null || r.getSheetName().isBlank()) continue;
            Sheet repairSheet = wb.createSheet(r.getSheetName());
            int rRow = 0;
            setCell(repairSheet, 0, rRow, "Repair Date & Time", null);
            setCell(repairSheet, 1, rRow, null, r.getRepairDateTime() != null ? r.getRepairDateTime().format(DATETIME_FORMAT) : "");
            rRow++;
            setCell(repairSheet, 0, rRow, "Vehicle Number", r.getVehicleNumber());
            rRow++;
            setCell(repairSheet, 0, rRow, "Customer Name", r.getCustomerName());
            rRow++;
            setCell(repairSheet, 0, rRow, "Referred Mechanic Name", r.getReferredMechanicName());
            rRow++;
            setCell(repairSheet, 0, rRow, "Discount (flat or percent)", r.getDiscountType());
            setCell(repairSheet, 2, rRow, null, r.getDiscountValue() != null ? r.getDiscountValue().toPlainString() : "0");
            rRow++;
            setCell(repairSheet, 0, rRow, "Amount Paid", r.getAmountPaid() != null ? r.getAmountPaid().toPlainString() : "0");
            rRow++;
            setCell(repairSheet, 0, rRow, "Amount Owed", r.getAmountOwed() != null ? r.getAmountOwed().toPlainString() : "0");
            rRow++;
            setCell(repairSheet, 0, rRow, "Job Locked", r.isJobLocked() ? "TRUE" : "FALSE");
            rRow++;
            setCell(repairSheet, 0, rRow, "Part Name", null);
            setCell(repairSheet, 1, rRow, "Unit Price", null);
            setCell(repairSheet, 2, rRow, "Quantity", null);
            setCell(repairSheet, 3, rRow, "Line Total", null);
            rRow++;
            for (Part p : r.getParts()) {
                setCell(repairSheet, 0, rRow, p.getPartName(), null);
                setCell(repairSheet, 1, rRow, null, p.getUnitPrice() != null ? p.getUnitPrice().toPlainString() : "0");
                setCell(repairSheet, 2, rRow, null, String.valueOf(p.getQuantity()));
                setCell(repairSheet, 3, rRow, null, p.getLineTotal() != null ? p.getLineTotal().toPlainString() : "0");
                rRow++;
            }
            rRow++;
            setCell(repairSheet, 0, rRow++, "Repair Notes", null);
            setCell(repairSheet, 0, rRow, null, r.getRepairNotes());
        }

        return wb;
    }

    private void setCell(Sheet sheet, int col, int row, String label, String value) {
        Row r = sheet.getRow(row);
        if (r == null) r = sheet.createRow(row);
        if (label != null) {
            Cell c = r.getCell(col);
            if (c == null) c = r.createCell(col);
            c.setCellValue(label);
        }
        if (value != null) {
            int vCol = label != null ? col + 1 : col;
            Cell c = r.getCell(vCol);
            if (c == null) c = r.createCell(vCol);
            c.setCellValue(value);
        }
    }

    /** Create a new vehicle file with only the Vehicle sheet (no repairs yet). */
    public Vehicle createNewVehicle(String vehicleNumber, String customerName, String phone, String permanentNotes) {
        String num = normalizeVehicleNumber(vehicleNumber);
        if (num == null) throw new IllegalArgumentException("Invalid vehicle number");
        Vehicle v = new Vehicle();
        v.setVehicleNumber(num);
        v.setCustomerName(customerName != null ? customerName : "");
        v.setPhone(phone != null ? phone : "");
        v.setPermanentNotes(permanentNotes != null ? permanentNotes : "");
        v.setRepairs(new ArrayList<>());
        return v;
    }

    /** Resolve next repair sheet name for a given date (e.g. 2025-02-08, 2025-02-08 (2)). */
    public String nextRepairSheetNameForDate(Vehicle vehicle, String dateStr) {
        if (dateStr == null || dateStr.isBlank()) dateStr = java.time.LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
        String base = dateStr.trim();
        List<String> existing = vehicle.getRepairs().stream()
                .map(Repair::getSheetName)
                .filter(Objects::nonNull)
                .toList();
        if (!existing.contains(base)) return base;
        int n = 2;
        while (existing.contains(base + " (" + n + ")")) n++;
        return base + " (" + n + ")";
    }
}
