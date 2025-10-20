package app.models;

import java.util.List;

public class PayrollRecord {
    private final String employeeName;
    private final String month;
    private final double salary;

    private final int bonusDays;
    private final double bonusMoney;

    private final int overtimeHours;
    private final double overtimeMoney;

    private final int latenessDays;
    private final double latenessMoney;

    private final int absentDays;
    private final double absentMoney;

    private final int earlyLeaveDays;           // ✅ added
    private final double earlyLeaveDeduction;   // ✅ added

    private final double deductions; // total of lateness + absent + early leave
    private final double totalSalary;

    private double permissionHoursUsed;
    private double permissionExcessHours;
    private double permissionDeductionMoney;
    private final double fridayPay;
    private int discountDays;
    private double discountMoney;

    // ✅ New: Overtime breakdown list
    private List<OvertimeDetail> overtimeDetails;

    // ✅ Updated constructor (added earlyLeaveDays + earlyLeaveDeduction)
    public PayrollRecord(String employeeName, String month, double salary,
                         int bonusDays, double bonusMoney,
                         int overtimeHours, double overtimeMoney,
                         int latenessDays, double latenessMoney,
                         int absentDays, double absentMoney,
                         int earlyLeaveDays, double earlyLeaveDeduction,
                         double deductions, double totalSalary,
                         double permissionHoursUsed, double permissionExcessHours,
                         double permissionDeductionMoney,
                         double fridayPay

    ) {

        this.employeeName = employeeName;
        this.month = month;
        this.salary = salary;
        this.bonusDays = bonusDays;
        this.bonusMoney = bonusMoney;
        this.overtimeHours = overtimeHours;
        this.overtimeMoney = overtimeMoney;
        this.latenessDays = latenessDays;
        this.latenessMoney = latenessMoney;
        this.absentDays = absentDays;
        this.absentMoney = absentMoney;
        this.earlyLeaveDays = earlyLeaveDays;                // ✅ assign
        this.earlyLeaveDeduction = earlyLeaveDeduction;      // ✅ assign
        this.deductions = deductions;
        this.totalSalary = totalSalary;
        this.permissionHoursUsed = permissionHoursUsed;
        this.permissionExcessHours = permissionExcessHours;
        this.permissionDeductionMoney = permissionDeductionMoney;
        this.fridayPay=fridayPay;
    }

    // === Getters ===
    public String getEmployeeName() { return employeeName; }
    public String getMonth() { return month; }
    public double getSalary() { return salary; }
    public int getBonusDays() { return bonusDays; }
    public double getBonusMoney() { return bonusMoney; }
    public int getOvertimeHours() { return overtimeHours; }
    public double getOvertimeMoney() { return overtimeMoney; }
    public int getLatenessDays() { return latenessDays; }
    public double getLatenessMoney() { return latenessMoney; }
    public int getAbsentDays() { return absentDays; }
    public double getAbsentMoney() { return absentMoney; }

    public int getEarlyLeaveDays() { return earlyLeaveDays; }              // ✅
    public double getEarlyLeaveDeduction() { return earlyLeaveDeduction; } // ✅

    public double getDeductions() { return deductions; }
    public double getTotalSalary() { return totalSalary; }

    public double getPermissionHoursUsed() { return permissionHoursUsed; }
    public void setPermissionHoursUsed(double permissionHoursUsed) { this.permissionHoursUsed = permissionHoursUsed; }

    public double getPermissionExcessHours() { return permissionExcessHours; }
    public void setPermissionExcessHours(double permissionExcessHours) { this.permissionExcessHours = permissionExcessHours; }

    public double getPermissionDeductionMoney() { return permissionDeductionMoney; }
    public void setPermissionDeductionMoney(double permissionDeductionMoney) { this.permissionDeductionMoney = permissionDeductionMoney; }

    // ✅ Overtime details (getters/setters)
    public List<OvertimeDetail> getOvertimeDetails() {
        return overtimeDetails;
    }

    public void setOvertimeDetails(List<OvertimeDetail> overtimeDetails) {
        this.overtimeDetails = overtimeDetails;
    }
    public double getFridayPay() {
        return fridayPay;
    }

    // Optional (used in UI mapping)
    public double getBonus() {
        return this.bonusMoney;
    }
}
