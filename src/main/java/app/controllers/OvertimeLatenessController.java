package app.controllers;

import app.services.OvertimeLatenessService;
import app.models.OvertimeLatenessRecord;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;
public class OvertimeLatenessController {

    @FXML private TableView<OvertimeLatenessRecord> overtimeTable;
    @FXML private TableColumn<OvertimeLatenessRecord, String> colEmployeeName;
    @FXML private TableColumn<OvertimeLatenessRecord, LocalDate> colDate;
    @FXML private TableColumn<OvertimeLatenessRecord, String> colCheckIn;
    @FXML private TableColumn<OvertimeLatenessRecord, String> colCheckOut;
    @FXML private TableColumn<OvertimeLatenessRecord, Number> colRegularHours;
    @FXML private TableColumn<OvertimeLatenessRecord, Number> colOvertimeHours;
    @FXML private TableColumn<OvertimeLatenessRecord, Number> colLatenessMinutes;
    @FXML private TableColumn<OvertimeLatenessRecord, Number> colLatenessDeduction;
    @FXML private TableColumn<OvertimeLatenessRecord, Number> colEarlyLeaveMinutes;
    @FXML private TableColumn<OvertimeLatenessRecord, Number> colEarlyLeaveDeduction;
    @FXML private TableColumn<OvertimeLatenessRecord, Number> colAbsentDeduction;
    @FXML private TableColumn<OvertimeLatenessRecord, Number> colOvertimePay;
    @FXML private TableColumn<OvertimeLatenessRecord, String> colProcessed;
    @FXML private TableColumn<OvertimeLatenessRecord, Number> colFridayPay;

    @FXML private ComboBox<String> employeeNameComboBox;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private Button searchBtn;

    // Summary labels
    @FXML private Label totalRecordsLabel;
    @FXML private Label totalOvertimeHoursLabel;
    @FXML private Label totalOvertimePayLabel;
    @FXML private Label totalLatenessMinutesLabel;
    @FXML private Label totalLatenessDeductionLabel;
    @FXML private Label totalEarlyLeaveMinutesLabel;
    @FXML private Label totalEarlyLeaveDeductionLabel;
    @FXML private Label totalAbsentDeductionLabel;
    @FXML private Label totalFridayPayLabel;

    private final OvertimeLatenessService overtimeService = new OvertimeLatenessService();
    private ObservableList<String> allEmployeeNames = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupTableColumns();
        setupDefaultDates();
        setupAutocomplete();
        loadEmployeeNames();
    }

    private void setupTableColumns() {
        colEmployeeName.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getEmployeeName()));
        colDate.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue().getDate()));
        colCheckIn.setCellValueFactory(data -> {
            LocalTime checkIn = data.getValue().getCheckIn();
            return new SimpleStringProperty(checkIn != null ? checkIn.toString() : "N/A");
        });
        colCheckOut.setCellValueFactory(data -> {
            LocalTime checkOut = data.getValue().getCheckOut();
            return new SimpleStringProperty(checkOut != null ? checkOut.toString() : "N/A");
        });
        colRegularHours.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getRegularHours()));
        colOvertimeHours.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getOvertimeHours()));
        colLatenessMinutes.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getLatenessMinutes()));
        colLatenessDeduction.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getLatenessDeduction()));
        colLatenessDeduction.setCellFactory(tc -> currencyCell());
        colEarlyLeaveMinutes.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getEarlyLeaveMinutes()));
        colEarlyLeaveDeduction.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getEarlyLeaveDeduction()));
        colEarlyLeaveDeduction.setCellFactory(tc -> currencyCell());
        colAbsentDeduction.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getAbsentDeduction()));
        colAbsentDeduction.setCellFactory(tc -> currencyCell());
        colFridayPay.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getFridayPay()));
        colFridayPay.setCellFactory(tc -> currencyCell());
        colOvertimePay.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getOvertimePay()));
        colOvertimePay.setCellFactory(tc -> currencyCell());
        colProcessed.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().isProcessed() ? "Yes" : "No"));
    }

    private TableCell<OvertimeLatenessRecord, Number> currencyCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.format("%.2f", item.doubleValue()));
            }
        };
    }

    private void setupDefaultDates() {
        LocalDate now = LocalDate.now();
        startDatePicker.setValue(now.withDayOfMonth(1));
        endDatePicker.setValue(now.withDayOfMonth(now.lengthOfMonth()));
    }

    private void setupAutocomplete() {
        employeeNameComboBox.getEditor().textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue == null || newValue.isEmpty()) {
                employeeNameComboBox.setItems(allEmployeeNames);
            } else {
                ObservableList<String> filteredNames = allEmployeeNames.stream()
                        .filter(name -> name.toLowerCase().contains(newValue.toLowerCase()))
                        .collect(Collectors.toCollection(FXCollections::observableArrayList));
                employeeNameComboBox.setItems(filteredNames);
            }
        });

        employeeNameComboBox.getEditor().textProperty().addListener((obs, oldText, newText) -> {
            if (newText != null && !newText.isEmpty()) {
                employeeNameComboBox.show();
            }
        });
    }

    private void loadEmployeeNames() {
        try {
            List<String> employeeNames = overtimeService.getAllEmployeeNames();
            allEmployeeNames.setAll(employeeNames);
            employeeNameComboBox.setItems(allEmployeeNames);
        } catch (Exception e) {
            showAlert("Error", "Failed to load employee names: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void onSearch() {
        try {
            String name = employeeNameComboBox.getEditor().getText();
            LocalDate startLocalDate = startDatePicker.getValue();
            LocalDate endLocalDate = endDatePicker.getValue();

            if (startLocalDate == null || endLocalDate == null) {
                showAlert("Error", "Please select both start and end dates.");
                return;
            }

            Date start = Date.valueOf(startLocalDate);
            Date end = Date.valueOf(endLocalDate);

            List<OvertimeLatenessRecord> list = overtimeService.getOvertimeLatenessRecords(name, start, end);
            ObservableList<OvertimeLatenessRecord> data = FXCollections.observableArrayList(list);
            overtimeTable.setItems(data);

            if (!list.isEmpty()) {
                updateSummaryStatistics(list);
            } else {
                clearSummaryStatistics();
                showAlert("Info", "No overtime/lateness records found for the given criteria.");
            }

        } catch (Exception e) {
            showAlert("Error", "Failed to search overtime/lateness records: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void updateSummaryStatistics(List<OvertimeLatenessRecord> records) {
        double totalOvertimeHours = 0;
        double totalOvertimePay = 0;
        double totalFridayPay = 0;
        int totalLatenessMinutes = 0;
        double totalLatenessDeduction = 0;
        int totalEarlyLeaveMinutes = 0;
        double totalEarlyLeaveDeduction = 0;
        double totalAbsentDeduction = 0;

        for (OvertimeLatenessRecord record : records) {
            totalOvertimeHours += record.getOvertimeHours();
            totalOvertimePay += record.getOvertimePay();
            totalFridayPay += record.getFridayPay();
            totalLatenessMinutes += record.getLatenessMinutes();
            totalLatenessDeduction += record.getLatenessDeduction();
            totalEarlyLeaveMinutes += record.getEarlyLeaveMinutes();
            totalEarlyLeaveDeduction += record.getEarlyLeaveDeduction();
            totalAbsentDeduction += record.getAbsentDeduction();
        }

        totalRecordsLabel.setText(String.valueOf(records.size()));
        totalOvertimeHoursLabel.setText(String.format("%.2f hours", totalOvertimeHours));
        totalOvertimePayLabel.setText(String.format("%.2f", totalOvertimePay));
        totalFridayPayLabel.setText(String.format("%.2f", totalFridayPay));
        totalLatenessMinutesLabel.setText(String.format("%d min", totalLatenessMinutes));
        totalLatenessDeductionLabel.setText(String.format("%.2f", totalLatenessDeduction));
        totalEarlyLeaveMinutesLabel.setText(String.format("%d min", totalEarlyLeaveMinutes));
        totalEarlyLeaveDeductionLabel.setText(String.format("%.2f", totalEarlyLeaveDeduction));
        totalAbsentDeductionLabel.setText(String.format("%.2f", totalAbsentDeduction));
    }

    private void clearSummaryStatistics() {
        totalRecordsLabel.setText("0");
        totalOvertimeHoursLabel.setText("0 hours");
        totalOvertimePayLabel.setText("0.00");
        totalFridayPayLabel.setText("0.00");
        totalLatenessMinutesLabel.setText("0 min");
        totalLatenessDeductionLabel.setText("0.00");
        totalEarlyLeaveMinutesLabel.setText("0 min");
        totalEarlyLeaveDeductionLabel.setText("0.00");
        totalAbsentDeductionLabel.setText("0.00");
    }

    @FXML
    private void onClear() {
        employeeNameComboBox.getSelectionModel().clearSelection();
        employeeNameComboBox.getEditor().clear();
        setupDefaultDates();
        overtimeTable.getItems().clear();
        clearSummaryStatistics();
        employeeNameComboBox.setItems(allEmployeeNames);
    }

    @FXML
    private void onExport() {
        List<OvertimeLatenessRecord> records = overtimeTable.getItems();
        if (records.isEmpty()) {
            showAlert("Info", "No records to export.");
            return;
        }

        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Overtime & Lateness");

        // Header row
        Row header = sheet.createRow(0);
        String[] headers = {"Employee Name", "Date", "Check-In", "Check-Out", "Regular Hours",
                "Overtime Hours", "Lateness Minutes", "Lateness Deduction", "Early Leave Minutes",
                "Early Leave Deduction", "Absent Deduction", "Overtime Pay", "Friday Pay", "Processed"};

        for (int i = 0; i < headers.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(headers[i]);
            CellStyle style = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            style.setFont(font);
            cell.setCellStyle(style);
        }

        // Data rows
        int rowNum = 1;
        for (OvertimeLatenessRecord record : records) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(record.getEmployeeName());
            row.createCell(1).setCellValue(record.getDate().toString());
            row.createCell(2).setCellValue(record.getCheckIn() != null ? record.getCheckIn().toString() : "N/A");
            row.createCell(3).setCellValue(record.getCheckOut() != null ? record.getCheckOut().toString() : "N/A");
            row.createCell(4).setCellValue(record.getRegularHours());
            row.createCell(5).setCellValue(record.getOvertimeHours());
            row.createCell(6).setCellValue(record.getLatenessMinutes());
            row.createCell(7).setCellValue(record.getLatenessDeduction());
            row.createCell(8).setCellValue(record.getEarlyLeaveMinutes());
            row.createCell(9).setCellValue(record.getEarlyLeaveDeduction());
            row.createCell(10).setCellValue(record.getAbsentDeduction());
            row.createCell(11).setCellValue(record.getOvertimePay());
            row.createCell(12).setCellValue(record.getFridayPay());
            row.createCell(13).setCellValue(record.isProcessed() ? "Yes" : "No");
        }

        // Autosize columns
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }

        // Prepare default file name based on employee
        String employeeName = employeeNameComboBox.getEditor().getText();
        if (employeeName == null || employeeName.isEmpty()) {
            employeeName = "AllEmployees";
        }
        String defaultFileName = employeeName.replaceAll("[^a-zA-Z0-9]", "_") + "_OvertimeLateness.xlsx";

        // Save dialog
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Excel File");
        fileChooser.setInitialFileName(defaultFileName);
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Files", "*.xlsx"));
        File file = fileChooser.showSaveDialog(overtimeTable.getScene().getWindow());
        if (file != null) {
            try (FileOutputStream fos = new FileOutputStream(file)) {
                workbook.write(fos);
                workbook.close();
                showAlert("Success", "Exported successfully to " + file.getAbsolutePath());
            } catch (IOException e) {
                e.printStackTrace();
                showAlert("Error", "Failed to export: " + e.getMessage());
            }
        }
    }


    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setTitle(title);
        alert.show();
    }
}
