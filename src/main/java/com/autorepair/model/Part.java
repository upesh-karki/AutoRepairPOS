package com.autorepair.model;

import java.math.BigDecimal;

public class Part {

    private String partName = "";
    private BigDecimal unitPrice = BigDecimal.ZERO;
    private int quantity = 1;
    private BigDecimal lineTotal = BigDecimal.ZERO;

    public Part() {}

    public Part(String partName, BigDecimal unitPrice, int quantity) {
        this.partName = partName != null ? partName : "";
        this.unitPrice = unitPrice != null ? unitPrice : BigDecimal.ZERO;
        this.quantity = Math.max(0, quantity);
        this.lineTotal = this.unitPrice.multiply(BigDecimal.valueOf(this.quantity));
    }

    public String getPartName() { return partName; }
    public void setPartName(String partName) { this.partName = partName != null ? partName : ""; }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice != null ? unitPrice : BigDecimal.ZERO;
        recalcLineTotal();
    }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) {
        this.quantity = Math.max(0, quantity);
        recalcLineTotal();
    }

    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal lineTotal) { this.lineTotal = lineTotal != null ? lineTotal : BigDecimal.ZERO; }

    private void recalcLineTotal() {
        this.lineTotal = this.unitPrice.multiply(BigDecimal.valueOf(this.quantity));
    }
}
