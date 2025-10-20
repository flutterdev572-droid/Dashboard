package app.services;

import app.db.DatabaseConnection;
import app.models.AttendanceRecord;
import app.models.PayrollSummary;

import java.sql.*;
import java.time.*;
import java.util.ArrayList;
import java.util.List;

public class ReportService {

    // Retrieve attendance rows for employee between dates (inclusive)
    public List<AttendanceRecord> getAttendanceForPeriod(int employeeId, LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT attendance_id, employee_id, date, check_in, check_out, status, remarks, vacation_request_id " +
                "FROM Attendance " +
                "WHERE employee_id = ? AND date >= ? AND date <= ? " +
                "ORDER BY date";

        List<AttendanceRecord> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, employeeId);
            ps.setDate(2, Date.valueOf(from));
            ps.setDate(3, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    // Create a new AttendanceRecord using the default constructor
                    AttendanceRecord r = new AttendanceRecord();

                    // Set all properties from the ResultSet
                    r.setAttendanceId(rs.getInt("attendance_id"));
                    r.setEmployeeId(rs.getInt("employee_id"));
                    r.setDate(rs.getDate("date").toLocalDate());

                    Time ci = rs.getTime("check_in");
                    Time co = rs.getTime("check_out");
                    r.setCheckIn(ci == null ? null : ci.toLocalTime());
                    r.setCheckOut(co == null ? null : co.toLocalTime());

                    r.setStatus(rs.getString("status"));
                    r.setRemarks(rs.getString("remarks"));

                    int vr = rs.getInt("vacation_request_id");
                    r.setVacationRequestId(rs.wasNull() ? null : vr);

                    // Set vacation status based on the status field or vacation_request_id
                    boolean isVacation = "On Vacation".equalsIgnoreCase(rs.getString("status")) ||
                            rs.getInt("vacation_request_id") > 0;
                    r.setVacation(isVacation);

                    // Note: employeeName might not be in this query result
                    // If you need it, you'll have to either:
                    // 1. Join with Employees table in the SQL query, or
                    // 2. Fetch it separately

                    list.add(r);
                }
            }
        }
        return list;
    }

    // Compute payroll summary for period. Business rules:
    // - Full work day = 8h; working hours normally 08:00 - 16:00
    // - Grace for check-in until 08:30 → no deduction
    // - Overtime = hours after 16:00
    // - Hour price = salary / 30 / 8
    // - Overtime pay multiplier = 2x
    // - Deductions: if check-in > 08:30, deduct the late hours (pro-rated)
    public PayrollSummary computePayrollForPeriod(int employeeId, LocalDate from, LocalDate to) throws SQLException {
        PayrollSummary summary = new PayrollSummary();

        // 1) load employee basic and salary (assumes Employees table has salary and name)
        String empSql = "SELECT name, salary FROM Employees WHERE employee_id = ?";
        double salary = 0;
        String name = "";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(empSql)) {
            ps.setInt(1, employeeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    name = rs.getString("name");
                    salary = rs.getDouble("salary");
                } else {
                    throw new SQLException("Employee not found: " + employeeId);
                }
            }
        }

        summary.setEmployeeId(employeeId);
        summary.setEmployeeName(name);

        List<AttendanceRecord> rows = getAttendanceForPeriod(employeeId, from, to);

        // totals
        int fullDaysEquivalent = 0;
        double totalOvertimeHours = 0.0;
        double totalDeductions = 0.0;
        double totalBonus = 0.0; // you may read bonuses from Payroll table if you store them by month/day

        // compute per-day
        for (AttendanceRecord r : rows) {
            // if On Vacation or Sick Leave — treat as full day (8)
            if ("On Vacation".equalsIgnoreCase(r.getStatus()) || "Sick Leave".equalsIgnoreCase(r.getStatus())) {
                fullDaysEquivalent += 1;
                continue;
            }

            if ("Present".equalsIgnoreCase(r.getStatus())) {
                LocalTime checkIn = r.getCheckIn();
                LocalTime checkOut = r.getCheckOut();

                // if missing either, consider as absent -> no work
                if (checkIn == null || checkOut == null) {
                    continue;
                }

                // worked hours as difference
                Duration worked = Duration.between(checkIn, checkOut);
                double workedHours = worked.toMinutes() / 60.0;

                // count day as full if workedHours >= 7.5 (tolerance)
                if (workedHours >= 7.5) {
                    fullDaysEquivalent += 1;
                } else if (workedHours > 0) {
                    fullDaysEquivalent += 0; // partial day - not counted as full; could be aggregated as fraction if needed
                }

                // deductions for late arrival beyond 08:30
                LocalTime grace = LocalTime.of(8,30);
                if (checkIn.isAfter(grace)) {
                    Duration late = Duration.between(grace, checkIn);
                    double lateHours = late.toMinutes() / 60.0;
                    totalDeductions += lateHours; // we'll multiply by hourly rate later
                }

                // overtime after 16:00
                LocalTime endOfDay = LocalTime.of(16,0);
                if (checkOut.isAfter(endOfDay)) {
                    Duration ot = Duration.between(endOfDay, checkOut);
                    double otHours = ot.toMinutes() / 60.0;
                    totalOvertimeHours += otHours;
                }
            }
        }

        // compute rates
        double hourPrice = (salary / 30.0) / 8.0;
        double overtimePay = totalOvertimeHours * hourPrice * 2.0;
        double deductionsMoney = totalDeductions * hourPrice;

        // base salary allocated for days worked: pro-rate by fullDaysEquivalent
        double baseSalaryForPeriod = (salary / 30.0) * fullDaysEquivalent;

        double totalPayable = baseSalaryForPeriod + overtimePay + totalBonus - deductionsMoney;

        summary.setTotalDaysWorked(fullDaysEquivalent);
        summary.setBaseSalaryForPeriod(round(baseSalaryForPeriod));
        summary.setTotalOvertimeHours(round(totalOvertimeHours));
        summary.setOvertimePay(round(overtimePay));
        summary.setTotalBonus(round(totalBonus));
        summary.setTotalDeductions(round(deductionsMoney));


        return summary;
    }

    private double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    // Export attendance list to Excel using Apache POI
    // Caller provides the list (or we can call getAttendanceForPeriod ourselves)
    public void exportAttendanceToExcel(List<AttendanceRecord> data, String filePath, String employeeName, LocalDate from, LocalDate to) throws Exception {
        // Uses Apache POI - make sure dependency added on pom.xml or libs.
        org.apache.poi.xssf.usermodel.XSSFWorkbook wb = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
        org.apache.poi.ss.usermodel.Sheet sheet = wb.createSheet("Attendance");

        int rownum = 0;
        org.apache.poi.ss.usermodel.Row header = sheet.createRow(rownum++);
        String[] headings = new String[] {"Date", "Status", "Check In", "Check Out", "Worked Hours", "Remarks"};
        for (int i=0;i<headings.length;i++) header.createCell(i).setCellValue(headings[i]);

        for (AttendanceRecord r : data) {
            org.apache.poi.ss.usermodel.Row row = sheet.createRow(rownum++);
            row.createCell(0).setCellValue(r.getDate().toString());
            row.createCell(1).setCellValue(r.getStatus());
            row.createCell(2).setCellValue(r.getCheckIn() == null ? "" : r.getCheckIn().toString());
            row.createCell(3).setCellValue(r.getCheckOut() == null ? "" : r.getCheckOut().toString());
            if (r.getCheckIn() != null && r.getCheckOut() != null) {
                double hours = Duration.between(r.getCheckIn(), r.getCheckOut()).toMinutes() / 60.0;
                row.createCell(4).setCellValue(Math.round(hours * 100.0) / 100.0);
            } else {
                row.createCell(4).setCellValue("");
            }
            row.createCell(5).setCellValue(r.getRemarks() == null ? "" : r.getRemarks());
        }

        // Autosize columns
        for (int i=0;i<headings.length;i++) sheet.autoSizeColumn(i);

        // Save
        try (java.io.FileOutputStream fos = new java.io.FileOutputStream(filePath)) {
            wb.write(fos);
        } finally {
            wb.close();
        }
    }
}
