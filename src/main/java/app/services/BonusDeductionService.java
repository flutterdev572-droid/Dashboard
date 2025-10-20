package app.services;

import app.db.DatabaseConnection;
import app.models.BonusDeductionRecord;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class BonusDeductionService {

    // ✅ التحقق من وجود عطلة (الجمعة)
    public boolean isHoliday(LocalDate from, LocalDate to) {
        LocalDate current = from;
        while (!current.isAfter(to)) {
            if (current.getDayOfWeek().getValue() == 5) { // 5 = Friday
                return true;
            }
            current = current.plusDays(1);
        }
        return false;
    }

    // ✅ جلب أسماء كل الموظفين
    public List<String> getAllEmployeeNames() throws SQLException {
        List<String> names = new ArrayList<>();
        String sql = "SELECT name FROM Employees ORDER BY name";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                names.add(rs.getString("name"));
            }
        }
        return names;
    }

    // ✅ تطبيق خصم أو بونص
    public void applyAdjustment(String employeeName, LocalDate from, LocalDate to,
                                String type, int quantity, String status) throws SQLException {

        if (isHoliday(from, to)) {
            throw new SQLException("Invalid holiday in selected period!");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            // 1️⃣ جلب بيانات الموظف
            String empSql = "SELECT employee_id, salary FROM Employees WHERE LOWER(name) = LOWER(?)";
            int empId;
            double salary;
            try (PreparedStatement stmt = conn.prepareStatement(empSql)) {
                stmt.setString(1, employeeName);
                ResultSet rs = stmt.executeQuery();
                if (!rs.next()) throw new SQLException("Employee not found");
                empId = rs.getInt("employee_id");
                salary = rs.getDouble("salary");
            }

            // 2️⃣ حساب القيمة
            double dayPay = salary / 30.0;
            double hourPay = dayPay / 8.0;
            double value = type.equalsIgnoreCase("Day") ? (dayPay * quantity) : (hourPay * quantity);

            // 3️⃣ إدخال السجل في BonusDeductions
            String insertSql = """
                INSERT INTO BonusDeductions
                    (employee_id, type, value, days, status, from_date, to_date)
                VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
            try (PreparedStatement stmt = conn.prepareStatement(insertSql)) {
                stmt.setInt(1, empId);
                stmt.setString(2, type);
                stmt.setDouble(3, value);
                stmt.setInt(4, quantity);
                stmt.setString(5, status);
                stmt.setDate(6, Date.valueOf(from));
                stmt.setDate(7, Date.valueOf(to));
                stmt.executeUpdate();
            }

            // 4️⃣ تحديث جدول Payroll
            String month = from.toString().substring(0, 7); // YYYY-MM

            String mergeSql = """
                MERGE INTO Payroll AS target
                USING (SELECT ? AS employee_id, ? AS payroll_month) AS source
                ON target.employee_id = source.employee_id AND target.payroll_month = source.payroll_month
                WHEN MATCHED THEN
                    UPDATE SET 
                        bonus_days = bonus_days + CASE WHEN ? = 'Bonus' AND ? = 'Day' THEN ? ELSE 0 END,
                        bonus_money = bonus_money + CASE WHEN ? = 'Bonus' THEN ? ELSE 0 END,
                        deduction_days = deduction_days + CASE WHEN ? = 'Deduction' AND ? = 'Day' THEN ? ELSE 0 END,
                        deduction_money = deduction_money + CASE WHEN ? = 'Deduction' THEN ? ELSE 0 END,
                        total_salary = total_salary 
                                       + CASE WHEN ? = 'Bonus' THEN ? ELSE 0 END
                                       - CASE WHEN ? = 'Deduction' THEN ? ELSE 0 END
                WHEN NOT MATCHED THEN
                    INSERT (employee_id, payroll_month, bonus_days, bonus_money, deduction_days, deduction_money, total_salary)
                    VALUES (
                        ?, ?, 
                        CASE WHEN ? = 'Bonus' AND ? = 'Day' THEN ? ELSE 0 END,
                        CASE WHEN ? = 'Bonus' THEN ? ELSE 0 END,
                        CASE WHEN ? = 'Deduction' AND ? = 'Day' THEN ? ELSE 0 END,
                        CASE WHEN ? = 'Deduction' THEN ? ELSE 0 END,
                        (SELECT e.salary FROM Employees e WHERE e.employee_id = ?) 
                        + CASE WHEN ? = 'Bonus' THEN ? ELSE 0 END
                        - CASE WHEN ? = 'Deduction' THEN ? ELSE 0 END
                    );
            """;

            try (PreparedStatement stmt = conn.prepareStatement(mergeSql)) {
                int i = 1;

                // USING
                stmt.setInt(i++, empId);
                stmt.setString(i++, month);

                // MATCHED
                stmt.setString(i++, status);
                stmt.setString(i++, type);
                stmt.setInt(i++, quantity);

                stmt.setString(i++, status);
                stmt.setDouble(i++, value);

                stmt.setString(i++, status);
                stmt.setString(i++, type);
                stmt.setInt(i++, quantity);

                stmt.setString(i++, status);
                stmt.setDouble(i++, value);

                stmt.setString(i++, status);
                stmt.setDouble(i++, value);
                stmt.setString(i++, status);
                stmt.setDouble(i++, value);

                // NOT MATCHED
                stmt.setInt(i++, empId);
                stmt.setString(i++, month);

                stmt.setString(i++, status);
                stmt.setString(i++, type);
                stmt.setInt(i++, quantity);

                stmt.setString(i++, status);
                stmt.setDouble(i++, value);

                stmt.setString(i++, status);
                stmt.setString(i++, type);
                stmt.setInt(i++, quantity);

                stmt.setString(i++, status);
                stmt.setDouble(i++, value);

                stmt.setInt(i++, empId);
                stmt.setString(i++, status);
                stmt.setDouble(i++, value);
                stmt.setString(i++, status);
                stmt.setDouble(i++, value);

                stmt.executeUpdate();
            }

            conn.commit();

        } catch (Exception e) {
            throw new SQLException("Error applying adjustment: " + e.getMessage(), e);
        }
    }

    // ✅ عرض السجلّات من BonusDeductions
    public List<BonusDeductionRecord> getAdjustments(String employeeName) throws SQLException {
        List<BonusDeductionRecord> list = new ArrayList<>();
        String sql = """
            SELECT e.name, b.type, b.value, b.status, b.from_date, b.to_date, b.days
            FROM BonusDeductions b
            JOIN Employees e ON b.employee_id = e.employee_id
            WHERE LOWER(e.name) = LOWER(?)
            ORDER BY b.from_date DESC
        """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, employeeName);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                list.add(new BonusDeductionRecord(
                        rs.getString("name"),
                        rs.getString("type"),
                        rs.getDouble("value"),
                        rs.getString("status"),
                        rs.getDate("from_date").toLocalDate(),
                        rs.getDate("to_date").toLocalDate(),
                        rs.getInt("days")
                ));
            }
        }
        return list;
    }
}
