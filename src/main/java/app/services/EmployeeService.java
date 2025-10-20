package app.services;

import app.db.DatabaseConnection;
import app.models.Employee;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.*;
import java.util.*;

public class EmployeeService {

    // =============================
    // Password Hashing
    // =============================
    private byte[] hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(password.getBytes());
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Password hashing failed", e);
        }
    }

    // =============================
    // GET ALL EMPLOYEES WITH SHIFT
    // =============================
    public List<Employee> getAllEmployeesWithShift() throws SQLException {
        List<Employee> list = new ArrayList<>();
        String sql = """
            SELECT e.*, s.shift_name 
            FROM Employees e 
            LEFT JOIN Shifts s ON e.shift_id = s.shift_id
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Employee e = new Employee();
                e.setEmployeeId(rs.getInt("employee_id"));
                e.setName(rs.getString("name"));
                e.setEmail(rs.getString("email"));
                e.setPhone(rs.getString("phone"));
                e.setRole(rs.getString("role"));
                e.setHireDate(rs.getDate("hire_date"));
                e.setSalary(rs.getDouble("salary"));
                e.setDepartmentId(rs.getInt("department_id"));
                e.setManagerId(rs.getObject("manager_id") == null ? null : rs.getInt("manager_id"));
                e.setShiftId(rs.getObject("shift_id") == null ? null : rs.getInt("shift_id"));
                e.setShiftTitle(rs.getString("shift_name")); // ✅ fixed
                list.add(e);
            }
        }
        return list;
    }

    // =============================
    // GET ALL EMPLOYEES (BASIC)
    // =============================
    public List<Employee> getAllEmployees() throws SQLException {
        List<Employee> list = new ArrayList<>();
        String sql = "SELECT * FROM Employees";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Employee e = new Employee();
                e.setEmployeeId(rs.getInt("employee_id"));
                e.setName(rs.getString("name"));
                e.setEmail(rs.getString("email"));
                e.setPhone(rs.getString("phone"));
                e.setRole(rs.getString("role"));
                e.setHireDate(rs.getDate("hire_date"));
                e.setSalary(rs.getDouble("salary"));
                e.setDepartmentId(rs.getInt("department_id"));
                e.setManagerId(rs.getObject("manager_id") == null ? null : rs.getInt("manager_id"));
                e.setShiftId(rs.getObject("shift_id") == null ? null : rs.getInt("shift_id"));
                list.add(e);
            }
        }
        return list;
    }

    // =============================
    // ADD EMPLOYEE (INCLUDES SHIFT)
    // =============================
    public void addEmployee(Employee emp) throws SQLException {
        String sql = """
        INSERT INTO Employees 
        (name, email, phone, role, hire_date, salary, department_id, manager_id, shift_id, password_hash)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, emp.getName());

            // ✅ FIX: handle empty or null email to avoid UNIQUE constraint violation
            if (emp.getEmail() == null || emp.getEmail().trim().isEmpty()) {
                ps.setNull(2, Types.NVARCHAR);
            } else {
                ps.setString(2, emp.getEmail().trim());
            }

            // ✅ Optional: handle empty/null phone gracefully too
            if (emp.getPhone() == null || emp.getPhone().trim().isEmpty()) {
                ps.setNull(3, Types.NVARCHAR);
            } else {
                ps.setString(3, emp.getPhone().trim());
            }

            ps.setString(4, emp.getRole());

            // ✅ Handle potential null hire date safely
            if (emp.getHireDate() != null)
                ps.setDate(5, new java.sql.Date(emp.getHireDate().getTime()));
            else
                ps.setNull(5, Types.DATE);

            ps.setDouble(6, emp.getSalary());
            ps.setInt(7, emp.getDepartmentId());

            if (emp.getManagerId() != null && emp.getManagerId() > 0)
                ps.setInt(8, emp.getManagerId());
            else
                ps.setNull(8, Types.INTEGER);

            if (emp.getShiftId() != null && emp.getShiftId() > 0)
                ps.setInt(9, emp.getShiftId());
            else
                ps.setNull(9, Types.INTEGER);

            ps.setBytes(10, hashPassword(emp.getPassword()));
            ps.executeUpdate();
        }
    }


    // =============================
    // UPDATE EMPLOYEE (INCLUDES SHIFT)
    // =============================
    public void updateEmployee(Employee emp) throws SQLException {
        String sql;
        if (emp.getPassword() != null && !emp.getPassword().isEmpty()) {
            sql = """
                UPDATE Employees 
                SET name=?, email=?, phone=?, role=?, hire_date=?, salary=?, 
                    department_id=?, manager_id=?, shift_id=?, password_hash=? 
                WHERE employee_id=?
            """;
        } else {
            sql = """
                UPDATE Employees 
                SET name=?, email=?, phone=?, role=?, hire_date=?, salary=?, 
                    department_id=?, manager_id=?, shift_id=? 
                WHERE employee_id=?
            """;
        }

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            int index = 1;
            ps.setString(index++, emp.getName());
            ps.setString(index++, emp.getEmail());
            ps.setString(index++, emp.getPhone());
            ps.setString(index++, emp.getRole());
            ps.setDate(index++, new java.sql.Date(emp.getHireDate().getTime()));
            ps.setDouble(index++, emp.getSalary());
            ps.setInt(index++, emp.getDepartmentId());

            if (emp.getManagerId() != null && emp.getManagerId() > 0)
                ps.setInt(index++, emp.getManagerId());
            else
                ps.setNull(index++, Types.INTEGER);

            if (emp.getShiftId() != null && emp.getShiftId() > 0)
                ps.setInt(index++, emp.getShiftId());
            else
                ps.setNull(index++, Types.INTEGER);

            if (emp.getPassword() != null && !emp.getPassword().isEmpty()) {
                ps.setBytes(index++, hashPassword(emp.getPassword()));
            }

            ps.setInt(index, emp.getEmployeeId());
            ps.executeUpdate();
        }
    }

    // =============================
    // DELETE EMPLOYEE
    // =============================
    public void deleteEmployee(int id) throws SQLException {
        String sql = "DELETE FROM Employees WHERE employee_id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    // =============================
    // GET SHIFTS
    // =============================
    public Map<Integer, String> getAllShifts() throws SQLException {
        Map<Integer, String> shifts = new HashMap<>();
        String query = "SELECT shift_id, shift_name FROM Shifts";
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                shifts.put(rs.getInt("shift_id"), rs.getString("shift_name"));
            }
        }
        return shifts;
    }

    public String getShiftNameById(int shiftId) throws SQLException {
        String query = "SELECT shift_name FROM Shifts WHERE shift_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setInt(1, shiftId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("shift_name");
        }
        return null;
    }

    // =============================
    // GET DEPARTMENTS
    // =============================
    public Map<Integer, String> getAllDepartments() throws SQLException {
        Map<Integer, String> departments = new HashMap<>();
        String query = "SELECT department_id, department_name FROM Departments";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                departments.put(rs.getInt("department_id"), rs.getString("department_name"));
            }
        }
        return departments;
    }

    // =============================
    // GET MANAGERS
    // =============================
    public Map<Integer, String> getAllManagers() throws SQLException {
        Map<Integer, String> managers = new HashMap<>();
        String query = """
            SELECT employee_id, name FROM Employees
            WHERE role IN ('DepartmentManager', 'FactoryManager', 'CEO')
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                managers.put(rs.getInt("employee_id"), rs.getString("name"));
            }
        }
        return managers;
    }

    // =============================
    // GET NAME BY ID HELPERS
    // =============================
    public String getDepartmentNameById(int departmentId) throws SQLException {
        String query = "SELECT department_name FROM Departments WHERE department_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, departmentId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getString("department_name");
        }
        return null;
    }

    public String getEmployeeNameById(int employeeId) throws SQLException {
        String query = "SELECT name FROM Employees WHERE employee_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setInt(1, employeeId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getString("name");
        }
        return null;
    }

    // =============================
    // ID LOOKUPS
    // =============================
    public Integer getManagerIdByName(String managerName) throws SQLException {
        String query = """
            SELECT employee_id FROM Employees
            WHERE name = ? AND role IN ('DepartmentManager', 'FactoryManager', 'CEO')
        """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, managerName);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt("employee_id");
        }
        return null;
    }

    public Integer getDepartmentIdByName(String departmentName) throws SQLException {
        String query = "SELECT department_id FROM Departments WHERE department_name = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setString(1, departmentName);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt("department_id");
        }
        return null;
    }

    // =============================
    // GET SINGLE EMPLOYEE BY ID
    // =============================
    public Employee getEmployeeById(int employeeId) throws SQLException {
        String sql = """
            SELECT e.*, s.shift_name 
            FROM Employees e 
            LEFT JOIN Shifts s ON e.shift_id = s.shift_id
            WHERE e.employee_id = ?
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, employeeId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                Employee e = new Employee();
                e.setEmployeeId(rs.getInt("employee_id"));
                e.setName(rs.getString("name"));
                e.setEmail(rs.getString("email"));
                e.setPhone(rs.getString("phone"));
                e.setRole(rs.getString("role"));
                e.setHireDate(rs.getDate("hire_date"));
                e.setSalary(rs.getDouble("salary"));
                e.setDepartmentId(rs.getInt("department_id"));
                e.setManagerId(rs.getObject("manager_id") == null ? null : rs.getInt("manager_id"));
                e.setShiftId(rs.getObject("shift_id") == null ? null : rs.getInt("shift_id"));
                e.setShiftTitle(rs.getString("shift_name")); // ✅ fixed
                return e;
            }
        }
        return null;
    }
}
