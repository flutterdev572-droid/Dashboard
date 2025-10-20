package app.controllers;

import app.models.OvertimeDetail;
import app.services.PayrollService;
import app.models.PayrollRecord;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Side;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import java.sql.Date;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import javafx.embed.swing.SwingFXUtils;
import javafx.stage.Window;

public class PayrollController {

    @FXML private TableView<PayrollRecord> payrollTable;
    @FXML private TableColumn<PayrollRecord, String> colName;
    @FXML private TableColumn<PayrollRecord, String> colMonth;
    @FXML private TableColumn<PayrollRecord, Number> colSalary;
    @FXML private TableColumn<PayrollRecord, Number> colBonusDays;
    @FXML private TableColumn<PayrollRecord, Number> colBonusMoney;
    @FXML private TableColumn<PayrollRecord, Number> colOvertime;
    @FXML private TableColumn<PayrollRecord, Number> colOvertimeMoney;
    @FXML private TableColumn<PayrollRecord, Number> colFridayPay;

    @FXML private TableColumn<PayrollRecord, Number> colLatenessDays;
    @FXML private TableColumn<PayrollRecord, Number> colLatenessMoney;
    @FXML private TableColumn<PayrollRecord, Number> colAbsentDays;
    @FXML private TableColumn<PayrollRecord, Number> colAbsentMoney;

    @FXML private TableColumn<PayrollRecord, Number> colTotalBonus;
    @FXML private TableColumn<PayrollRecord, Number> colTotalDeductions;
    @FXML private TableColumn<PayrollRecord, Number> colNet;
    @FXML private TableColumn<PayrollRecord, Void> colActions;
    @FXML private TableColumn<PayrollRecord, Number> colEarlyLeaveDays;
    @FXML private TableColumn<PayrollRecord, Number> colEarlyLeaveDeduction;

    @FXML private TextField employeeNameField;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private ChoiceBox<String> monthChoiceBox;
    @FXML private Label recordCountLabel;

    @FXML private TableColumn<PayrollRecord, Number> colPermissionHours;
    @FXML private TableColumn<PayrollRecord, Number> colExcessHours;
    @FXML private TableColumn<PayrollRecord, Number> colPermissionDeduction;

    private final PayrollService payrollService = new PayrollService();
    private ContextMenu suggestionsMenu;

    @FXML
    public void initialize() {
        setupTableColumns();
        setupMonthChoiceBox();
        setupDefaultDates();
        setupEmployeeNameAutocomplete();
        updateRecordCount(0);
    }

    private void setupEmployeeNameAutocomplete() {
        suggestionsMenu = new ContextMenu();

        List<String> employeeNames;
        try {
            employeeNames = payrollService.getAllEmployeeNames();
        } catch (Exception e) {
            employeeNames = List.of();
            System.err.println("Failed to load employee names: " + e.getMessage());
        }

        List<String> finalEmployeeNames = employeeNames;

        employeeNameField.textProperty().addListener((obs, oldText, newText) -> {
            if (newText == null || newText.isEmpty()) {
                suggestionsMenu.hide();
            } else {
                List<String> filtered = finalEmployeeNames.stream()
                        .filter(name -> name.toLowerCase().contains(newText.toLowerCase()))
                        .limit(7)
                        .collect(Collectors.toList());

                if (filtered.isEmpty()) {
                    suggestionsMenu.hide();
                } else {
                    suggestionsMenu.getItems().clear();
                    for (String s : filtered) {
                        MenuItem item = new MenuItem(s);
                        item.setOnAction(e -> {
                            employeeNameField.setText(s);
                            suggestionsMenu.hide();
                        });
                        suggestionsMenu.getItems().add(item);
                    }
                    if (!suggestionsMenu.isShowing()) {
                        suggestionsMenu.show(employeeNameField, Side.BOTTOM, 0, 0);
                    }
                }
            }
        });
    }

    private void setupTableColumns() {
        colName.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getEmployeeName()));
        colMonth.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getMonth()));
        colSalary.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getSalary()));

        colBonusDays.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getBonusDays()));
        colBonusMoney.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getBonusMoney()));

        colOvertime.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getOvertimeHours()));
        colOvertimeMoney.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getOvertimeMoney()));

        // ✅ عمود الجمعة الجديد
        colFridayPay.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getFridayPay()));

        // 🔹 Bind new columns
        colLatenessDays.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getLatenessDays()));
        colLatenessMoney.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getLatenessMoney()));
        colAbsentDays.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getAbsentDays()));
        colAbsentMoney.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getAbsentMoney()));
        colEarlyLeaveDays.setCellValueFactory(data ->
                new SimpleIntegerProperty(data.getValue().getEarlyLeaveDays()));
        colEarlyLeaveDeduction.setCellValueFactory(data ->
                new SimpleDoubleProperty(data.getValue().getEarlyLeaveDeduction()));

        colTotalBonus.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getBonus()));
        colTotalDeductions.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getDeductions()));
        colNet.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getTotalSalary()));
        colPermissionHours.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getPermissionHoursUsed()));
        colExcessHours.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getPermissionExcessHours()));
        colPermissionDeduction.setCellValueFactory(data -> new SimpleDoubleProperty(data.getValue().getPermissionDeductionMoney()));

        // Setup Details button column
        setupDetailsButtonColumn();
    }

    private void setupDetailsButtonColumn() {
        colActions.setCellFactory(param -> new TableCell<PayrollRecord, Void>() {
            private final Button detailsButton = new Button("Details");

            {
                detailsButton.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 5 10 5 10;");
                detailsButton.setOnAction(event -> {
                    PayrollRecord record = getTableView().getItems().get(getIndex());
                    showSalaryDetails(record);
                });

                // Add hover effect
                detailsButton.setOnMouseEntered(e -> {
                    detailsButton.setStyle("-fx-background-color: #2980b9; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 5 10 5 10;");
                });
                detailsButton.setOnMouseExited(e -> {
                    detailsButton.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 5 10 5 10;");
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(detailsButton);
                }
            }
        });
    }

    private void showSalaryDetails(PayrollRecord record) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Salary Details");
        dialog.setHeaderText("Detailed Salary Breakdown for " + record.getEmployeeName());

        VBox content = new VBox(12);
        content.setPadding(new Insets(15));
        content.setId("salaryDetailsContent");
        content.setStyle("-fx-background-color: #fafafa; -fx-border-color: #dcdde1; -fx-border-width: 1; -fx-background-radius: 8;");

        // ==== EMPLOYEE INFO ====
        Label empInfo = new Label("Employee: " + record.getEmployeeName() + " | Period: " + record.getMonth());
        empInfo.setStyle("-fx-font-weight: bold; -fx-font-size: 14; -fx-text-fill: #2c3e50;");

        Label baseSalary = new Label(String.format("Base Salary: $%.2f", record.getSalary()));
        baseSalary.setStyle("-fx-font-size: 13; -fx-text-fill: #34495e;");

        // ==== EARNINGS ====
        VBox earningsBox = new VBox(5);
        Label earningsHeader = new Label("EARNINGS:");
        earningsHeader.setStyle("-fx-font-weight: bold; -fx-text-fill: #27ae60; -fx-font-size: 13;");
        earningsBox.getChildren().add(earningsHeader);

        // ✅ Friday Pay
        if (record.getFridayPay() > 0) {
            earningsBox.getChildren().add(new Label(String.format("  • Friday Pay: +$%.2f", record.getFridayPay())));
        }

        // Bonus
        if (record.getBonusMoney() > 0) {
            earningsBox.getChildren().add(new Label(String.format("  • Bonus (%d days): +$%.2f",
                    record.getBonusDays(), record.getBonusMoney())));
        } else {
            earningsBox.getChildren().add(new Label("  • Bonus: No bonus"));
        }

        // Overtime
// === Detailed Overtime Table ===
        if (record.getOvertimeDetails() != null && !record.getOvertimeDetails().isEmpty()) {
            earningsBox.getChildren().add(new Label("  Breakdown by day:"));
            // Totals by Type
            double fridayTotal = record.getOvertimeDetails().stream()
                    .filter(o -> o.getType().equalsIgnoreCase("Friday Double"))
                    .mapToDouble(OvertimeDetail::getAmount)
                    .sum();

            double normalTotal = record.getOvertimeDetails().stream()
                    .filter(o -> !o.getType().equalsIgnoreCase("Friday Double"))
                    .mapToDouble(OvertimeDetail::getAmount)
                    .sum();

            if (fridayTotal > 0)
                earningsBox.getChildren().add(new Label(String.format("  • Friday Double Total: +$%.2f", fridayTotal)));
            if (normalTotal > 0)
                earningsBox.getChildren().add(new Label(String.format("  • Normal Overtime Total: +$%.2f", normalTotal)));
        }

        double totalEarnings = record.getBonusMoney() + record.getOvertimeMoney() + record.getFridayPay();
        Label totalEarningsLabel = new Label(String.format("Total Additional Earnings: +$%.2f", totalEarnings));
        totalEarningsLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #27ae60;");
        earningsBox.getChildren().add(totalEarningsLabel);

        // ==== PERMISSION DEDUCTIONS ====
        VBox permissionBox = new VBox(5);
        Label permissionHeader = new Label("PERMISSION DEDUCTIONS:");
        permissionHeader.setStyle("-fx-font-weight: bold; -fx-text-fill: #f39c12; -fx-font-size: 13;");
        permissionBox.getChildren().add(permissionHeader);

        if (record.getPermissionHoursUsed() > 0) {
            permissionBox.getChildren().add(new Label(String.format("  • Used: %.2f hours", record.getPermissionHoursUsed())));
            if (record.getPermissionDeductionMoney() > 0)
                permissionBox.getChildren().add(new Label(String.format("  • Deduction: -$%.2f", record.getPermissionDeductionMoney())));
            else
                permissionBox.getChildren().add(new Label("  • Within monthly limit — No deduction"));
        } else {
            permissionBox.getChildren().add(new Label("  • No permission hours used"));
        }

        // ==== DEDUCTIONS ====
        VBox deductionsBox = new VBox(5);
        Label deductionsHeader = new Label("DEDUCTIONS:");
        deductionsHeader.setStyle("-fx-font-weight: bold; -fx-text-fill: #e74c3c; -fx-font-size: 13;");
        deductionsBox.getChildren().add(deductionsHeader);

        deductionsBox.getChildren().add(new Label(String.format("  • Lateness (%d days): -$%.2f",
                record.getLatenessDays(), record.getLatenessMoney())));
        deductionsBox.getChildren().add(new Label(String.format("  • Absence (%d days): -$%.2f",
                record.getAbsentDays(), record.getAbsentMoney())));
        deductionsBox.getChildren().add(new Label(String.format("  • Early Leave (%d days): -$%.2f",
                record.getEarlyLeaveDays(), record.getEarlyLeaveDeduction())));

        Label totalDedLabel = new Label(String.format("Total Deductions: -$%.2f", record.getDeductions()));
        totalDedLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #e74c3c;");
        deductionsBox.getChildren().add(totalDedLabel);

        // ==== FINAL CALCULATION ====
        Label summaryHeader = new Label("FINAL CALCULATION:");
        summaryHeader.setStyle("-fx-font-weight: bold; -fx-font-size: 14; -fx-text-fill: #2c3e50;");

        double totalDeductions = record.getDeductions() + record.getPermissionDeductionMoney();
        double netSalary = record.getSalary() + totalEarnings - totalDeductions;

        Label summary = new Label(String.format(
                "Base Salary: $%.2f\n" +
                        "Total Earnings: +$%.2f\n" +
                        "Total Deductions: -$%.2f\n\n" +
                        "NET SALARY: $%.2f",
                record.getSalary(), totalEarnings, totalDeductions, netSalary
        ));
        summary.setStyle("-fx-font-family: 'monospace'; -fx-font-size: 12;");

        Label netLabel = new Label(String.format("NET SALARY: $%.2f", netSalary));
        netLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 18; -fx-text-fill: #2980b9; -fx-background-color: #ecf0f1; -fx-padding: 10; -fx-border-color: #bdc3c7; -fx-border-width: 1; -fx-alignment: center;");

        // ==== Assemble ====
        content.getChildren().addAll(
                empInfo,
                new Separator(),
                baseSalary,
                new Separator(),
                earningsBox,
                new Separator(),
                permissionBox,
                new Separator(),
                deductionsBox,
                new Separator(),
                summaryHeader,
                summary,
                new Separator(),
                netLabel
        );

        // ==== Buttons ====
        ButtonType exportBtnType = new ButtonType("Export as Image", ButtonBar.ButtonData.OTHER);
        dialog.getDialogPane().getButtonTypes().addAll(exportBtnType, ButtonType.CLOSE);

        Button exportButton = (Button) dialog.getDialogPane().lookupButton(exportBtnType);
        exportButton.setStyle("-fx-background-color: #9b59b6; -fx-text-fill: white; -fx-font-weight: bold;");
        exportButton.setOnAction(e -> exportSalaryDetailsAsImage(dialog, content, record));

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefSize(520, 700);
        dialog.showAndWait();
    }

    private void exportSalaryDetailsAsImage(Dialog<Void> dialog, VBox content, PayrollRecord record) {
        try {
            Window ownerWindow = payrollTable.getScene().getWindow();

            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Save Salary Details as Image");
            fileChooser.getExtensionFilters().addAll(
                    new FileChooser.ExtensionFilter("PNG Image", "*.png"),
                    new FileChooser.ExtensionFilter("JPEG Image", "*.jpg")
            );

            String fileName = "salary_details_" + record.getEmployeeName().replaceAll("\\s+", "_") +
                    "_" + record.getMonth() + ".png";
            fileChooser.setInitialFileName(fileName);

            java.io.File file = fileChooser.showSaveDialog(ownerWindow);
            if (file != null) {
                content.setStyle("-fx-background-color: white; -fx-border-color: #bdc3c7; -fx-border-width: 1; -fx-padding: 20;");

                content.applyCss();
                content.layout();

                SnapshotParameters parameters = new SnapshotParameters();
                parameters.setFill(javafx.scene.paint.Color.WHITE);

                javafx.scene.image.WritableImage image = content.snapshot(parameters, null);

                String format = file.getName().toLowerCase().endsWith(".jpg") ? "jpg" : "png";

                javax.imageio.ImageIO.write(
                        SwingFXUtils.fromFXImage(image, null),
                        format,
                        file
                );

                content.setStyle("");

                showAlert("Success", "Salary details exported successfully to: " + file.getName());
            }
        } catch (Exception e) {
            showAlert("Error", "Failed to export salary details as image: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void setupMonthChoiceBox() {
        try {
            List<String> months = payrollService.getAvailableMonths();
            monthChoiceBox.setItems(FXCollections.observableArrayList(months));
            String currentMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            monthChoiceBox.setValue(currentMonth);
        } catch (Exception e) {
            showAlert("Error", "Failed to load months: " + e.getMessage());
        }
    }

    private void setupDefaultDates() {
        LocalDate now = LocalDate.now();
        YearMonth currentMonth = YearMonth.from(now);
        startDatePicker.setValue(currentMonth.atDay(1));
        endDatePicker.setValue(currentMonth.atEndOfMonth());
    }

    private void updateRecordCount(int count) {
        recordCountLabel.setText(count + " records found");
        if (count > 0) {
            recordCountLabel.setStyle("-fx-text-fill: #27ae60; -fx-font-weight: bold;");
        } else {
            recordCountLabel.setStyle("-fx-text-fill: #e74c3c;");
        }
    }

    @FXML
    private void onSearchPayroll() {
        try {
            String name = employeeNameField.getText();
            LocalDate startLocalDate = startDatePicker.getValue();
            LocalDate endLocalDate = endDatePicker.getValue();

            if (startLocalDate == null || endLocalDate == null) {
                showAlert("Error", "Please select both start and end dates.");
                return;
            }

            Date start = Date.valueOf(startLocalDate);
            Date end = Date.valueOf(endLocalDate);

            List<PayrollRecord> list = payrollService.calculatePayrollFromAttendance(name, start, end);
            ObservableList<PayrollRecord> data = FXCollections.observableArrayList(list);
            payrollTable.setItems(data);
            updateRecordCount(list.size());

            String startMonth = start.toLocalDate().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            payrollService.verifyPayrollCalculations(name, startMonth);

            if (list.isEmpty()) {
                showAlert("Info", "No payroll records found for the given criteria.");
            }
            payrollService.debugPayrollQuery(name, start, end);

        } catch (Exception e) {
            showAlert("Error", "Failed to search payroll: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void onExportPayroll() {
        try {
            List<PayrollRecord> currentData = payrollTable.getItems();
            if (currentData == null || currentData.isEmpty()) {
                showAlert("Warning", "No data to export. Please search for payroll records first.");
                return;
            }

            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Save Payroll Excel");
            fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Files", "*.xlsx"));
            String defaultFileName = "payroll_" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy_MM_dd")) + ".xlsx";
            fileChooser.setInitialFileName(defaultFileName);

            java.io.File file = fileChooser.showSaveDialog(payrollTable.getScene().getWindow());
            if (file != null) {
                payrollService.exportPayrollToExcel(currentData, file.getAbsolutePath());
                showAlert("Success", "Payroll exported successfully to: " + file.getName());
            }
        } catch (Exception e) {
            showAlert("Error", "Failed to export payroll: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void onClearSearch() {
        employeeNameField.clear();
        setupDefaultDates();
        payrollTable.getItems().clear();
        updateRecordCount(0);
        String currentMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        monthChoiceBox.setValue(currentMonth);
        showAlert("Info", "Search criteria cleared.");
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.show();
    }
}

