package app.models;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;

public class OvertimeLatenessRecord {
    private final int recordId;
    private final int employeeId;
    private final String employeeName;
    private final LocalDate date;
    private final LocalTime checkIn;
    private final LocalTime checkOut;
    private final double regularHours;
    private final double overtimeHours;
    private final int latenessMinutes;
    private final double latenessDeduction;
    private final double absentDeduction;
    private final double overtimePay;
    private final double fridayPay; // ✅ حقل الجمعة الجديد
    private final boolean isProcessed;
    private final LocalDateTime createdDate;
    private final LocalDateTime processedDate;
    private int earlyLeaveMinutes;
    private double earlyLeaveDeduction;

    // ✅ Updated constructor مع Friday Pay
    public OvertimeLatenessRecord(int recordId, int employeeId, String employeeName,
                                  LocalDate date, LocalTime checkIn, LocalTime checkOut,
                                  double regularHours, double overtimeHours, int latenessMinutes,
                                  double latenessDeduction, double absentDeduction,
                                  double overtimePay, double fridayPay, // ✅ أضف هنا
                                  int earlyLeaveMinutes, double earlyLeaveDeduction,
                                  boolean isProcessed, LocalDateTime createdDate, LocalDateTime processedDate) {
        this.recordId = recordId;
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.date = date;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.regularHours = regularHours;
        this.overtimeHours = overtimeHours;
        this.latenessMinutes = latenessMinutes;
        this.latenessDeduction = latenessDeduction;
        this.absentDeduction = absentDeduction;
        this.overtimePay = overtimePay;
        this.fridayPay = fridayPay; // ✅
        this.earlyLeaveMinutes = earlyLeaveMinutes;
        this.earlyLeaveDeduction = earlyLeaveDeduction;
        this.isProcessed = isProcessed;
        this.createdDate = createdDate;
        this.processedDate = processedDate;
    }

    // --- Getters ---
    public int getRecordId() { return recordId; }
    public int getEmployeeId() { return employeeId; }
    public String getEmployeeName() { return employeeName; }
    public LocalDate getDate() { return date; }
    public LocalTime getCheckIn() { return checkIn; }
    public LocalTime getCheckOut() { return checkOut; }
    public double getRegularHours() { return regularHours; }
    public double getOvertimeHours() { return overtimeHours; }
    public int getLatenessMinutes() { return latenessMinutes; }
    public double getLatenessDeduction() { return latenessDeduction; }
    public double getAbsentDeduction() { return absentDeduction; }
    public double getOvertimePay() { return overtimePay; }
    public double getFridayPay() { return fridayPay; } // ✅ Getter الجديد
    public boolean isProcessed() { return isProcessed; }
    public LocalDateTime getCreatedDate() { return createdDate; }
    public LocalDateTime getProcessedDate() { return processedDate; }
    public int getEarlyLeaveMinutes() { return earlyLeaveMinutes; }
    public double getEarlyLeaveDeduction() { return earlyLeaveDeduction; }

    // --- Setters ---
    public void setEarlyLeaveMinutes(int earlyLeaveMinutes) {
        this.earlyLeaveMinutes = earlyLeaveMinutes;
    }

    public void setEarlyLeaveDeduction(double earlyLeaveDeduction) {
        this.earlyLeaveDeduction = earlyLeaveDeduction;
    }
}