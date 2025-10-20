package app.services;

import app.db.DatabaseConnection;
import app.models.Department;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.sql.*;

public class DepartmentService {

    // Get all departments
    public ObservableList<Department> getAllDepartments() {
        ObservableList<Department> list = FXCollections.observableArrayList();
        String sql = "SELECT department_id, department_name FROM Departments ORDER BY department_id";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Department(
                        rs.getInt("department_id"),
                        rs.getString("department_name")
                ));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    // Add department (only name)
    public void addDepartment(Department d) {
        String sql = "INSERT INTO Departments (department_name, description) VALUES (?, ?)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, d.getDepartmentName());
            ps.setNull(2, Types.NVARCHAR);  // ✅ proper SQL NULL
            ps.executeUpdate();
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }


    // Update department
    public void updateDepartment(Department d) {
        String sql = "UPDATE Departments SET department_name=? WHERE department_id=?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, d.getDepartmentName());
            ps.setInt(2, d.getDepartmentId());
            ps.executeUpdate();
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    // Delete department
    public void deleteDepartment(int id) {
        String sql = "DELETE FROM Departments WHERE department_id=?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }
}
