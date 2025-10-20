package app.controllers;

import app.models.BonusDeductionRecord;
import app.services.BonusDeductionService;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.Callback;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

public class BonusDeductionController {

    @FXML private TextField employeeNameField;
    @FXML private DatePicker startDatePicker;
    @FXML private DatePicker endDatePicker;
    @FXML private ChoiceBox<String> typeChoiceBox;
    @FXML private TextField amountField;
    @FXML private ChoiceBox<String> statusChoiceBox;
    @FXML private TableView<BonusDeductionRecord> adjustmentsTable;
    @FXML private TableColumn<BonusDeductionRecord, String> colEmployee;
    @FXML private TableColumn<BonusDeductionRecord, String> colType;
    @FXML private TableColumn<BonusDeductionRecord, Integer> colQuantity;
    @FXML private TableColumn<BonusDeductionRecord, Double> colAmount;
    @FXML private TableColumn<BonusDeductionRecord, String> colStatus;
    @FXML private TableColumn<BonusDeductionRecord, LocalDate> colFrom;
    @FXML private TableColumn<BonusDeductionRecord, LocalDate> colTo;

    private final BonusDeductionService service = new BonusDeductionService();
    private ObservableList<String> allEmployeeNames = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        // ChoiceBoxes
        typeChoiceBox.setItems(FXCollections.observableArrayList("Day", "Hour"));
        statusChoiceBox.setItems(FXCollections.observableArrayList("Bonus", "Deduction"));

        // Load employee names for autocomplete
        loadEmployeeNames();

        // Setup autocomplete for employee name field
        setupAutoComplete();

        // Table Columns
        setupTableColumns();
    }

    private void loadEmployeeNames() {
        try {
            List<String> names = service.getAllEmployeeNames();
            allEmployeeNames.setAll(names);
        } catch (Exception e) {
            System.err.println("Failed to load employee names: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void setupAutoComplete() {
        // Create a ListView for suggestions
        ListView<String> suggestionsList = new ListView<>();
        suggestionsList.setStyle("-fx-background-color: white; -fx-border-color: #cccccc;");

        // Create a custom context menu
        ContextMenu contextMenu = new ContextMenu();

        // Text field listener for autocomplete
        employeeNameField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue == null || newValue.isEmpty()) {
                contextMenu.hide();
                return;
            }

            // Filter names based on input
            List<String> filtered = allEmployeeNames.stream()
                    .filter(name -> name.toLowerCase().contains(newValue.toLowerCase()))
                    .collect(Collectors.toList());

            if (filtered.isEmpty()) {
                contextMenu.hide();
                return;
            }

            // Update context menu items
            contextMenu.getItems().clear();
            for (String name : filtered) {
                MenuItem item = new MenuItem(name);
                item.setOnAction(e -> {
                    employeeNameField.setText(name);
                    employeeNameField.positionCaret(name.length());
                    contextMenu.hide();
                });
                contextMenu.getItems().add(item);

                // Limit to 10 suggestions
                if (contextMenu.getItems().size() >= 10) {
                    break;
                }
            }

            // Show context menu below the text field
            if (!contextMenu.isShowing()) {
                contextMenu.show(employeeNameField,
                        employeeNameField.localToScreen(0, 0).getX(),
                        employeeNameField.localToScreen(0, employeeNameField.getHeight()).getY());
            }
        });

        // Hide context menu when focus is lost
        employeeNameField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal) {
                contextMenu.hide();
            }
        });
    }

    private void setupTableColumns() {
        colEmployee.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getEmployeeName())
        );

        colType.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getType())
        );

        colQuantity.setCellValueFactory(cell ->
                new SimpleIntegerProperty(cell.getValue().getQuantity()).asObject()
        );

        colAmount.setCellValueFactory(cell ->
                new SimpleDoubleProperty(cell.getValue().getValue()).asObject()
        );

        colStatus.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().getStatus())
        );

        colFrom.setCellValueFactory(cell ->
                new SimpleObjectProperty<>(cell.getValue().getFromDate())
        );

        colTo.setCellValueFactory(cell ->
                new SimpleObjectProperty<>(cell.getValue().getToDate())
        );
    }

    @FXML
    private void onApplyBonusDeduction() {
        try {
            String name = employeeNameField.getText().trim();
            LocalDate from = startDatePicker.getValue();
            LocalDate to = endDatePicker.getValue();
            String type = typeChoiceBox.getValue();
            String status = statusChoiceBox.getValue();
            int quantity = Integer.parseInt(amountField.getText().trim());

            if (name.isEmpty() || from == null || to == null || type == null || status == null) {
                showAlert("Error", "Please fill in all fields");
                return;
            }

            if (from.isAfter(to)) {
                showAlert("Error", "Start date cannot be after end date");
                return;
            }

            // Validate holiday
            if (service.isHoliday(from, to)) {
                showAlert("Error", "Selected period contains a holiday. Cannot apply.");
                return;
            }

            // Apply bonus/deduction
            service.applyAdjustment(name, from, to, type, quantity, status);

            // Refresh table
            refreshAdjustmentsTable(name);

            showAlert("Success", "Adjustment applied successfully!");

        } catch (NumberFormatException e) {
            showAlert("Error", "Invalid number for days/hours.");
        } catch (Exception e) {
            showAlert("Error", "Failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void onSearchAdjustments() {
        String name = employeeNameField.getText().trim();
        if (!name.isEmpty()) {
            refreshAdjustmentsTable(name);
        }
    }

    private void refreshAdjustmentsTable(String employeeName) {
        try {
            List<BonusDeductionRecord> records = service.getAdjustments(employeeName);
            adjustmentsTable.setItems(FXCollections.observableArrayList(records));
        } catch (Exception e) {
            showAlert("Error", "Failed to load adjustments: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setTitle(title);
        alert.show();
    }
}