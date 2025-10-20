package app.services;

import app.db.DatabaseConnection;
import app.models.OvertimeLatenessRecord;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class OvertimeLatenessService {

    // --- Get overtime/lateness records for employee and date range ---
    public List<OvertimeLatenessRecord> getOvertimeLatenessRecords(String employeeName, Date startDate, Date endDate) throws SQLException {
        List<OvertimeLatenessRecord> records = new ArrayList<>();

        String sql = """
        SELECT 
            ol.record_id,
            ol.employee_id,
            e.name AS employee_name,
            ol.date,
            ol.check_in,
            ol.check_out,
            ol.regular_hours,
            ol.overtime_hours,
            ol.lateness_minutes,
            ol.lateness_deduction,
            ol.absent_deduction,
            ol.overtime_pay,
            ol.friday_pay, -- ✅ أضف هذا العمود
            ol.early_leave_minutes,
            ol.early_leave_deduction,
            ol.is_processed,
            ol.created_date,
            ol.processed_date
        FROM OvertimeLateness ol
        JOIN employees e ON ol.employee_id = e.employee_id
        WHERE (e.name LIKE ?)
        AND ol.date BETWEEN ? AND ?
        ORDER BY ol.date DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            String namePattern = (employeeName == null || employeeName.trim().isEmpty())
                    ? "%"
                    : "%" + employeeName + "%";

            stmt.setString(1, namePattern);
            stmt.setDate(2, startDate);
            stmt.setDate(3, endDate);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                OvertimeLatenessRecord record = new OvertimeLatenessRecord(
                        rs.getInt("record_id"),
                        rs.getInt("employee_id"),
                        rs.getString("employee_name"),
                        rs.getDate("date").toLocalDate(),
                        rs.getTime("check_in") != null ? rs.getTime("check_in").toLocalTime() : null,
                        rs.getTime("check_out") != null ? rs.getTime("check_out").toLocalTime() : null,
                        rs.getDouble("regular_hours"),
                        rs.getDouble("overtime_hours"),
                        rs.getInt("lateness_minutes"),
                        rs.getDouble("lateness_deduction"),
                        rs.getDouble("absent_deduction"),
                        rs.getDouble("overtime_pay"),
                        rs.getDouble("friday_pay"), // ✅ تمرير قيمة الجمعة
                        rs.getInt("early_leave_minutes"),
                        rs.getDouble("early_leave_deduction"),
                        rs.getBoolean("is_processed"),
                        rs.getTimestamp("created_date").toLocalDateTime(),
                        rs.getTimestamp("processed_date") != null ? rs.getTimestamp("processed_date").toLocalDateTime() : null
                );

                records.add(record);

                // Debug log محدث
                System.out.printf(
                        "DEBUG Record: %s | %s | Overtime: $%.2f | Friday: $%.2f | Lateness: %d min ($%.2f) | EarlyLeave: %d min ($%.2f)%n",
                        record.getEmployeeName(),
                        record.getDate(),
                        record.getOvertimePay(),
                        record.getFridayPay(),
                        record.getLatenessMinutes(),
                        record.getLatenessDeduction(),
                        record.getEarlyLeaveMinutes(),
                        record.getEarlyLeaveDeduction()
                );
            }

            System.out.println("DEBUG: Found " + records.size() + " records");
        }

        return records;
    }

    // --- Get summary statistics for employee ---
    public OvertimeLatenessSummary getOvertimeLatenessSummary(int employeeId, Date startDate, Date endDate) throws SQLException {
        String sql = """
            SELECT 
                COUNT(*) as total_records,
                COALESCE(SUM(overtime_hours), 0) as total_overtime_hours,
                COALESCE(SUM(overtime_pay), 0) as total_overtime_pay,
                COALESCE(SUM(friday_pay), 0) as total_friday_pay, -- ✅ إضافة الجمعة
                COALESCE(SUM(lateness_minutes), 0) as total_lateness_minutes,
                COALESCE(SUM(lateness_deduction), 0) as total_lateness_deduction,
                COALESCE(SUM(absent_deduction), 0) as total_absent_deduction,
                COALESCE(SUM(early_leave_deduction), 0) as total_early_leave_deduction
            FROM OvertimeLateness
            WHERE employee_id = ? AND date BETWEEN ? AND ?
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, employeeId);
            stmt.setDate(2, startDate);
            stmt.setDate(3, endDate);

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return new OvertimeLatenessSummary(
                        rs.getInt("total_records"),
                        rs.getDouble("total_overtime_hours"),
                        rs.getDouble("total_overtime_pay"),
                        rs.getDouble("total_friday_pay"), // ✅
                        rs.getInt("total_lateness_minutes"),
                        rs.getDouble("total_lateness_deduction"),
                        rs.getDouble("total_absent_deduction"),
                        rs.getDouble("total_early_leave_deduction")
                );
            }
        }

        return new OvertimeLatenessSummary(0, 0, 0, 0, 0, 0, 0, 0);
    }

    // --- Get all employee names ---
    public List<String> getAllEmployeeNames() {
        List<String> employeeNames = new ArrayList<>();
        String sql = "SELECT DISTINCT e.name FROM employees e ORDER BY e.name";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                employeeNames.add(rs.getString("name"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to fetch employee names", e);
        }

        return employeeNames;
    }

    // --- Helper class for summary statistics ---
    public static class OvertimeLatenessSummary {
        private final int totalRecords;
        private final double totalOvertimeHours;
        private final double totalOvertimePay;
        private final double totalFridayPay; // ✅
        private final int totalLatenessMinutes;
        private final double totalLatenessDeduction;
        private final double totalAbsentDeduction;
        private final double totalEarlyLeaveDeduction;

        public OvertimeLatenessSummary(int totalRecords, double totalOvertimeHours,
                                       double totalOvertimePay, double totalFridayPay,
                                       int totalLatenessMinutes, double totalLatenessDeduction,
                                       double totalAbsentDeduction, double totalEarlyLeaveDeduction) {
            this.totalRecords = totalRecords;
            this.totalOvertimeHours = totalOvertimeHours;
            this.totalOvertimePay = totalOvertimePay;
            this.totalFridayPay = totalFridayPay; // ✅
            this.totalLatenessMinutes = totalLatenessMinutes;
            this.totalLatenessDeduction = totalLatenessDeduction;
            this.totalAbsentDeduction = totalAbsentDeduction;
            this.totalEarlyLeaveDeduction = totalEarlyLeaveDeduction;
        }

        // Getters
        public int getTotalRecords() { return totalRecords; }
        public double getTotalOvertimeHours() { return totalOvertimeHours; }
        public double getTotalOvertimePay() { return totalOvertimePay; }
        public double getTotalFridayPay() { return totalFridayPay; } // ✅
        public int getTotalLatenessMinutes() { return totalLatenessMinutes; }
        public double getTotalLatenessDeduction() { return totalLatenessDeduction; }
        public double getTotalAbsentDeduction() { return totalAbsentDeduction; }
        public double getTotalEarlyLeaveDeduction() { return totalEarlyLeaveDeduction; }
    }
}