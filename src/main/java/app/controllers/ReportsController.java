package app.controllers;

import app.models.AttendanceRecord;
import app.models.PayrollSummary;
import app.services.EmployeeService;
import app.services.ReportService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;

public class ReportsController {

    @FXML private ComboBox<String> cbEmployee;
    @FXML private DatePicker dpFrom, dpTo;
    @FXML private TableView<AttendanceRecord> tvAttendance;
    @FXML private TableColumn<AttendanceRecord, String> colDate, colStatus, colCheckIn, colCheckOut, colWorkedHours, colRemarks;
    @FXML private Label lblStatus;


    // Payroll labels
    @FXML private Label lblPayrollEmployee, lblPayrollPeriod, lblTotalDays, lblTotalSalary, lblTotalOvertime, lblTotalBonus, lblTotalDeductions;

    private final EmployeeService employeeService = new EmployeeService();
    private final ReportService reportService = new ReportService();

    private ObservableList<AttendanceRecord> attendanceList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupAttendanceTable();
        loadEmployeesIntoCombo();
    }

    private void setupAttendanceTable() {
        colDate.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getDate().toString()));
        colStatus.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getStatus()));
        colCheckIn.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().getCheckIn() == null ? "" : c.getValue().getCheckIn().toString()));
        colCheckOut.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().getCheckOut() == null ? "" : c.getValue().getCheckOut().toString()));
        colWorkedHours.setCellValueFactory(c -> {
            if (c.getValue().getCheckIn() != null && c.getValue().getCheckOut() != null) {
                double hours = java.time.Duration.between(c.getValue().getCheckIn(), c.getValue().getCheckOut()).toMinutes() / 60.0;
                return new javafx.beans.property.SimpleStringProperty(String.format("%.2f", hours));
            } else return new javafx.beans.property.SimpleStringProperty("");
        });
        colRemarks.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getRemarks() == null ? "" : c.getValue().getRemarks()));
        tvAttendance.setItems(attendanceList);
    }

    private void loadEmployeesIntoCombo() {
        try {
            var all = employeeService.getAllEmployees();
            ObservableList<String> names = FXCollections.observableArrayList();
            names.addAll(all.stream().map(e -> e.getEmployeeId() + " - " + e.getName()).toList());
            cbEmployee.setItems(names);
        } catch (SQLException ex) {
            lblStatus.setText("Failed to load employees: " + ex.getMessage());
        }
    }

    private Integer getSelectedEmployeeId() {
        String sel = cbEmployee.getValue();
        if (sel == null || sel.isEmpty()) return null;
        String idPart = sel.split(" - ")[0].trim();
        return Integer.parseInt(idPart);
    }

    @FXML
    private void onSearchAttendance() {
        Integer empId = getSelectedEmployeeId();
        LocalDate from = dpFrom.getValue();
        LocalDate to = dpTo.getValue();

        if (empId == null || from == null || to == null) {
            lblStatus.setText("Please select employee and date range.");
            return;
        }
        if (to.isBefore(from)) {
            lblStatus.setText("Invalid range: 'To' must be equal or after 'From'.");
            return;
        }

        // load attendance
        try {
            List<AttendanceRecord> rows = reportService.getAttendanceForPeriod(empId, from, to);
            attendanceList.setAll(rows);
            lblStatus.setText("Loaded " + rows.size() + " attendance rows.");
        } catch (SQLException ex) {
            lblStatus.setText("Error loading attendance: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    @FXML
    private void onExportAttendance() {
        if (attendanceList.isEmpty()) {
            lblStatus.setText("Nothing to export. Run a search first.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Attendance Excel");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Files", "*.xlsx"));
        chooser.setInitialFileName("attendance.xlsx");
        Window window = cbEmployee.getScene().getWindow();
        File file = chooser.showSaveDialog(window);
        if (file == null) return;

        try {
            String employeeName = cbEmployee.getValue();
            LocalDate from = dpFrom.getValue();
            LocalDate to = dpTo.getValue();
            reportService.exportAttendanceToExcel(List.copyOf(attendanceList), file.getAbsolutePath(), employeeName, from, to);
            lblStatus.setText("Exported to: " + file.getAbsolutePath());
        } catch (Exception ex) {
            lblStatus.setText("Export failed: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    @FXML
    private void onSearchPayroll() {
        Integer empId = getSelectedEmployeeId();
        LocalDate from = dpFrom.getValue();
        LocalDate to = dpTo.getValue();

        if (empId == null || from == null || to == null) {
            lblStatus.setText("Please select employee and date range.");
            return;
        }
        if (to.isBefore(from)) {
            lblStatus.setText("Invalid date range.");
            return;
        }

        // enforce not more than 1 month
        Period p = Period.between(from.withDayOfMonth(1), to.withDayOfMonth(1));
        long days = java.time.temporal.ChronoUnit.DAYS.between(from, to) + 1;
        if (days > 31) {
            lblStatus.setText("HR is not allowed to request more than one month at a time.");
            return;
        }

        try {
            PayrollSummary summary = reportService.computePayrollForPeriod(empId, from, to);
            lblPayrollEmployee.setText(summary.getEmployeeName());
            lblPayrollPeriod.setText(from.toString() + " → " + to.toString());
            lblTotalDays.setText(String.valueOf(summary.getTotalDaysWorked()));
            lblTotalSalary.setText(String.format("%.2f", summary.getBaseSalaryForPeriod()));
            lblTotalOvertime.setText(String.format("%.2f", summary.getTotalOvertimeHours()));
            lblTotalBonus.setText(String.format("%.2f", summary.getTotalBonus()));
            lblTotalDeductions.setText(String.format("%.2f", summary.getTotalDeductions()));
            lblStatus.setText("Payroll computed.");
        } catch (SQLException ex) {
            lblStatus.setText("Payroll error: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    @FXML
    private void onExportPayroll() {
        // Simple export: create a small Excel summary using Apache POI as in ReportService,
        // or re-use the export logic. For brevity we'll reuse ReportService.exportAttendanceToExcel
        // but ideally implement a dedicated payroll export method in ReportService.
        lblStatus.setText("Payroll export not yet implemented - can add a single-click Excel summary.");
    }
}
