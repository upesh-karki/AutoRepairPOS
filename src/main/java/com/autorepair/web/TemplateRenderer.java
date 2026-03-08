package com.autorepair.web;

import com.autorepair.model.Part;
import com.autorepair.model.Repair;
import com.autorepair.model.Vehicle;
import io.pebbletemplates.pebble.PebbleEngine;
import io.pebbletemplates.pebble.loader.ClasspathLoader;
import io.pebbletemplates.pebble.template.PebbleTemplate;

import java.io.StringWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Renders Pebble HTML templates from classpath (templates/).
 */
public class TemplateRenderer {

    private final PebbleEngine engine;

    public TemplateRenderer() {
        this.engine = new PebbleEngine.Builder()
                .loader(new ClasspathLoader())
                .build();
    }

    public String render(String templatePath, Map<String, Object> model) {
        try {
            String path = templatePath.startsWith("templates/") ? templatePath : "templates/" + templatePath;
            PebbleTemplate template = engine.getTemplate(path);
            Writer writer = new StringWriter();
            Map<String, Object> safeModel = toSafeModel(model);
            template.evaluate(writer, safeModel);
            return writer.toString();
        } catch (Exception e) {
            throw new RuntimeException("Template render failed: " + templatePath, e);
        }
    }

    /** Convert model values to types Pebble can display (e.g. BigDecimal to string). */
    private Map<String, Object> toSafeModel(Map<String, Object> model) {
        if (model == null) return new HashMap<>();
        Map<String, Object> out = new HashMap<>();
        for (Map.Entry<String, Object> e : model.entrySet()) {
            out.put(e.getKey(), toSafeValue(e.getValue()));
        }
        return out;
    }

    private Object toSafeValue(Object v) {
        if (v == null) return null;
        if (v instanceof BigDecimal) return ((BigDecimal) v).toPlainString();
        if (v instanceof LocalDateTime) return ((LocalDateTime) v).toString();
        if (v instanceof Vehicle) return vehicleToMap((Vehicle) v);
        if (v instanceof Repair) return repairToMap((Repair) v);
        if (v instanceof Part) return partToMap((Part) v);
        return v;
    }

    private Map<String, Object> vehicleToMap(Vehicle v) {
        Map<String, Object> m = new HashMap<>();
        m.put("vehicleNumber", v.getVehicleNumber());
        m.put("customerName", v.getCustomerName());
        m.put("phone", v.getPhone());
        m.put("permanentNotes", v.getPermanentNotes());
        m.put("repairs", v.getRepairs().stream().map(this::repairToMap).collect(Collectors.toList()));
        return m;
    }

    private Map<String, Object> repairToMap(Repair r) {
        Map<String, Object> m = new HashMap<>();
        m.put("sheetName", r.getSheetName());
        m.put("repairDateFormatted", r.getRepairDateFormatted());
        m.put("repairDateTimeFormatted", r.getRepairDateTimeFormatted());
        m.put("repairTimeFormatted", r.getRepairTimeFormatted());
        m.put("vehicleNumber", r.getVehicleNumber());
        m.put("customerName", r.getCustomerName());
        m.put("referredMechanicName", r.getReferredMechanicName());
        m.put("discountType", r.getDiscountType());
        m.put("discountValue", r.getDiscountValue() != null ? r.getDiscountValue().toPlainString() : "0");
        m.put("amountPaid", r.getAmountPaid() != null ? r.getAmountPaid().toPlainString() : "0");
        m.put("amountOwed", r.getAmountOwed() != null ? r.getAmountOwed().toPlainString() : "0");
        m.put("jobLocked", r.isJobLocked());
        m.put("parts", r.getParts().stream().map(this::partToMap).collect(Collectors.toList()));
        m.put("repairNotes", r.getRepairNotes());
        m.put("partsSubtotal", r.getPartsSubtotal() != null ? r.getPartsSubtotal().toPlainString() : "0");
        m.put("grandTotal", r.getGrandTotal() != null ? r.getGrandTotal().toPlainString() : "0");
        return m;
    }

    private Map<String, Object> partToMap(Part p) {
        Map<String, Object> m = new HashMap<>();
        m.put("partName", p.getPartName());
        m.put("unitPrice", p.getUnitPrice() != null ? p.getUnitPrice().toPlainString() : "0");
        m.put("quantity", p.getQuantity());
        m.put("lineTotal", p.getLineTotal() != null ? p.getLineTotal().toPlainString() : "0");
        return m;
    }
}
