package app.models;

public class PayrollSummary {
    private int employeeId;
    private String employeeName;
    private double baseSalary; // Monthly salary from employee table
    private double baseSalaryForPeriod; // Calculated salary for the period
    private int totalDaysWorked;
    private double totalOvertimeHours;
    private double overtimePay;
    private double totalBonus;
    private double totalDeductions;

    // Constructors
    public PayrollSummary() {}

    // Getters and Setters
    public int getEmployeeId() { return employeeId; }
    public void setEmployeeId(int employeeId) { this.employeeId = employeeId; }

    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }

    public double getBaseSalary() { return baseSalary; }
    public void setBaseSalary(double baseSalary) { this.baseSalary = baseSalary; }

    public double getBaseSalaryForPeriod() { return baseSalaryForPeriod; }
    public void setBaseSalaryForPeriod(double baseSalaryForPeriod) { this.baseSalaryForPeriod = baseSalaryForPeriod; }

    public int getTotalDaysWorked() { return totalDaysWorked; }
    public void setTotalDaysWorked(int totalDaysWorked) { this.totalDaysWorked = totalDaysWorked; }

    public double getTotalOvertimeHours() { return totalOvertimeHours; }
    public void setTotalOvertimeHours(double totalOvertimeHours) { this.totalOvertimeHours = totalOvertimeHours; }

    public double getOvertimePay() { return overtimePay; }
    public void setOvertimePay(double overtimePay) { this.overtimePay = overtimePay; }

    public double getTotalBonus() { return totalBonus; }
    public void setTotalBonus(double totalBonus) { this.totalBonus = totalBonus; }

    public double getTotalDeductions() { return totalDeductions; }
    public void setTotalDeductions(double totalDeductions) { this.totalDeductions = totalDeductions; }
}