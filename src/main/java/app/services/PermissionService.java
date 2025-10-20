package app.services;

import app.db.DatabaseConnection;
import app.models.Permission;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PermissionService {

    // ✅ Add new permission
    public void addPermission(Permission permission) throws SQLException {
        String sql = "INSERT INTO Permissions (employee_id, permission_date, permission_type, start_time, end_time, hours_requested, reason, additional_info, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'Pending')";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, permission.getEmployeeId());
            stmt.setDate(2, permission.getPermissionDate());
            stmt.setString(3, permission.getPermissionType());
            stmt.setTime(4, permission.getStartTime());
            stmt.setTime(5, permission.getEndTime());
            stmt.setDouble(6, permission.getHoursRequested());
            stmt.setString(7, permission.getReason());

            // ◀️ NEW: Handle additional_info for ShiftSwap
            if (permission.getPermissionType().equals("ShiftSwap") && permission.getAdditionalInfo() != null) {
                stmt.setString(8, permission.getAdditionalInfo());
            } else {
                stmt.setNull(8, Types.NVARCHAR);
            }

            stmt.executeUpdate();
        }
    }

    // ✅ Search permissions by employee name or ID
    public List<Permission> searchPermissions(String searchText) throws SQLException {
        List<Permission> permissions = new ArrayList<>();
        String sql = """
            SELECT p.*, e.name AS employee_name, s.shift_name AS requested_shift_name
            FROM Permissions p
            JOIN Employees e ON p.employee_id = e.employee_id
            LEFT JOIN Shifts s ON p.additional_info = CAST(s.shift_id AS NVARCHAR) AND p.permission_type = 'ShiftSwap'
            WHERE e.name LIKE ? OR CAST(e.employee_id AS NVARCHAR) LIKE ?
            ORDER BY p.created_date DESC
        """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, "%" + searchText + "%");
            stmt.setString(2, "%" + searchText + "%");
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Permission p = new Permission();
                p.setPermissionId(rs.getInt("permission_id"));
                p.setEmployeeId(rs.getInt("employee_id"));
                p.setEmployeeName(rs.getString("employee_name"));
                p.setPermissionDate(rs.getDate("permission_date"));
                p.setPermissionType(rs.getString("permission_type"));
                p.setStartTime(rs.getTime("start_time"));
                p.setEndTime(rs.getTime("end_time"));
                p.setHoursRequested(rs.getDouble("hours_requested"));
                p.setReason(rs.getString("reason"));
                p.setDirectManagerApproved(rs.getBoolean("direct_manager_approved"));
                p.setFactoryManagerApproved(rs.getBoolean("factory_manager_approved"));
                p.setHrApproved(rs.getBoolean("hr_approved"));
                p.setStatus(rs.getString("status"));
                p.setCreatedDate(rs.getTimestamp("created_date"));
                p.setAdditionalInfo(rs.getString("additional_info")); // ◀️ NEW

                // ◀️ NEW: If ShiftSwap, enhance reason to show shift name
                if ("ShiftSwap".equals(p.getPermissionType()) && rs.getString("requested_shift_name") != null) {
                    String enhancedReason = p.getReason() + " [Shift: " + rs.getString("requested_shift_name") + "]";
                    p.setReason(enhancedReason);
                }

                permissions.add(p);
            }
        }
        return permissions;
    }    // Add to your PermissionService class
    public Map<String, Object> checkPermissionBalance(int employeeId, double hoursRequested) throws SQLException {
        Map<String, Object> result = new HashMap<>();
        String sql = "EXEC sp_CheckPermissionBalance @employee_id = ?, @requested_hours = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, employeeId);
            stmt.setDouble(2, hoursRequested);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                result.put("usedHours", rs.getDouble("used_hours"));
                result.put("remainingHours", rs.getDouble("remaining_hours"));
                result.put("potentialDeduction", rs.getDouble("potential_deduction"));
                result.put("statusMessage", rs.getString("status_message"));
            }
        }
        return result;
    }
    public List<Map<String, Object>> getAvailableShifts() throws SQLException {
        List<Map<String, Object>> shifts = new ArrayList<>();
        String sql = "SELECT shift_id, shift_name, start_time, end_time FROM Shifts ORDER BY shift_id";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Map<String, Object> shift = new HashMap<>();
                shift.put("shiftId", rs.getInt("shift_id"));
                shift.put("shiftName", rs.getString("shift_name"));
                shift.put("startTime", rs.getTime("start_time"));
                shift.put("endTime", rs.getTime("end_time"));
                shifts.add(shift);
            }
        }
        return shifts;
    }
    // ✅ Approve by specific role
    public void approvePermission(int permissionId, String role) throws SQLException {
        String column = switch (role) {
            case "DirectManager" -> "direct_manager_approved";
            case "FactoryManager" -> "factory_manager_approved";
            case "HR" -> "hr_approved";
            default -> throw new IllegalArgumentException("Invalid role: " + role);
        };

        String sql = "UPDATE Permissions SET " + column + " = 1 WHERE permission_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, permissionId);
            stmt.executeUpdate();
        }

        // 🔄 Update status if all approvals done
        updateStatusIfComplete(permissionId);
    }

    private void updateStatusIfComplete(int permissionId) throws SQLException {
        String sql = """
            UPDATE Permissions
            SET status = 
                CASE 
                    WHEN direct_manager_approved = 1 AND factory_manager_approved = 1 AND hr_approved = 1 THEN 'Approved'
                    ELSE status
                END
            WHERE permission_id = ?
        """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, permissionId);
            stmt.executeUpdate();
        }
    }

    // ✅ Reject permission
    public void rejectPermission(int permissionId) throws SQLException {
        String sql = "UPDATE Permissions SET status = 'Rejected' WHERE permission_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, permissionId);
            stmt.executeUpdate();
        }
    }
}
