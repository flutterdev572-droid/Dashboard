package app.services;

import app.db.DatabaseConnection;
import app.models.AttendanceRecord;
import app.models.Permission;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileOutputStream;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static app.db.DatabaseConnection.getConnection;

public class AttendanceService {

    // Fetch all attendance
    public List<AttendanceRecord> getAllAttendance() {
        List<AttendanceRecord> records = new ArrayList<>();
        String sql = "SELECT a.attendance_id, a.employee_id, e.name, a.date, a.check_in, a.check_out, a.status, a.vacation_request_id " +
                "FROM Attendance a JOIN Employees e ON a.employee_id = e.employee_id " +
                "ORDER BY a.date DESC, e.name";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                AttendanceRecord record = new AttendanceRecord(
                        rs.getInt("employee_id"),
                        rs.getString("name"),
                        rs.getDate("date") != null ? rs.getDate("date").toLocalDate() : null,
                        rs.getTime("check_in") != null ? rs.getTime("check_in").toLocalTime() : null,
                        rs.getTime("check_out") != null ? rs.getTime("check_out").toLocalTime() : null,
                        rs.getString("status")
                );
                record.setAttendanceId(rs.getInt("attendance_id"));
                if (rs.getObject("vacation_request_id") != null) {
                    record.setVacationRequestId(rs.getInt("vacation_request_id"));
                }
                records.add(record);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return records;
    }

    // Save attendance + update payroll
    public void saveAttendance(AttendanceRecord record) {
        if (record.getEmployeeId() <= 0)
            throw new IllegalArgumentException("Invalid employee ID");
        if (record.getDate() == null)
            throw new IllegalArgumentException("Date is required");
        if (record.getStatus() == null || record.getStatus().trim().isEmpty())
            throw new IllegalArgumentException("Status is required");

        String sql = "INSERT INTO Attendance (employee_id, date, check_in, check_out, status, vacation_request_id) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, record.getEmployeeId());
            stmt.setDate(2, Date.valueOf(record.getDate()));

            if (record.getCheckIn() != null)
                stmt.setTime(3, Time.valueOf(record.getCheckIn()));
            else stmt.setNull(3, Types.TIME);

            if (record.getCheckOut() != null)
                stmt.setTime(4, Time.valueOf(record.getCheckOut()));
            else stmt.setNull(4, Types.TIME);

            stmt.setString(5, record.getStatus());

            if (record.getVacationRequestId() != null)
                stmt.setInt(6, record.getVacationRequestId());
            else stmt.setNull(6, Types.INTEGER);

            stmt.executeUpdate();

            if (record.getCheckOut() != null) {
                record.calculateOvertime();
//                updatePayroll(conn, record);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Failed to save attendance record: " + e.getMessage(), e);
        }
    }

    // Update attendance record
    public void updateAttendance(AttendanceRecord record) {
        if (record.getAttendanceId() <= 0)
            throw new IllegalArgumentException("Invalid attendance ID");
        if (record.getEmployeeId() <= 0)
            throw new IllegalArgumentException("Invalid employee ID");
        if (record.getDate() == null)
            throw new IllegalArgumentException("Date is required");
        if (record.getStatus() == null || record.getStatus().trim().isEmpty())
            throw new IllegalArgumentException("Status is required");

        String sql = "UPDATE Attendance SET employee_id=?, date=?, check_in=?, check_out=?, status=?, vacation_request_id=? WHERE attendance_id=?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, record.getEmployeeId());
            stmt.setDate(2, Date.valueOf(record.getDate()));

            if (record.getCheckIn() != null)
                stmt.setTime(3, Time.valueOf(record.getCheckIn()));
            else stmt.setNull(3, Types.TIME);

            if (record.getCheckOut() != null)
                stmt.setTime(4, Time.valueOf(record.getCheckOut()));
            else stmt.setNull(4, Types.TIME);

            stmt.setString(5, record.getStatus());

            if (record.getVacationRequestId() != null)
                stmt.setInt(6, record.getVacationRequestId());
            else stmt.setNull(6, Types.INTEGER);

            stmt.setInt(7, record.getAttendanceId());
            stmt.executeUpdate();

            if (record.getCheckOut() != null) {
                record.calculateOvertime();
                updatePayroll(conn, record);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Failed to update attendance record: " + e.getMessage(), e);
        }
    }

    // Delete attendance record
    public void deleteAttendance(int attendanceId) {
        String sql = "DELETE FROM Attendance WHERE attendance_id=?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, attendanceId);
            stmt.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete attendance record: " + e.getMessage(), e);
        }
    }

    // Update Payroll
    private void updatePayroll(Connection conn, AttendanceRecord record) throws SQLException {
        String payrollMonth = record.getDate().getYear() + "-" + String.format("%02d", record.getDate().getMonthValue());

        String checkSql = "SELECT payroll_id, overtime_hours, overtime_money FROM Payroll WHERE employee_id=? AND payroll_month=?";
        try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
            checkStmt.setInt(1, record.getEmployeeId());
            checkStmt.setString(2, payrollMonth);
            ResultSet rs = checkStmt.executeQuery();

            if (rs.next()) {
                int payrollId = rs.getInt("payroll_id");
                double existingHours = rs.getDouble("overtime_hours");
                double existingMoney = rs.getDouble("overtime_money");

                String updateSql = "UPDATE Payroll SET overtime_hours=?, overtime_money=? WHERE payroll_id=?";
                try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                    updateStmt.setDouble(1, existingHours + record.getOvertimeHours());
                    updateStmt.setDouble(2, existingMoney + record.getOvertimeMoney());
                    updateStmt.setInt(3, payrollId);
                    updateStmt.executeUpdate();
                }
            } else {
                String insertSql = "INSERT INTO Payroll (employee_id, payroll_month, overtime_hours, overtime_money) VALUES (?, ?, ?, ?)";
                try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                    insertStmt.setInt(1, record.getEmployeeId());
                    insertStmt.setString(2, payrollMonth);
                    insertStmt.setDouble(3, record.getOvertimeHours());
                    insertStmt.setDouble(4, record.getOvertimeMoney());
                    insertStmt.executeUpdate();
                }
            }
        }
    }

    // ✅ FIXED: Check if a permission for early leave is approved
    public boolean isEarlyLeaveApproved(int employeeId, LocalDate date) {
        String sql = "SELECT COUNT(*) FROM Permissions " +
                "WHERE employee_id = ? AND permission_date = ? " +
                "AND direct_manager_approved = 1 AND factory_manager_approved = 1 " +
                "AND hr_approved = 1 AND status = 'Approved' " +
                "AND permission_type = 'Early Leave'";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, employeeId);
            stmt.setDate(2, java.sql.Date.valueOf(date));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    // ✅ FIXED: Count early leaves in current month
    public int getMonthlyEarlyLeaveCount(int employeeId, int month, int year) {
        String sql = "SELECT COUNT(*) FROM Attendance a " +
                "LEFT JOIN Permissions p ON a.employee_id = p.employee_id " +
                "AND a.date = p.permission_date " +
                "AND p.status = 'Approved' " +
                "AND p.permission_type = 'Early Leave' " +
                "WHERE a.employee_id = ? AND MONTH(a.date) = ? AND YEAR(a.date) = ? " +
                "AND a.check_out < '16:00' AND a.status = 'Present' " +
                "AND p.permission_id IS NULL";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, employeeId);
            stmt.setInt(2, month);
            stmt.setInt(3, year);

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public int getUsedVacationDays(int employeeId, int year) {
        String sql = "SELECT ISNULL(SUM(DATEDIFF(DAY, start_date, end_date) + 1), 0) " +
                "FROM VacationRequests " +
                "WHERE employee_id = ? AND YEAR(start_date) = ? " +
                "AND status = 'Approved'";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, employeeId);
            stmt.setInt(2, year);

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
    // Add to AttendanceService class
    public boolean hasPermissionForDay(int employeeId, LocalDate date) throws SQLException {
        String sql = """
        SELECT COUNT(*) FROM Permissions 
        WHERE employee_id = ? AND permission_date = ? 
        AND status = 'Approved' 
        AND permission_type IN ('Late Come', 'Early Leave')
    """;
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, employeeId);
            stmt.setDate(2, Date.valueOf(date));
            ResultSet rs = stmt.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        }
    }
    // Add this debug method to check what's happening
    public void debugPermissions(int employeeId, LocalDate date) throws SQLException {
        System.out.println("=== DEBUG PERMISSIONS ===");
        System.out.println("Employee ID: " + employeeId);
        System.out.println("Date: " + date);

        String sql = """
        SELECT permission_id, employee_id, permission_date, permission_type, 
               hours_requested, status, direct_manager_approved, 
               factory_manager_approved, hr_approved
        FROM Permissions 
        WHERE employee_id = ? AND permission_date = ?
        ORDER BY created_date DESC
    """;

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, employeeId);
            stmt.setDate(2, Date.valueOf(date));
            ResultSet rs = stmt.executeQuery();

            int count = 0;
            while (rs.next()) {
                count++;
                System.out.println("--- Permission " + count + " ---");
                System.out.println("Permission ID: " + rs.getInt("permission_id"));
                System.out.println("Type: " + rs.getString("permission_type"));
                System.out.println("Hours: " + rs.getDouble("hours_requested"));
                System.out.println("Status: " + rs.getString("status"));
                System.out.println("Direct Manager: " + rs.getBoolean("direct_manager_approved"));
                System.out.println("Factory Manager: " + rs.getBoolean("factory_manager_approved"));
                System.out.println("HR: " + rs.getBoolean("hr_approved"));
                System.out.println("Is Approved: " + isFullyApproved(rs));
            }

            if (count == 0) {
                System.out.println("❌ NO PERMISSIONS FOUND for this employee/date");
            } else {
                System.out.println("✅ Found " + count + " permission records");
            }
        }
        System.out.println("=== END DEBUG ===");
    }

    // Helper method to check if permission is fully approved
    private boolean isFullyApproved(ResultSet rs) throws SQLException {
        return rs.getBoolean("direct_manager_approved") &&
                rs.getBoolean("factory_manager_approved") &&
                rs.getBoolean("hr_approved") &&
                "Approved".equals(rs.getString("status"));
    }
    // Add this method to get approved permissions for a specific date
// Replace your existing method with this enhanced version
    public List<Permission> getApprovedPermissionsForDate(int employeeId, LocalDate date) throws SQLException {
        List<Permission> permissions = new ArrayList<>();

        // First, run debug to see what's in the database
        debugPermissions(employeeId, date);

        String sql = """
        SELECT permission_id, permission_type, hours_requested, reason, status,
               direct_manager_approved, factory_manager_approved, hr_approved
        FROM Permissions 
        WHERE employee_id = ? AND permission_date = ? 
        AND status = 'Approved'
        AND direct_manager_approved = 1
        AND factory_manager_approved = 1  
        AND hr_approved = 1
        AND permission_type IN ('Late Come', 'Early Leave')
        ORDER BY created_date DESC
    """;

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, employeeId);
            stmt.setDate(2, Date.valueOf(date));
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Permission permission = new Permission();
                permission.setPermissionId(rs.getInt("permission_id"));
                permission.setPermissionType(rs.getString("permission_type"));
                permission.setHoursRequested(rs.getDouble("hours_requested"));
                permission.setReason(rs.getString("reason"));
                permission.setStatus(rs.getString("status"));
                permission.setDirectManagerApproved(rs.getBoolean("direct_manager_approved"));
                permission.setFactoryManagerApproved(rs.getBoolean("factory_manager_approved"));
                permission.setHrApproved(rs.getBoolean("hr_approved"));
                permissions.add(permission);
            }
        }

        System.out.println("✅ Returning " + permissions.size() + " approved permissions");
        return permissions;
    }
    public Map<String, Object> getPermissionBalance(int employeeId, LocalDate date) throws SQLException {
        Map<String, Object> result = new HashMap<>();
        String currentMonth = date.format(DateTimeFormatter.ofPattern("yyyy-MM"));

        String sql = """
        SELECT 
            COALESCE(SUM(hours_requested), 0) as used_hours,
            2.0 - COALESCE(SUM(hours_requested), 0) as remaining_hours
        FROM Permissions 
        WHERE employee_id = ? 
        AND FORMAT(permission_date, 'yyyy-MM') = ?
        AND status = 'Approved'
        AND permission_type IN ('Late Come', 'Early Leave')
    """;

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, employeeId);
            stmt.setString(2, currentMonth);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                result.put("usedHours", rs.getDouble("used_hours"));
                result.put("remainingHours", rs.getDouble("remaining_hours"));
            } else {
                result.put("usedHours", 0.0);
                result.put("remainingHours", 2.0);
            }
        }
        return result;
    }
    // Export to Excel
    public File exportToExcel(List<AttendanceRecord> records) throws Exception {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Attendance");

        String[] headers = {"Employee", "Date", "Check-In", "Check-Out", "Status", "Overtime Hours", "Overtime Money"};
        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) headerRow.createCell(i).setCellValue(headers[i]);

        int rowNum = 1;
        for (AttendanceRecord record : records) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(record.getEmployeeName());
            row.createCell(1).setCellValue(record.getDate() != null ? record.getDate().toString() : "");
            row.createCell(2).setCellValue(record.getCheckIn() != null ? record.getCheckIn().toString() : "");
            row.createCell(3).setCellValue(record.getCheckOut() != null ? record.getCheckOut().toString() : "");
            row.createCell(4).setCellValue(record.getStatus());
            row.createCell(5).setCellValue(record.getOvertimeHours());
            row.createCell(6).setCellValue(record.getOvertimeMoney());
        }

        for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);

        File file = new File("attendance_export.xlsx");
        try (FileOutputStream fos = new FileOutputStream(file)) {
            workbook.write(fos);
        }
        workbook.close();

        return file;
    }
}
