package com.autorepair.web;

import com.autorepair.model.Part;
import com.autorepair.model.Repair;
import com.autorepair.model.Vehicle;
import com.autorepair.service.VehicleService;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.staticfiles.Location;

import java.math.BigDecimal;
import java.util.*;

public class WebServer {

    private static final int PORT = 8765;
    private final VehicleService vehicleService = new VehicleService();
    private final TemplateRenderer renderer = new TemplateRenderer();

    public Javalin start() {
        Javalin app = Javalin.create(cfg -> {
            cfg.staticFiles.add("/static", Location.CLASSPATH);
        });

        app.get("/", ctx -> ctx.redirect("/search"));
        app.get("/search", this::searchPage);
        app.post("/search", this::searchPost);
        app.get("/vehicle/{num}", this::vehiclePage);
        app.get("/vehicle/{num}/new-repair", this::newRepairPage);
        app.post("/vehicle/{num}/new-repair", this::newRepairPost);
        app.get("/vehicle/{num}/repair/{sheet}", this::repairPage);
        app.post("/vehicle/{num}/repair/{sheet}", this::repairPost);
        app.get("/vehicle/{num}/repair/{sheet}/unlock", this::repairUnlock);
        app.post("/vehicle/{num}/repair/{sheet}/unlock", this::repairUnlock);
        app.get("/vehicle/{num}/receipt/{sheet}", this::receiptPage);
        app.get("/create-vehicle", this::createVehiclePage);
        app.post("/create-vehicle", this::createVehiclePost);

        return app.start(PORT);
    }

    public static int getPort() { return PORT; }

    private void searchPage(Context ctx) {
        Map<String, Object> model = new HashMap<>();
        model.put("error", ctx.queryParam("error"));
        model.put("vehicleNumber", ctx.queryParam("q"));
        ctx.html(renderer.render("search.html", model));
    }

    private void searchPost(Context ctx) {
        String num = ctx.formParam("vehicleNumber");
        if (num == null || num.isBlank()) {
            ctx.redirect("/search?error=Enter+vehicle+number");
            return;
        }
        String normalized = vehicleService.normalizeVehicleNumber(num);
        if (normalized == null) {
            ctx.redirect("/search?error=Invalid+vehicle+number+(use+4+digits)&q=" + ctx.formParam("vehicleNumber"));
            return;
        }
        Optional<Vehicle> opt = vehicleService.searchByVehicleNumber(normalized);
        if (opt.isPresent()) {
            ctx.redirect("/vehicle/" + normalized);
        } else {
            ctx.redirect("/create-vehicle?vehicleNumber=" + normalized);
        }
    }

    private void vehiclePage(Context ctx) {
        String num = ctx.pathParam("num");
        Optional<Vehicle> opt = vehicleService.searchByVehicleNumber(num);
        if (opt.isEmpty()) {
            ctx.redirect("/search?error=Vehicle+not+found");
            return;
        }
        Map<String, Object> model = new HashMap<>();
        model.put("vehicle", opt.get());
        ctx.html(renderer.render("vehicle.html", model));
    }

    private void newRepairPage(Context ctx) {
        String num = ctx.pathParam("num");
        Optional<Vehicle> opt = vehicleService.searchByVehicleNumber(num);
        if (opt.isEmpty()) {
            ctx.redirect("/search?error=Vehicle+not+found");
            return;
        }
        Map<String, Object> model = new HashMap<>();
        model.put("vehicle", opt.get());
        Repair empty = new Repair();
        empty.setRepairDateTime(java.time.LocalDateTime.now());
        empty.setVehicleNumber(num);
        empty.setCustomerName(opt.get().getCustomerName());
        empty.setParts(new ArrayList<>(List.of(new Part())));
        model.put("repair", empty);
        model.put("today", java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE));
        ctx.html(renderer.render("repair-form.html", model));
    }

    private void newRepairPost(Context ctx) {
        String num = ctx.pathParam("num");
        Optional<Vehicle> opt = vehicleService.searchByVehicleNumber(num);
        if (opt.isEmpty()) {
            ctx.redirect("/search?error=Vehicle+not+found");
            return;
        }
        Repair repair = formToRepair(ctx, null);
        repair.setVehicleNumber(num);
        repair.setCustomerName(opt.get().getCustomerName());
        repair.setJobLocked(true); // auto-lock after save
        try {
            vehicleService.addRepair(opt.get(), repair);
            ctx.redirect("/vehicle/" + num);
        } catch (Exception e) {
            Map<String, Object> model = new HashMap<>();
            model.put("vehicle", opt.get());
            model.put("repair", repair);
            model.put("error", e.getMessage());
            ctx.html(renderer.render("repair-form.html", model));
        }
    }

    private void repairPage(Context ctx) {
        String num = ctx.pathParam("num");
        String sheet = ctx.pathParam("sheet");
        Optional<Vehicle> opt = vehicleService.searchByVehicleNumber(num);
        if (opt.isEmpty()) {
            ctx.redirect("/search?error=Vehicle+not+found");
            return;
        }
        Optional<Repair> rep = vehicleService.getRepairBySheetName(opt.get(), sheet);
        if (rep.isEmpty()) {
            ctx.redirect("/vehicle/" + num + "?error=Repair+not+found");
            return;
        }
        Map<String, Object> model = new HashMap<>();
        model.put("vehicle", opt.get());
        model.put("repair", rep.get());
        model.put("today", java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE));
        ctx.html(renderer.render("repair-form.html", model));
    }

    private void repairPost(Context ctx) {
        String num = ctx.pathParam("num");
        String sheet = ctx.pathParam("sheet");
        Optional<Vehicle> opt = vehicleService.searchByVehicleNumber(num);
        if (opt.isEmpty()) {
            ctx.redirect("/search?error=Vehicle+not+found");
            return;
        }
        Optional<Repair> existing = vehicleService.getRepairBySheetName(opt.get(), sheet);
        if (existing.isEmpty()) {
            ctx.redirect("/vehicle/" + num);
            return;
        }
        if (existing.get().isJobLocked()) {
            ctx.redirect("/vehicle/" + num + "/repair/" + sheet + "?error=Job+is+locked.+Check+Unlock+to+edit.");
            return;
        }
        Repair repair = formToRepair(ctx, sheet);
        repair.setSheetName(sheet);
        repair.setVehicleNumber(num);
        repair.setCustomerName(opt.get().getCustomerName());
        repair.setJobLocked(true); // auto-lock after save
        try {
            vehicleService.updateRepair(opt.get(), sheet, repair, true);
            ctx.redirect("/vehicle/" + num);
        } catch (Exception e) {
            Map<String, Object> model = new HashMap<>();
            model.put("vehicle", opt.get());
            model.put("repair", repair);
            model.put("error", e.getMessage());
            ctx.html(renderer.render("repair-form.html", model));
        }
    }

    private void repairUnlock(Context ctx) {
        String num = ctx.pathParam("num");
        String sheet = ctx.pathParam("sheet");
        try {
            Optional<Vehicle> opt = vehicleService.searchByVehicleNumber(num);
            if (opt.isPresent()) {
                vehicleService.setRepairLocked(opt.get(), sheet, false);
            }
        } catch (Exception ignored) {}
        ctx.redirect("/vehicle/" + num + "/repair/" + sheet);
    }

    private void receiptPage(Context ctx) {
        String num = ctx.pathParam("num");
        String sheet = ctx.pathParam("sheet");
        Optional<Vehicle> opt = vehicleService.searchByVehicleNumber(num);
        if (opt.isEmpty()) {
            ctx.redirect("/search?error=Vehicle+not+found");
            return;
        }
        Optional<Repair> rep = vehicleService.getRepairBySheetName(opt.get(), sheet);
        if (rep.isEmpty()) {
            ctx.redirect("/vehicle/" + num);
            return;
        }
        Map<String, Object> model = new HashMap<>();
        model.put("vehicle", opt.get());
        model.put("repair", rep.get());
        ctx.html(renderer.render("receipt.html", model));
    }

    private void createVehiclePage(Context ctx) {
        Map<String, Object> model = new HashMap<>();
        model.put("vehicleNumber", ctx.queryParam("vehicleNumber"));
        model.put("error", ctx.queryParam("error"));
        ctx.html(renderer.render("create-vehicle.html", model));
    }

    private void createVehiclePost(Context ctx) {
        String num = ctx.formParam("vehicleNumber");
        String customer = ctx.formParam("customerName");
        String phone = ctx.formParam("phone");
        String notes = ctx.formParam("permanentNotes");
        String normalized = vehicleService.normalizeVehicleNumber(num != null ? num : "");
        if (normalized == null) {
            ctx.redirect("/create-vehicle?error=Invalid+vehicle+number&vehicleNumber=" + (num != null ? num : ""));
            return;
        }
        if (vehicleService.vehicleExists(normalized)) {
            ctx.redirect("/vehicle/" + normalized);
            return;
        }
        try {
            vehicleService.createVehicle(normalized, customer, phone, notes);
            ctx.redirect("/vehicle/" + normalized);
        } catch (Exception e) {
            Map<String, Object> model = new HashMap<>();
            model.put("vehicleNumber", normalized);
            model.put("customerName", customer);
            model.put("phone", phone);
            model.put("permanentNotes", notes);
            model.put("error", e.getMessage());
            ctx.html(renderer.render("create-vehicle.html", model));
        }
    }

    private Repair formToRepair(Context ctx, String sheetName) {
        Repair r = new Repair();
        String dateStr = ctx.formParam("repairDate");
        String timeStr = ctx.formParam("repairTime");
        r.setRepairDateTime(VehicleService.parseRepairDateTime(dateStr, timeStr));
        r.setVehicleNumber(ctx.formParam("vehicleNumber"));
        r.setCustomerName(ctx.formParam("customerName"));
        r.setReferredMechanicName(ctx.formParam("referredMechanicName"));
        r.setDiscountType("percent".equalsIgnoreCase(ctx.formParam("discountType")) ? "percent" : "flat");
        r.setDiscountValue(parseDecimal(ctx.formParam("discountValue")));
        r.setAmountPaid(parseDecimal(ctx.formParam("amountPaid")));
        r.setAmountOwed(parseDecimal(ctx.formParam("amountOwed")));
        r.setJobLocked("on".equals(ctx.formParam("jobLocked")));
        r.setRepairNotes(ctx.formParam("repairNotes"));

        List<Part> parts = new ArrayList<>();
        List<String> names = ctx.formParamMap().getOrDefault("partName", List.of());
        List<String> prices = ctx.formParamMap().getOrDefault("unitPrice", List.of());
        List<String> qties = ctx.formParamMap().getOrDefault("quantity", List.of());
        int maxRows = Math.max(names.size(), Math.max(prices.size(), Math.max(qties.size(), 1)));
        for (int i = 0; i < maxRows; i++) {
            String name = i < names.size() ? names.get(i) : "";
            BigDecimal price = i < prices.size() ? parseDecimal(prices.get(i)) : BigDecimal.ZERO;
            int qty = i < qties.size() ? parseInt(qties.get(i), 0) : 0;
            if (name.isBlank() && price.compareTo(BigDecimal.ZERO) == 0 && qty == 0 && parts.size() > 0) continue;
            Part p = new Part(name, price, qty);
            parts.add(p);
        }
        if (parts.isEmpty()) parts.add(new Part());
        r.setParts(parts);
        return r;
    }

    private static BigDecimal parseDecimal(String s) {
        if (s == null || s.isBlank()) return BigDecimal.ZERO;
        try {
            return new BigDecimal(s.trim());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private static int parseInt(String s, int def) {
        if (s == null || s.isBlank()) return def;
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
