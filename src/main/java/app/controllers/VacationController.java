package app.controllers;

import app.db.DatabaseConnection;
import app.models.VacationRequest;
import app.services.VacationService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.Cell;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileOutputStream;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class VacationController {

    @FXML
    private TableView<VacationRequest> vacationTable;

    @FXML
    private TableColumn<VacationRequest, String> employeeNameColumn;

    @FXML
    private TableColumn<VacationRequest, String> vacationTypeColumn;

    @FXML
    private TableColumn<VacationRequest, String> startDateColumn;

    @FXML
    private TableColumn<VacationRequest, String> endDateColumn;

    @FXML
    private TableColumn<VacationRequest, String> totalDaysColumn;

    @FXML
    private TableColumn<VacationRequest, String> statusColumn;

    @FXML
    private TableColumn<VacationRequest, String> directManagerColumn;

    @FXML
    private TableColumn<VacationRequest, String> factoryManagerColumn;

    @FXML
    private TableColumn<VacationRequest, String> hrColumn;

    @FXML
    private TextField txtSearchEmployee;

    @FXML
    private Label lblStatus;

    @FXML
    private ComboBox<String> employeeComboBox;
    @FXML
    private ComboBox<String> monthComboBox;


    private final VacationService vacationService = new VacationService();
    private final ObservableList<VacationRequest> vacationRequests = FXCollections.observableArrayList();
    private List<VacationRequest> allVacationRequests;
    private ContextMenu suggestionsPopup = new ContextMenu();

    @FXML
    public void initialize() {
        setupTableColumns();
        loadVacationData();
        setupAutoComplete();
    }

    private void setupTableColumns() {
        employeeNameColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(data.getValue().getEmployeeName()));

        vacationTypeColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(data.getValue().getVacationType()));

        startDateColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(data.getValue().getStartDate().toString()));

        endDateColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(data.getValue().getEndDate().toString()));

        totalDaysColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(String.valueOf(data.getValue().getTotalDays())));

        statusColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(data.getValue().getStatus()));

        // Handle approval columns - show checkmarks if approved, otherwise show status
        directManagerColumn.setCellValueFactory(data -> {
            VacationRequest request = data.getValue();
            if (request.isDirectManagerApproved()) {
                return new javafx.beans.property.SimpleStringProperty("✓");
            } else if ("Direct Manager Approved".equals(request.getStatus()) ||
                    "Factory Manager Approved".equals(request.getStatus()) ||
                    "Approved".equals(request.getStatus())) {
                return new javafx.beans.property.SimpleStringProperty("✓");
            } else {
                return new javafx.beans.property.SimpleStringProperty("✗");
            }
        });

        factoryManagerColumn.setCellValueFactory(data -> {
            VacationRequest request = data.getValue();
            if (request.isFactoryManagerApproved()) {
                return new javafx.beans.property.SimpleStringProperty("✓");
            } else if ("Factory Manager Approved".equals(request.getStatus()) ||
                    "Approved".equals(request.getStatus())) {
                return new javafx.beans.property.SimpleStringProperty("✓");
            } else {
                return new javafx.beans.property.SimpleStringProperty("✗");
            }
        });

        hrColumn.setCellValueFactory(data -> {
            VacationRequest request = data.getValue();
            if (request.isHrApproved()) {
                return new javafx.beans.property.SimpleStringProperty("✓");
            } else if ("Approved".equals(request.getStatus())) {
                return new javafx.beans.property.SimpleStringProperty("✓");
            } else {
                return new javafx.beans.property.SimpleStringProperty("✗");
            }
        });
    }

    private void setupAutoComplete() {
        txtSearchEmployee.textProperty().addListener((obs, oldText, newText) -> {
            if (newText == null || newText.isEmpty()) {
                suggestionsPopup.hide();
                return;
            }

            List<String> matches = vacationService.getEmployeeNames().stream()
                    .filter(name -> name != null && name.toLowerCase().contains(newText.toLowerCase()))
                    .limit(10)
                    .collect(Collectors.toList());

            if (matches.isEmpty()) {
                suggestionsPopup.hide();
            } else {
                List<CustomMenuItem> items = matches.stream().map(name -> {
                    Label label = new Label(name);
                    CustomMenuItem item = new CustomMenuItem(label, true);
                    item.setOnAction(e -> {
                        txtSearchEmployee.setText(name);
                        suggestionsPopup.hide();
                    });
                    return item;
                }).collect(Collectors.toList());

                suggestionsPopup.getItems().setAll(items);
                if (!suggestionsPopup.isShowing()) {
                    suggestionsPopup.show(txtSearchEmployee, javafx.geometry.Side.BOTTOM, 0, 0);
                }
            }
        });

        txtSearchEmployee.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) suggestionsPopup.hide();
        });
    }

    private void loadVacationData() {
        try {
            allVacationRequests = vacationService.getAllVacationRequests();
            vacationRequests.setAll(allVacationRequests);
            vacationTable.setItems(vacationRequests);
            lblStatus.setText("Loaded " + allVacationRequests.size() + " vacation requests");
        } catch (Exception e) {
            showAlert("Error", "Failed to load vacation requests: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    public void handleAddVacationRequest() {
        try {
            Dialog<VacationRequest> dialog = new Dialog<>();
            dialog.setTitle("Add Vacation Request");
            dialog.setHeaderText("Enter vacation request details");

            ButtonType addButtonType = new ButtonType("Add", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(addButtonType, ButtonType.CANCEL);

            GridPane grid = new GridPane();
            grid.setHgap(10);
            grid.setVgap(10);
            grid.setPadding(new javafx.geometry.Insets(20, 150, 10, 10));

            TextField employeeIdField = new TextField();
            employeeIdField.setPromptText("Employee ID");

            TextField employeeNameField = new TextField();
            employeeNameField.setPromptText("Employee Name");

            ComboBox<String> typeComboBox = new ComboBox<>();
            typeComboBox.getItems().addAll("Annual", "Sick", "Urgent", "Personal");
            typeComboBox.setValue("Annual");

            DatePicker startDatePicker = new DatePicker(LocalDate.now());
            DatePicker endDatePicker = new DatePicker(LocalDate.now().plusDays(1));

            TextArea reasonArea = new TextArea();
            reasonArea.setPromptText("Reason for vacation");
            reasonArea.setPrefRowCount(3);

            // Total days display
            Label totalDaysLabel = new Label("2"); // Default: today to tomorrow = 2 days
            totalDaysLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");

            // Setup date listeners
            startDatePicker.valueProperty().addListener((obs, oldDate, newDate) -> {
                updateTotalDays(startDatePicker, endDatePicker, totalDaysLabel);
            });

            endDatePicker.valueProperty().addListener((obs, oldDate, newDate) -> {
                updateTotalDays(startDatePicker, endDatePicker, totalDaysLabel);
            });

            grid.add(new Label("Employee ID:"), 0, 0);
            grid.add(employeeIdField, 1, 0);
            grid.add(new Label("Employee Name:"), 0, 1);
            grid.add(employeeNameField, 1, 1);
            grid.add(new Label("Vacation Type:"), 0, 2);
            grid.add(typeComboBox, 1, 2);
            grid.add(new Label("Start Date:"), 0, 3);
            grid.add(startDatePicker, 1, 3);
            grid.add(new Label("End Date:"), 0, 4);
            grid.add(endDatePicker, 1, 4);
            grid.add(new Label("Total Days:"), 0, 5);
            grid.add(totalDaysLabel, 1, 5);
            grid.add(new Label("Reason:"), 0, 6);
            grid.add(reasonArea, 1, 6);

            // Add info about deduction rules
            Label infoLabel = new Label("Note: First 2 annual vacation days per year are free. Additional days will be deducted from salary.");
            infoLabel.setStyle("-fx-text-fill: #7f8c8d; -fx-font-size: 11px;");
            grid.add(infoLabel, 0, 7, 2, 1);

            dialog.getDialogPane().setContent(grid);

            dialog.setResultConverter(dialogButton -> {
                if (dialogButton == addButtonType) {
                    try {
                        int employeeId = Integer.parseInt(employeeIdField.getText());
                        String employeeName = employeeNameField.getText();
                        String vacationType = typeComboBox.getValue();
                        LocalDate startDate = startDatePicker.getValue();
                        LocalDate endDate = endDatePicker.getValue();
                        String reason = reasonArea.getText();

                        if (employeeName == null || employeeName.trim().isEmpty()) {
                            showAlert("Error", "Please enter employee name");
                            return null;
                        }

                        if (startDate == null || endDate == null) {
                            showAlert("Error", "Please select both start and end dates");
                            return null;
                        }

                        if (endDate.isBefore(startDate)) {
                            showAlert("Error", "End date cannot be before start date");
                            return null;
                        }

                        // Calculate total days (inclusive of both start and end dates)
                        long totalDays = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1;

                        VacationRequest request = new VacationRequest(employeeId, employeeName, vacationType, startDate, endDate, reason);
                        request.setTotalDays((int) totalDays);
                        request.setStatus("Pending");
                        request.setCreatedDate(LocalDate.now());

                        return request;
                    } catch (Exception e) {
                        showAlert("Error", "Invalid input: " + e.getMessage());
                        return null;
                    }
                }
                return null;
            });

            dialog.showAndWait().ifPresent(request -> {
                try {
                    vacationService.saveVacationRequest(request);
                    lblStatus.setText("Vacation request added successfully! Request ID: " + request.getRequestId());
                    loadVacationData();

                    // Show success message with deduction info
                    String deductionInfo = "";
                    if ("Annual".equals(request.getVacationType()) && request.getTotalDays() > 2) {
                        deductionInfo = "\n\n⚠️  Note: This vacation exceeds the 2-day free allowance. " +
                                "Days beyond 2 will be deducted from salary.";
                    }

                    showInfo("Success",
                            "Vacation request added successfully!\n" +
                                    "Request ID: " + request.getRequestId() + "\n" +
                                    "Employee: " + request.getEmployeeName() + "\n" +
                                    "Dates: " + request.getStartDate() + " to " + request.getEndDate() + "\n" +
                                    "Total Days: " + request.getTotalDays() + " (inclusive)" +
                                    deductionInfo);

                } catch (Exception e) {
                    showAlert("Error", "Failed to add vacation request: " + e.getMessage());
                    e.printStackTrace();
                }
            });

        } catch (Exception e) {
            showAlert("Error", "Failed to open add vacation dialog: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void showVacationSummaryDialog(String employee, int totalApproved, List<Map<String, Object>> vacations) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Vacation Summary - " + employee);
        dialog.setHeaderText("Approved Vacation Days: " + totalApproved + " / 21 days allowed");

        VBox content = new VBox(15);
        content.setPadding(new Insets(15));

        TableView<Map<String, Object>> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Map<String, Object>, String> dateCol = new TableColumn<>("Period");
        dateCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().get("date").toString()));

        TableColumn<Map<String, Object>, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().get("type").toString()));

        TableColumn<Map<String, Object>, String> daysCol = new TableColumn<>("Days");
        daysCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().get("duration").toString()));

        TableColumn<Map<String, Object>, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().get("status").toString()));

        table.getColumns().addAll(dateCol, typeCol, daysCol, statusCol);
        table.getItems().addAll(vacations);

        Label note = new Label("Only approved vacations are counted toward the 21-day limit.");
        note.setStyle("-fx-font-size: 12px; -fx-text-fill: gray;");

        Label remaining = new Label("Remaining Days: " + Math.max(0, 21 - totalApproved));
        remaining.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        if (totalApproved > 21) {
            remaining.setStyle("-fx-font-weight: bold; -fx-text-fill: #e74c3c;");
            remaining.setText(remaining.getText() + " ⚠️ (Exceeded)");
        }

        content.getChildren().addAll(table, remaining, note);

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }
    private void updateTotalDays(DatePicker startDatePicker, DatePicker endDatePicker, Label totalDaysLabel) {
        if (startDatePicker.getValue() != null && endDatePicker.getValue() != null) {
            LocalDate start = startDatePicker.getValue();
            LocalDate end = endDatePicker.getValue();

            if (!end.isBefore(start)) {
                long days = java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;
                totalDaysLabel.setText(String.valueOf(days));

                // Show warning if annual vacation exceeds 2 days
                if (days > 2) {
                    totalDaysLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #e74c3c;");
                } else {
                    totalDaysLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
                }
            } else {
                totalDaysLabel.setText("0");
                totalDaysLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #e74c3c;");
            }
        }
    }

    @FXML
    public void handleApproveRequest() {
        VacationRequest selected = vacationTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Warning", "Please select a vacation request to approve");
            return;
        }

        String currentStatus = selected.getStatus();

        // Check if already approved
        if ("Approved".equals(currentStatus)) {
            showAlert("Info", "This request is already fully approved");
            return;
        }

        try {
            // For now, let HR approve any request regardless of previous approvals
            vacationService.approveVacationRequest(selected.getRequestId(), "HR");
            lblStatus.setText("Vacation request approved successfully! Request ID: " + selected.getRequestId());
            loadVacationData();

            // Show request ID for copying to attendance
            showInfo("Request Approved",
                    "Vacation request approved!\n" +
                            "Request ID: " + selected.getRequestId() + "\n" +
                            "You can now use this ID when adding attendance records.");

        } catch (Exception e) {
            if (e.getMessage().contains("Cannot approve")) {
                showAlert("Approval Required",
                        "Cannot approve this request yet.\n" +
                                "Direct Manager and Factory Manager must approve first.\n\n" +
                                "Current Status: " + selected.getStatus());
            } else {
                showAlert("Error", "Failed to approve request: " + e.getMessage());
            }
            e.printStackTrace();
        }
    }

    @FXML
    public void handleRejectRequest() {
        VacationRequest selected = vacationTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Warning", "Please select a vacation request to reject");
            return;
        }

        if ("Approved".equals(selected.getStatus())) {
            showAlert("Warning", "Cannot reject an already approved request");
            return;
        }

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Reject Vacation Request");
        dialog.setHeaderText("Reject Vacation Request #" + selected.getRequestId());
        dialog.setContentText("Please enter reason for rejection:");

        dialog.showAndWait().ifPresent(reason -> {
            if (reason == null || reason.trim().isEmpty()) {
                showAlert("Error", "Please provide a reason for rejection");
                return;
            }

            try {
                vacationService.rejectVacationRequest(selected.getRequestId(), reason);
                lblStatus.setText("Vacation request rejected successfully");
                loadVacationData();

                showInfo("Request Rejected",
                        "Vacation request #" + selected.getRequestId() + " has been rejected.\n" +
                                "Reason: " + reason);

            } catch (Exception e) {
                showAlert("Error", "Failed to reject request: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    @FXML
    public void handleSearch() {
        String searchText = txtSearchEmployee.getText().trim();
        if (searchText.isEmpty()) {
            vacationRequests.setAll(allVacationRequests);
            lblStatus.setText("Showing all " + vacationRequests.size() + " requests");
        } else {
            List<VacationRequest> filtered = allVacationRequests.stream()
                    .filter(req -> req.getEmployeeName() != null &&
                            req.getEmployeeName().toLowerCase().contains(searchText.toLowerCase()))
                    .collect(Collectors.toList());
            vacationRequests.setAll(filtered);
            lblStatus.setText("Found " + vacationRequests.size() + " requests for '" + searchText + "'");
        }
    }

    @FXML
    public void handleClearSearch() {
        txtSearchEmployee.clear();
        vacationRequests.setAll(allVacationRequests);
        lblStatus.setText("Showing all " + vacationRequests.size() + " requests");
    }

    @FXML
    public void handleCopyRequestId() {
        VacationRequest selected = vacationTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Warning", "Please select a vacation request to copy ID");
            return;
        }

        String requestId = String.valueOf(selected.getRequestId());
        javafx.scene.input.Clipboard clipboard = javafx.scene.input.Clipboard.getSystemClipboard();
        javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
        content.putString(requestId);
        clipboard.setContent(content);

        showInfo("Copied",
                "Request ID " + requestId + " copied to clipboard!\n" +
                        "You can now paste this in the attendance form.\n\n" +
                        "Employee: " + selected.getEmployeeName() + "\n" +
                        "Dates: " + selected.getStartDate() + " to " + selected.getEndDate() + "\n" +
                        "Total Days: " + selected.getTotalDays());
    }

    @FXML
    public void handleViewEmployeeHistory() {
        String selectedEmployee = txtSearchEmployee.getText().trim();
        if (selectedEmployee.isEmpty()) {
            showAlert("Warning", "Please select an employee to view history");
            return;
        }

        try {
            int currentYear = LocalDate.now().getYear();
            List<VacationRequest> employeeHistory =
                    vacationService.getVacationRequestsByEmployeeNameForYear(selectedEmployee, currentYear);

            if (employeeHistory.isEmpty()) {
                showInfo("No Data", "No vacation history found for " + selectedEmployee + " in " + currentYear);
                return;
            }

            showVacationHistoryDialog(selectedEmployee, employeeHistory);

        } catch (Exception e) {
            showAlert("Error", "Failed to load employee history: " + e.getMessage());
            e.printStackTrace();
        }
    }


    private void showVacationHistoryDialog(String employeeName, List<VacationRequest> history) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Vacation History - " + employeeName);

        VBox vbox = new VBox(10);
        vbox.setPadding(new Insets(10));

        TableView<VacationRequest> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<VacationRequest, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getVacationType()));

        TableColumn<VacationRequest, String> startCol = new TableColumn<>("Start Date");
        startCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getStartDate().toString()));

        TableColumn<VacationRequest, String> endCol = new TableColumn<>("End Date");
        endCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getEndDate().toString()));

        TableColumn<VacationRequest, String> daysCol = new TableColumn<>("Days");
        daysCol.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(data.getValue().getTotalDays())));

        TableColumn<VacationRequest, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getStatus()));

        table.getColumns().addAll(typeCol, startCol, endCol, daysCol, statusCol);
        table.getItems().addAll(history);

        // الملخص
        long totalDays = history.stream().mapToInt(VacationRequest::getTotalDays).sum();
        long approvedDays = history.stream()
                .filter(req -> "Approved".equals(req.getStatus()))
                .mapToInt(VacationRequest::getTotalDays)
                .sum();
        long annualDays = history.stream()
                .filter(req -> "Annual".equals(req.getVacationType()) && "Approved".equals(req.getStatus()))
                .mapToInt(VacationRequest::getTotalDays)
                .sum();

        Label summary = new Label(
                "Total Vacation Days: " + totalDays +
                        " | Approved Days: " + approvedDays +
                        " | Annual Days: " + annualDays + "/2 free days" +
                        (annualDays > 2 ? " ⚠️ Deductible: " + (annualDays - 2) + " days" : "")
        );
        summary.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

        // زر تصدير للاكسل
        Button exportBtn = new Button("Export to Excel");
        exportBtn.setOnAction(e -> exportVacationHistoryToExcel(employeeName, history));

        vbox.getChildren().addAll(summary, table, exportBtn);

        dialog.getDialogPane().setContent(vbox);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }



    private void exportVacationHistoryToExcel(String employeeName, List<VacationRequest> history) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Vacation History");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Excel Files", "*.xlsx")
        );
        fileChooser.setInitialFileName(employeeName + "_VacationHistory.xlsx");

        // Show save dialog
        File file = fileChooser.showSaveDialog(null);
        if (file == null) {
            return; // User cancelled
        }

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Vacation History");

            // Header row
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("Type");
            header.createCell(1).setCellValue("Start Date");
            header.createCell(2).setCellValue("End Date");
            header.createCell(3).setCellValue("Days");
            header.createCell(4).setCellValue("Status");

            // Data rows
            int rowIndex = 1;
            for (VacationRequest req : history) {
                Row row = sheet.createRow(rowIndex++);
                row.createCell(0).setCellValue(req.getVacationType());
                row.createCell(1).setCellValue(req.getStartDate().toString());
                row.createCell(2).setCellValue(req.getEndDate().toString());
                row.createCell(3).setCellValue(req.getTotalDays());
                row.createCell(4).setCellValue(req.getStatus());
            }

            // Optional summary row
            long totalDays = history.stream().mapToInt(VacationRequest::getTotalDays).sum();
            long approvedDays = history.stream()
                    .filter(req -> "Approved".equals(req.getStatus()))
                    .mapToInt(VacationRequest::getTotalDays)
                    .sum();
            long annualDays = history.stream()
                    .filter(req -> "Annual".equals(req.getVacationType()) && "Approved".equals(req.getStatus()))
                    .mapToInt(VacationRequest::getTotalDays)
                    .sum();

            Row summaryRow = sheet.createRow(rowIndex + 1);
            summaryRow.createCell(0).setCellValue("Summary");
            summaryRow.createCell(1).setCellValue("Total Days: " + totalDays);
            summaryRow.createCell(2).setCellValue("Approved Days: " + approvedDays);
            summaryRow.createCell(3).setCellValue("Annual Days: " + annualDays +
                    (annualDays > 2 ? " (Deductible: " + (annualDays - 2) + ")" : "")
            );

            // Autosize columns
            for (int i = 0; i <= 4; i++) sheet.autoSizeColumn(i);

            // Write to file
            try (FileOutputStream fos = new FileOutputStream(file)) {
                workbook.write(fos);
            }

            showInfo("Export Complete", "Vacation history exported to: " + file.getAbsolutePath());
        } catch (Exception e) {
            showAlert("Export Error", "Failed to export vacation history: " + e.getMessage());
            e.printStackTrace();
        }
    }



    @FXML
    public void handleRefresh() {
        loadVacationData();
        showInfo("Refreshed", "Vacation requests data has been refreshed");
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}