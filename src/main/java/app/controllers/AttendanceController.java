package app.controllers;

import app.models.AttendanceRecord;
import app.services.AttendanceService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

public class AttendanceController {

    @FXML
    private TableView<AttendanceRecord> attendanceTable;

    @FXML
    private TableColumn<AttendanceRecord, String> employeeNameColumn;

    @FXML
    private TableColumn<AttendanceRecord, String> dateColumn;

    @FXML
    private TableColumn<AttendanceRecord, String> checkInColumn;

    @FXML
    private TableColumn<AttendanceRecord, String> checkOutColumn;

    @FXML
    private TableColumn<AttendanceRecord, String> statusColumn;

    @FXML
    private TableColumn<AttendanceRecord, String> vacationColumn;

    @FXML
    private TableColumn<AttendanceRecord, Void> actionsColumn;

    @FXML
    private TextField txtEmployeeName;

    @FXML
    private DatePicker dpFrom;

    @FXML
    private DatePicker dpTo;

    @FXML
    private Label lblStatus;

    private final AttendanceService attendanceService = new AttendanceService();
    private final ObservableList<AttendanceRecord> attendanceRecords = FXCollections.observableArrayList();
    private List<AttendanceRecord> allAttendanceRecords; // Cache all records

    @FXML
    private ContextMenu suggestionsPopup = new ContextMenu();

    @FXML
    public void initialize() {
        setupTableColumns();
        loadAttendanceData();
        setupAutoComplete();
    }

    private void setupTableColumns() {
        employeeNameColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        data.getValue().getEmployeeName() != null ? data.getValue().getEmployeeName() : ""));

        dateColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        data.getValue().getDate() != null ? data.getValue().getDate().toString() : ""));

        checkInColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        data.getValue().getCheckIn() != null ? data.getValue().getCheckIn().toString() : ""));

        checkOutColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        data.getValue().getCheckOut() != null ? data.getValue().getCheckOut().toString() : ""));

        statusColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        data.getValue().getStatus() != null ? data.getValue().getStatus() : ""));

        vacationColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(
                        data.getValue().getStatus() != null &&
                                ("On Vacation".equals(data.getValue().getStatus()) ||
                                        "Absent".equals(data.getValue().getStatus()) ||
                                        "Sick Leave".equals(data.getValue().getStatus())) ? "Yes" : "No"));

        // Add actions column with edit button
        actionsColumn.setCellFactory(param -> new TableCell<AttendanceRecord, Void>() {
            private final Button editButton = new Button("Edit");
            private final Button deleteButton = new Button("Delete");
            private final HBox pane = new HBox(5, editButton, deleteButton);

            {
                editButton.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 11px;");
                deleteButton.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; -fx-font-size: 11px;");

                editButton.setOnAction(event -> {
                    AttendanceRecord record = getTableView().getItems().get(getIndex());
                    handleEditAttendance(record);
                });

                deleteButton.setOnAction(event -> {
                    AttendanceRecord record = getTableView().getItems().get(getIndex());
                    handleDeleteAttendance(record);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : pane);
            }
        });
    }

    private void setupAutoComplete() {
        txtEmployeeName.textProperty().addListener((obs, oldText, newText) -> {
            if (newText == null || newText.isEmpty()) {
                suggestionsPopup.hide();
                return;
            }

            // Collect distinct employee names that match
            List<String> matches = allAttendanceRecords.stream()
                    .map(AttendanceRecord::getEmployeeName)
                    .filter(name -> name != null && name.toLowerCase().contains(newText.toLowerCase()))
                    .distinct()
                    .limit(10) // show max 10 suggestions
                    .collect(Collectors.toList());

            if (matches.isEmpty()) {
                suggestionsPopup.hide();
            } else {
                // Build menu items
                List<CustomMenuItem> items = matches.stream().map(name -> {
                    Label entryLabel = new Label(name);
                    CustomMenuItem item = new CustomMenuItem(entryLabel, true);
                    item.setOnAction(e -> {
                        txtEmployeeName.setText(name);
                        suggestionsPopup.hide();
                    });
                    return item;
                }).collect(Collectors.toList());

                suggestionsPopup.getItems().setAll(items);

                if (!suggestionsPopup.isShowing()) {
                    suggestionsPopup.show(txtEmployeeName,
                            javafx.geometry.Side.BOTTOM, 0, 0);
                }
            }
        });

        // Hide popup when focus lost
        txtEmployeeName.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                suggestionsPopup.hide();
            }
        });
    }

    private void loadAttendanceData() {
        try {
            allAttendanceRecords = attendanceService.getAllAttendance();
            attendanceRecords.setAll(allAttendanceRecords);
            attendanceTable.setItems(attendanceRecords);
            lblStatus.setText("Loaded " + allAttendanceRecords.size() + " records");

            // Debug: Print what we loaded
            System.out.println("Loaded " + allAttendanceRecords.size() + " records:");
            for (AttendanceRecord record : allAttendanceRecords) {
                System.out.println("Employee: " + record.getEmployeeName() +
                        ", Date: " + record.getDate() +
                        ", Status: " + record.getStatus());
            }
        } catch (Exception e) {
            lblStatus.setText("Error loading data: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    public void handleAddAttendance() {
        showAttendanceDialog(null);
    }

    private void handleEditAttendance(AttendanceRecord record) {
        showAttendanceDialog(record);
    }

    private void handleDeleteAttendance(AttendanceRecord record) {
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Delete");
        confirmAlert.setHeaderText("Delete Attendance Record");
        confirmAlert.setContentText("Are you sure you want to delete the attendance record for " +
                record.getEmployeeName() + " on " + record.getDate() + "?");

        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    attendanceService.deleteAttendance(record.getAttendanceId());
                    lblStatus.setText("Attendance record deleted successfully!");
                    loadAttendanceData();
                } catch (Exception e) {
                    showAlert("Error", "Failed to delete attendance record: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        });
    }

    private void showAttendanceDialog(AttendanceRecord existingRecord) {
        try {
            boolean isEdit = existingRecord != null;

            Dialog<AttendanceRecord> dialog = new Dialog<>();
            dialog.setTitle(isEdit ? "Edit Attendance Record" : "Add Attendance Record");
            dialog.setHeaderText(isEdit ? "Edit attendance details" : "Enter attendance details");

            // Set the button types
            ButtonType saveButtonType = new ButtonType(isEdit ? "Update" : "Add", ButtonBar.ButtonData.OK_DONE);
            dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

            // Create the form layout
            GridPane grid = new GridPane();
            grid.setHgap(15);
            grid.setVgap(15);
            grid.setPadding(new javafx.geometry.Insets(20, 20, 10, 20));
            grid.setStyle("-fx-background-color: #f5f5f5;");

            // Fields
            TextField employeeIdField = new TextField();
            employeeIdField.setPromptText("Employee ID");
            employeeIdField.setStyle("-fx-background-radius: 5; -fx-border-radius: 5;");

            TextField employeeNameField = new TextField();
            employeeNameField.setPromptText("Employee Name");
            employeeNameField.setStyle("-fx-background-radius: 5; -fx-border-radius: 5;");

            TextField vacationRequestIdField = new TextField();
            vacationRequestIdField.setPromptText("Vacation Request ID (if approved)");
            vacationRequestIdField.setStyle("-fx-background-radius: 5; -fx-border-radius: 5;");

            DatePicker datePicker = new DatePicker(LocalDate.now());
            datePicker.setStyle("-fx-background-radius: 5; -fx-border-radius: 5;");

            Spinner<LocalTime> checkInSpinner = createTimeSpinner(LocalTime.of(8, 0));
            Spinner<LocalTime> checkOutSpinner = createTimeSpinner(LocalTime.of(16, 0));

            ComboBox<String> statusComboBox = new ComboBox<>();
            // ADD "Urgent Leave" TO THE STATUS OPTIONS
// In your status combo box - use "Urgent Leave" (with space)
            statusComboBox.getItems().addAll("Present", "Absent", "On Vacation", "Sick Leave", "Urgent Leave", "Late", "Holiday");            statusComboBox.setValue("Present");
            statusComboBox.setStyle("-fx-background-radius: 5; -fx-border-radius: 5;");

            // ContextMenu for name autocomplete
            ContextMenu nameSuggestions = new ContextMenu();

            // --- Employee Name listener (autocomplete + auto-fill ID) ---
            employeeNameField.textProperty().addListener((obs, oldText, newText) -> {
                if (newText == null || newText.isEmpty()) {
                    nameSuggestions.hide();
                    employeeIdField.clear();
                    return;
                }

                // Auto-fill employee ID if exact name match
                allAttendanceRecords.stream()
                        .filter(r -> newText.equalsIgnoreCase(r.getEmployeeName()))
                        .findFirst()
                        .ifPresent(r -> employeeIdField.setText(String.valueOf(r.getEmployeeId())));

                // Show autocomplete suggestions
                List<String> matches = allAttendanceRecords.stream()
                        .map(AttendanceRecord::getEmployeeName)
                        .filter(name -> name != null && name.toLowerCase().contains(newText.toLowerCase()))
                        .distinct()
                        .limit(10)
                        .collect(Collectors.toList());

                if (matches.isEmpty()) {
                    nameSuggestions.hide();
                } else {
                    List<CustomMenuItem> items = matches.stream().map(name -> {
                        Label label = new Label(name);
                        CustomMenuItem item = new CustomMenuItem(label, true);
                        item.setOnAction(e -> {
                            employeeNameField.setText(name);
                            nameSuggestions.hide();
                        });
                        return item;
                    }).collect(Collectors.toList());
                    nameSuggestions.getItems().setAll(items);
                    if (!nameSuggestions.isShowing()) {
                        nameSuggestions.show(employeeNameField, javafx.geometry.Side.BOTTOM, 0, 0);
                    }
                }
            });
            employeeNameField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
                if (!isFocused) nameSuggestions.hide();
            });

            // --- Employee ID listener (auto-fill Name) ---
            employeeIdField.textProperty().addListener((obs, oldText, newText) -> {
                if (newText == null || newText.isEmpty()) {
                    employeeNameField.clear();
                    return;
                }
                try {
                    int id = Integer.parseInt(newText);
                    allAttendanceRecords.stream()
                            .filter(r -> r.getEmployeeId() == id)
                            .findFirst()
                            .ifPresent(r -> employeeNameField.setText(r.getEmployeeName()));
                } catch (NumberFormatException ignored) { }
            });

            // Status change listener to show/hide time fields and vacation ID
            statusComboBox.valueProperty().addListener((obs, oldStatus, newStatus) -> {
                boolean showTimeFields = "Present".equals(newStatus) || "Late".equals(newStatus);
                boolean showVacationId = "On Vacation".equals(newStatus) || "Sick Leave".equals(newStatus) || "Urgent Leave".equals(newStatus);

                checkInSpinner.setVisible(showTimeFields);
                checkInSpinner.setManaged(showTimeFields);
                checkOutSpinner.setVisible(showTimeFields);
                checkOutSpinner.setManaged(showTimeFields);
                vacationRequestIdField.setVisible(showVacationId);
                vacationRequestIdField.setManaged(showVacationId);

                // Update labels visibility
                grid.getChildren().forEach(node -> {
                    if (GridPane.getRowIndex(node) != null) {
                        int row = GridPane.getRowIndex(node);
                        if (node instanceof Label) {
                            Label label = (Label) node;
                            if (row == 3 && ("Check-In".equals(label.getText()) || "Check-Out".equals(label.getText()))) {
                                label.setVisible(showTimeFields);
                                label.setManaged(showTimeFields);
                            } else if (row == 6 && "Vacation Request ID:".equals(label.getText())) {
                                label.setVisible(showVacationId);
                                label.setManaged(showVacationId);
                            }
                        }
                    }
                });
            });

            // Populate fields if editing
            if (isEdit) {
                employeeIdField.setText(String.valueOf(existingRecord.getEmployeeId()));
                employeeNameField.setText(existingRecord.getEmployeeName());
                datePicker.setValue(existingRecord.getDate());
                statusComboBox.setValue(existingRecord.getStatus());

                if (existingRecord.getCheckIn() != null) {
                    checkInSpinner.getValueFactory().setValue(existingRecord.getCheckIn());
                }
                if (existingRecord.getCheckOut() != null) {
                    checkOutSpinner.getValueFactory().setValue(existingRecord.getCheckOut());
                }
                if (existingRecord.getVacationRequestId() != null) {
                    vacationRequestIdField.setText(String.valueOf(existingRecord.getVacationRequestId()));
                }
            }

            // Add fields to grid with styled labels
            addStyledLabel(grid, "Employee ID:", 0, 0);
            grid.add(employeeIdField, 1, 0);

            addStyledLabel(grid, "Employee Name:", 0, 1);
            grid.add(employeeNameField, 1, 1);

            addStyledLabel(grid, "Date:", 0, 2);
            grid.add(datePicker, 1, 2);

            addStyledLabel(grid, "Check-In:", 0, 3);
            grid.add(checkInSpinner, 1, 3);

            addStyledLabel(grid, "Check-Out:", 0, 4);
            grid.add(checkOutSpinner, 1, 4);

            addStyledLabel(grid, "Status:", 0, 5);
            grid.add(statusComboBox, 1, 5);

            addStyledLabel(grid, "Vacation Request ID:", 0, 6);
            grid.add(vacationRequestIdField, 1, 6);

            // Trigger initial visibility
            statusComboBox.getSelectionModel().select(statusComboBox.getValue());

            dialog.getDialogPane().setContent(grid);
            dialog.getDialogPane().setStyle("-fx-background-color: #f5f5f5;");

            // Convert result to AttendanceRecord
            dialog.setResultConverter(dialogButton -> {
                if (dialogButton == saveButtonType) {
                    try {
                        int employeeId = Integer.parseInt(employeeIdField.getText());
                        String employeeName = employeeNameField.getText();
                        LocalDate date = datePicker.getValue();
                        LocalTime checkIn = checkInSpinner.isVisible() ? checkInSpinner.getValue() : null;
                        LocalTime checkOut = checkOutSpinner.isVisible() ? checkOutSpinner.getValue() : null;
                        String status = statusComboBox.getValue();

                        // NEW: Business rule validations
                        String validationError = validateAttendanceRules(employeeId, date, status, checkIn, checkOut);
                        if (validationError != null) {
                            showAlert("Validation Warning", validationError);
                            // Continue anyway - let HR decide
                        }

                        // Auto-mark Late if check-in after 08:30 and status is Present
                        if ("Present".equals(status) && checkIn != null && checkIn.isAfter(LocalTime.of(8, 30))) {
                            showInfo("Late Arrival",
                                    "Employee checked in after 8:30 AM.\n" +
                                            "Lateness deductions will be calculated automatically.\n" +
                                            "Status remains: Present");
                        }

                        // Handle vacation request ID
                        Integer vacationRequestId = null;
                        if (!vacationRequestIdField.getText().isEmpty() && vacationRequestIdField.isVisible()) {
                            try {
                                vacationRequestId = Integer.parseInt(vacationRequestIdField.getText());
                            } catch (NumberFormatException e) {
                                showAlert("Warning", "Invalid Vacation Request ID format. Saving without vacation link.");
                            }
                        }

                        // Create attendance record
                        AttendanceRecord record = new AttendanceRecord(employeeId, employeeName, date, checkIn, checkOut, status);
                        if (vacationRequestId != null) {
                            record.setVacationRequestId(vacationRequestId);
                        }

                        if (isEdit) {
                            record.setAttendanceId(existingRecord.getAttendanceId());
                        }

                        return record;
                    } catch (Exception e) {
                        showAlert("Error", "Invalid input: " + e.getMessage());
                        return null;
                    }
                }
                return null;
            });

            // Show dialog and save record
            dialog.showAndWait().ifPresent(record -> {
                try {
                    if (isEdit) {
                        attendanceService.updateAttendance(record);
                        lblStatus.setText("Attendance record updated successfully!");
                    } else {
                        attendanceService.saveAttendance(record);
                        lblStatus.setText("Attendance record added successfully!");
                    }
                    loadAttendanceData();
                } catch (Exception e) {
                    showAlert("Error", "Failed to save attendance record: " + e.getMessage());
                    e.printStackTrace();
                }
            });

        } catch (Exception e) {
            showAlert("Error", "Failed to open attendance dialog: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void addStyledLabel(GridPane grid, String text, int col, int row) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        grid.add(label, col, row);
    }

    // NEW: Validation method for business rules
    private String validateAttendanceRules(int employeeId, LocalDate date, String status,
                                           LocalTime checkIn, LocalTime checkOut) {
        StringBuilder warnings = new StringBuilder();

        // Check for Friday absence
        if (date.getDayOfWeek() == DayOfWeek.FRIDAY && "Absent".equals(status)) {
            warnings.append("• Friday is a holiday - no deductions for absence\n");
        }

        // Check early leave without approval
        if ("Present".equals(status) && checkOut != null && checkOut.isBefore(LocalTime.of(16, 0))) {
            try {
                boolean isApproved = attendanceService.isEarlyLeaveApproved(employeeId, date);
                if (!isApproved) {
                    int earlyLeaveCount = attendanceService.getMonthlyEarlyLeaveCount(employeeId, date.getMonthValue(), date.getYear());
                    warnings.append("• Early leave not approved. This is early leave #" + earlyLeaveCount + " this month.\n");
                    if (earlyLeaveCount >= 2) {
                        warnings.append("• WARNING: Deductions will apply for this early leave!\n");
                    }
                }
            } catch (Exception e) {
                warnings.append("• Could not verify early leave approval status\n");
            }
        }

        // Check vacation day limits
        if ("On Vacation".equals(status)) {
            try {
                int usedVacationDays = attendanceService.getUsedVacationDays(employeeId, date.getYear());
                warnings.append("• Employee has used " + usedVacationDays + " vacation days this year.\n");
                if (usedVacationDays > 2) {
                    warnings.append("• WARNING: Deductions will apply beyond 2 vacation days!\n");
                }
            } catch (Exception e) {
                warnings.append("• Could not verify vacation day usage\n");
            }
        }

        // Required fields validation for Present status
        if ("Present".equals(status) && (checkIn == null || checkOut == null)) {
            warnings.append("• Check-in and Check-out times are required for 'Present' status\n");
        }

        return warnings.length() > 0 ? warnings.toString() : null;
    }

    private Spinner<LocalTime> createTimeSpinner(LocalTime defaultTime) {
        Spinner<LocalTime> spinner = new Spinner<>();
        SpinnerValueFactory<LocalTime> valueFactory = new SpinnerValueFactory<LocalTime>() {
            {
                setValue(defaultTime);
            }

            @Override
            public void decrement(int steps) {
                if (getValue() == null) setValue(defaultTime);
                setValue(getValue().minusMinutes(steps));
            }

            @Override
            public void increment(int steps) {
                if (getValue() == null) setValue(defaultTime);
                setValue(getValue().plusMinutes(steps));
            }
        };

        spinner.setValueFactory(valueFactory);
        spinner.setStyle("-fx-background-radius: 5; -fx-border-radius: 5;");

        // Optional: format as HH:mm
        spinner.getEditor().setText(defaultTime.toString());
        spinner.getEditor().textProperty().addListener((obs, oldVal, newVal) -> {
            try {
                LocalTime parsed = LocalTime.parse(newVal);
                spinner.getValueFactory().setValue(parsed);
            } catch (Exception ignored) { }
        });

        spinner.setEditable(true);
        return spinner;
    }

    // NEW: Info alert method
    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    public void handleSearch() {
        try {
            String nameFilter = txtEmployeeName.getText().trim();
            LocalDate from = dpFrom.getValue();
            LocalDate to = dpTo.getValue();

            // Make sure we have data to search
            if (allAttendanceRecords == null || allAttendanceRecords.isEmpty()) {
                lblStatus.setText("No data available to search");
                return;
            }

            List<AttendanceRecord> filtered = allAttendanceRecords.stream()
                    .filter(r -> {
                        // Handle name filter
                        if (!nameFilter.isEmpty()) {
                            if (r.getEmployeeName() == null) return false;
                            String employeeName = r.getEmployeeName().toLowerCase();
                            String searchName = nameFilter.toLowerCase();
                            return employeeName.contains(searchName);
                        }
                        return true;
                    })
                    .filter(r -> {
                        // Handle date from filter
                        if (from != null) {
                            if (r.getDate() == null) return false;
                            return !r.getDate().isBefore(from);
                        }
                        return true;
                    })
                    .filter(r -> {
                        // Handle date to filter
                        if (to != null) {
                            if (r.getDate() == null) return false;
                            return !r.getDate().isAfter(to);
                        }
                        return true;
                    })
                    .collect(Collectors.toList());

            attendanceRecords.setAll(filtered);
            lblStatus.setText("Found " + filtered.size() + " records");

            // Debug: Print search results
            System.out.println("Search results: " + filtered.size() + " records");
            for (AttendanceRecord record : filtered) {
                System.out.println("Found - Employee: " + record.getEmployeeName() +
                        ", Date: " + record.getDate());
            }

        } catch (Exception e) {
            lblStatus.setText("Search error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    public void handleClearSearch() {
        txtEmployeeName.clear();
        dpFrom.setValue(null);
        dpTo.setValue(null);

        if (allAttendanceRecords != null) {
            attendanceRecords.setAll(allAttendanceRecords);
            lblStatus.setText("Showing all " + allAttendanceRecords.size() + " records");
        }
    }

    @FXML
    public void handleExportToExcel() {
        try {
            attendanceService.exportToExcel(attendanceRecords);
            lblStatus.setText("Export successful!");
        } catch (Exception e) {
            lblStatus.setText("Export failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}