package app.services;

import app.db.DatabaseConnection;
import app.models.VacationRequest;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class VacationService {
    private Connection getConnection() throws SQLException {
        // Your database connection method
        return DatabaseConnection.getConnection();
    }

    public List<VacationRequest> getAllVacationRequests() {
        List<VacationRequest> requests = new ArrayList<>();
        String sql = "SELECT vr.*, e.name as employee_name " +
                "FROM VacationRequests vr " +
                "LEFT JOIN Employees e ON vr.employee_id = e.employee_id " +
                "ORDER BY vr.created_date DESC";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                VacationRequest request = mapResultSetToVacationRequest(rs);
                requests.add(request);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return requests;
    }

    public List<VacationRequest> getVacationRequestsByEmployee(int employeeId) {
        List<VacationRequest> requests = new ArrayList<>();
        String sql = "SELECT vr.*, e.name as employee_name " +
                "FROM VacationRequests vr " +
                "LEFT JOIN Employees e ON vr.employee_id = e.employee_id " +
                "WHERE vr.employee_id = ? " +
                "ORDER BY vr.created_date DESC";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, employeeId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                VacationRequest request = mapResultSetToVacationRequest(rs);
                requests.add(request);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return requests;
    }

    public List<VacationRequest> searchVacationRequests(String employeeName) {
        List<VacationRequest> requests = new ArrayList<>();
        String sql = "SELECT vr.*, e.name as employee_name " +
                "FROM VacationRequests vr " +
                "LEFT JOIN Employees e ON vr.employee_id = e.employee_id " +
                "WHERE e.name LIKE ? " +
                "ORDER BY vr.created_date DESC";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, "%" + employeeName + "%");
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                VacationRequest request = mapResultSetToVacationRequest(rs);
                requests.add(request);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return requests;
    }

    public void saveVacationRequest(VacationRequest request) throws SQLException {
        String sql = "INSERT INTO VacationRequests (employee_id, vacation_type, start_date, end_date, " +
                "total_days, reason, direct_manager_approved, factory_manager_approved, " +
                "hr_approved, status, created_date, notes) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setInt(1, request.getEmployeeId());
            stmt.setString(2, request.getVacationType());
            stmt.setDate(3, Date.valueOf(request.getStartDate()));
            stmt.setDate(4, Date.valueOf(request.getEndDate()));
            stmt.setInt(5, request.getTotalDays());
            stmt.setString(6, request.getReason());
            stmt.setBoolean(7, request.isDirectManagerApproved());
            stmt.setBoolean(8, request.isFactoryManagerApproved());
            stmt.setBoolean(9, request.isHrApproved());
            stmt.setString(10, request.getStatus());
            stmt.setDate(11, Date.valueOf(request.getCreatedDate()));
            stmt.setString(12, request.getNotes());

            stmt.executeUpdate();

            // Get generated request ID
            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                request.setRequestId(rs.getInt(1));
            }
        }
    }

    public void updateVacationRequest(VacationRequest request) throws SQLException {
        String sql = "UPDATE VacationRequests SET " +
                "direct_manager_approved = ?, factory_manager_approved = ?, " +
                "hr_approved = ?, status = ?, notes = ? " +
                "WHERE request_id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setBoolean(1, request.isDirectManagerApproved());
            stmt.setBoolean(2, request.isFactoryManagerApproved());
            stmt.setBoolean(3, request.isHrApproved());
            stmt.setString(4, request.getStatus());
            stmt.setString(5, request.getNotes());
            stmt.setInt(6, request.getRequestId());

            stmt.executeUpdate();
        }
    }

    public void approveVacationRequest(int requestId, String approverType) throws SQLException {
        String sql = "";
        switch (approverType) {
            case "DIRECT_MANAGER":
                sql = "UPDATE VacationRequests SET direct_manager_approved = 1 WHERE request_id = ?";
                break;
            case "FACTORY_MANAGER":
                sql = "UPDATE VacationRequests SET factory_manager_approved = 1 WHERE request_id = ?";
                break;
            case "HR":
                sql = "UPDATE VacationRequests SET hr_approved = 1, status = 'Approved' " +
                        "WHERE request_id = ? AND direct_manager_approved = 1 AND factory_manager_approved = 1";
                break;
        }

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, requestId);
            stmt.executeUpdate();
        }
    }

    public void rejectVacationRequest(int requestId, String notes) throws SQLException {
        String sql = "UPDATE VacationRequests SET status = 'Rejected', notes = ? WHERE request_id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, notes);
            stmt.setInt(2, requestId);
            stmt.executeUpdate();
        }
    }

    public List<String> getEmployeeNames() {
        List<String> names = new ArrayList<>();
        String sql = "SELECT DISTINCT e.name FROM Employees e " +
                "JOIN VacationRequests vr ON e.employee_id = vr.employee_id " +
                "ORDER BY e.name";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                names.add(rs.getString("name"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return names;
    }
    public List<VacationRequest> getVacationRequestsByEmployeeNameForYear(String employeeName, int year) {
        List<VacationRequest> requests = new ArrayList<>();
        String sql = "SELECT vr.*, e.name as employee_name " +
                "FROM VacationRequests vr " +
                "LEFT JOIN Employees e ON vr.employee_id = e.employee_id " +
                "WHERE e.name = ? AND YEAR(vr.start_date) = ? " +
                "ORDER BY vr.start_date ASC";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, employeeName);
            stmt.setInt(2, year);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                VacationRequest request = mapResultSetToVacationRequest(rs);
                requests.add(request);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return requests;
    }


    private VacationRequest mapResultSetToVacationRequest(ResultSet rs) throws SQLException {
        VacationRequest request = new VacationRequest();
        request.setRequestId(rs.getInt("request_id"));
        request.setEmployeeId(rs.getInt("employee_id"));
        request.setEmployeeName(rs.getString("employee_name"));
        request.setVacationType(rs.getString("vacation_type"));
        request.setStartDate(rs.getDate("start_date").toLocalDate());
        request.setEndDate(rs.getDate("end_date").toLocalDate());

        // حساب الأيام بدقة حتى لو total_days في DB غير صحيح
        LocalDate start = request.getStartDate();
        LocalDate end = request.getEndDate();
        int days = (int) java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;
        request.setTotalDays(days);

        request.setReason(rs.getString("reason"));
        request.setDirectManagerApproved(rs.getBoolean("direct_manager_approved"));
        request.setFactoryManagerApproved(rs.getBoolean("factory_manager_approved"));
        request.setHrApproved(rs.getBoolean("hr_approved"));
        request.setStatus(rs.getString("status"));
        request.setCreatedDate(rs.getDate("created_date").toLocalDate());
        request.setNotes(rs.getString("notes"));
        return request;
    }

}