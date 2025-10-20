package app.models;

import java.time.LocalDate;

public class BonusDeductionRecord {
    private final String employeeName;
    private final String type; // Day or Hour
    private final double value;
    private final String status; // Bonus or Deduction
    private final LocalDate fromDate;
    private final LocalDate toDate;
    private final int quantity;

    // Constructor for individual adjustments
    public BonusDeductionRecord(String employeeName, String type, double value,
                                String status, LocalDate fromDate, LocalDate toDate, int quantity) {
        this.employeeName = employeeName;
        this.type = type;
        this.value = value;
        this.status = status;
        this.fromDate = fromDate;
        this.toDate = toDate;
        this.quantity = quantity;
    }

    // Getters
    public String getEmployeeName() { return employeeName; }
    public String getType() { return type; }
    public double getValue() { return value; }
    public String getStatus() { return status; }
    public LocalDate getFromDate() { return fromDate; }
    public LocalDate getToDate() { return toDate; }
    public int getQuantity() { return quantity; }
}