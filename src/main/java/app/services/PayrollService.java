package app.services;

import app.db.DatabaseConnection;
import app.models.OvertimeDetail;
import app.models.PayrollRecord;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileOutputStream;
import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class PayrollService {

    public List<PayrollRecord> calculatePayrollFromAttendance(String name, Date start, Date end) throws SQLException {
        String sql = "SELECT " +
                "e.name AS employee_name, " +
                "p.payroll_month AS month, " +
                "p.total_salary AS salary, " +
                "p.bonus_days, p.bonus_money, " +
                "p.overtime_hours, p.overtime_money, " +
                "p.lateness_days, p.lateness_deduction, " +
                "p.absent_days, p.absent_deduction, " +
                "p.early_leave_days, p.early_leave_deduction, " +
                "p.total_deductions, p.net_salary, " +
                "p.permission_hours_used, p.permission_excess_hours, p.permission_deduction_money, " +
                "p.friday_pay " +
                "FROM Payroll p " +
                "INNER JOIN Employees e ON p.employee_id = e.employee_id " +
                "WHERE e.name LIKE ? AND p.payroll_month BETWEEN ? AND ? " +
                "ORDER BY p.payroll_month, e.name";

        List<PayrollRecord> records = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            String startMonth = start.toLocalDate().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            String endMonth = end.toLocalDate().format(DateTimeFormatter.ofPattern("yyyy-MM"));

            ps.setString(1, "%" + name + "%");
            ps.setString(2, startMonth);
            ps.setString(3, endMonth);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PayrollRecord record = new PayrollRecord(
                            rs.getString("employee_name"),
                            rs.getString("month"),
                            rs.getDouble("salary"),
                            rs.getInt("bonus_days"),
                            rs.getDouble("bonus_money"),
                            rs.getInt("overtime_hours"),
                            rs.getDouble("overtime_money"),
                            rs.getInt("lateness_days"),
                            rs.getDouble("lateness_deduction"),
                            rs.getInt("absent_days"),
                            rs.getDouble("absent_deduction"),
                            rs.getInt("early_leave_days"),
                            rs.getDouble("early_leave_deduction"),
                            rs.getDouble("total_deductions"),
                            rs.getDouble("net_salary"),
                            rs.getDouble("permission_hours_used"),
                            rs.getDouble("permission_excess_hours"),
                            rs.getDouble("permission_deduction_money"),
                            rs.getDouble("friday_pay")
                    );

                    // استخدم نفس الـ connection لجلب تفاصيل الأوفرتايم
                    List<OvertimeDetail> overtimeDetails = getOvertimeDetails(conn,
                            rs.getString("employee_name"),
                            rs.getString("month"));
                    record.setOvertimeDetails(overtimeDetails);

                    records.add(record);
                }
            }
        }
        return records;
    }

    private List<OvertimeDetail> getOvertimeDetails(Connection conn, String employeeName, String month) throws SQLException {
        String sql = "SELECT o.date, o.overtime_hours, o.overtime_pay, o.friday_pay, " +
                "CASE WHEN o.friday_pay > 0 THEN 'Friday Double' ELSE 'Normal Overtime' END AS overtime_type " +
                "FROM OvertimeLateness o " +
                "INNER JOIN Employees e ON o.employee_id = e.employee_id " +
                "WHERE e.name = ? AND FORMAT(o.date, 'yyyy-MM') = ? " +
                "AND (o.overtime_pay > 0 OR o.friday_pay > 0) " +
                "ORDER BY o.date";

        List<OvertimeDetail> details = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, employeeName);
            ps.setString(2, month);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    double pay = rs.getDouble("friday_pay");
                    double hours = rs.getDouble("overtime_hours");
                    String type = rs.getString("overtime_type");

                    if (pay == 0) {
                        pay = rs.getDouble("overtime_pay");
                        type = "Normal Overtime";
                    }

                    if (pay > 0) {
                        double rate = type.equals("Friday Double") ? 2.0 : 1.5;
                        OvertimeDetail detail = new OvertimeDetail(
                                rs.getDate("date").toString(),
                                type,
                                hours,
                                rate,
                                pay
                        );
                        details.add(detail);
                    }
                }
            }
        }
        return details;
    }

    public List<String> getAllEmployeeNames() throws SQLException {
        String sql = "SELECT DISTINCT name FROM Employees ORDER BY name";
        List<String> names = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                names.add(rs.getString("name"));
            }
        }
        return names;
    }

    public List<String> getAvailableMonths() throws SQLException {
        String sql = "SELECT DISTINCT payroll_month FROM Payroll ORDER BY payroll_month DESC";
        List<String> months = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                months.add(rs.getString("payroll_month"));
            }
        }
        return months;
    }

    public void verifyPayrollCalculations(String name, String month) throws SQLException {
        String sql = "SELECT COUNT(*) as count FROM Payroll p " +
                "INNER JOIN Employees e ON p.employee_id = e.employee_id " +
                "WHERE e.name LIKE ? AND p.payroll_month = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, "%" + name + "%");
            ps.setString(2, month);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int count = rs.getInt("count");
                    System.out.println("Payroll records found for " + name + " in " + month + ": " + count);
                }
            }
        }
    }

    public void debugPayrollQuery(String name, Date start, Date end) throws SQLException {
        String startMonth = start.toLocalDate().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        String endMonth = end.toLocalDate().format(DateTimeFormatter.ofPattern("yyyy-MM"));

        System.out.println("=== Payroll Query Debug ===");
        System.out.println("Name: " + name);
        System.out.println("Start Month: " + startMonth);
        System.out.println("End Month: " + endMonth);

        String sql = "SELECT e.name, p.payroll_month, p.net_salary " +
                "FROM Payroll p " +
                "INNER JOIN Employees e ON p.employee_id = e.employee_id " +
                "WHERE e.name LIKE ? AND p.payroll_month BETWEEN ? AND ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, "%" + name + "%");
            ps.setString(2, startMonth);
            ps.setString(3, endMonth);

            try (ResultSet rs = ps.executeQuery()) {
                int count = 0;
                while (rs.next()) {
                    count++;
                    System.out.println("Record " + count + ": " +
                            rs.getString("name") + " - " +
                            rs.getString("payroll_month") + " - " +
                            rs.getDouble("net_salary"));
                }
                System.out.println("Total records: " + count);
            }
        }
    }

    public void exportPayrollToExcel(List<PayrollRecord> data, String filePath) throws Exception {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Payroll Report");

            // Header style
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);

            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            // Data style
            CellStyle dataStyle = workbook.createCellStyle();
            dataStyle.setBorderBottom(BorderStyle.THIN);
            dataStyle.setBorderTop(BorderStyle.THIN);
            dataStyle.setBorderLeft(BorderStyle.THIN);
            dataStyle.setBorderRight(BorderStyle.THIN);

            String[] headers = {
                    "Employee Name", "Month", "Base Salary",
                    "Bonus Days", "Bonus Money",
                    "Overtime Hours", "Overtime Money", "Friday Pay",
                    "Lateness Days", "Lateness Deduction",
                    "Absent Days", "Absent Deduction",
                    "Early Leave Days", "Early Leave Deduction",
                    "Permission Hours Used", "Permission Excess Hours", "Permission Deduction",
                    "Total Deductions", "Net Salary"
            };

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowNum = 1;
            for (PayrollRecord record : data) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(record.getEmployeeName());
                row.createCell(1).setCellValue(record.getMonth());
                row.createCell(2).setCellValue(record.getSalary());
                row.createCell(3).setCellValue(record.getBonusDays());
                row.createCell(4).setCellValue(record.getBonusMoney());
                row.createCell(5).setCellValue(record.getOvertimeHours());
                row.createCell(6).setCellValue(record.getOvertimeMoney());
                row.createCell(7).setCellValue(record.getFridayPay());
                row.createCell(8).setCellValue(record.getLatenessDays());
                row.createCell(9).setCellValue(record.getLatenessMoney());
                row.createCell(10).setCellValue(record.getAbsentDays());
                row.createCell(11).setCellValue(record.getAbsentMoney());
                row.createCell(12).setCellValue(record.getEarlyLeaveDays());
                row.createCell(13).setCellValue(record.getEarlyLeaveDeduction());
                row.createCell(14).setCellValue(record.getPermissionHoursUsed());
                row.createCell(15).setCellValue(record.getPermissionExcessHours());
                row.createCell(16).setCellValue(record.getPermissionDeductionMoney());
                row.createCell(17).setCellValue(record.getDeductions());
                row.createCell(18).setCellValue(record.getTotalSalary());

                for (int i = 0; i < headers.length; i++) {
                    row.getCell(i).setCellStyle(dataStyle);
                }
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            try (FileOutputStream fileOut = new FileOutputStream(filePath)) {
                workbook.write(fileOut);
            }
        }
    }
}
