package app.controllers;

import app.models.Permission;
import app.services.PermissionService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public class PermissionController {

    // 🔹 Add Permission fields
    @FXML private TextField txtEmployeeId;
    @FXML private DatePicker dpDate;
    @FXML private ComboBox<String> cbType;
    @FXML private TextField txtStartTime;
    @FXML private TextField txtEndTime;
    @FXML private TextField txtHours;
    @FXML private TextField txtReason;
    @FXML private ComboBox<String> cbShift; // ◀️ NEW: للـ ShiftSwap

    // 🔹 Table & Search
    @FXML private TextField txtSearch;
    @FXML private TableView<Permission> tblPermissions;
    @FXML private TableColumn<Permission, String> colName;
    @FXML private TableColumn<Permission, String> colType;
    @FXML private TableColumn<Permission, String> colDate;
    @FXML private TableColumn<Permission, String> colReason;
    @FXML private TableColumn<Permission, String> colStatus;
    @FXML private Button btnApprove;
    @FXML private Button btnReject;

    private final PermissionService service = new PermissionService();

    @FXML
    public void initialize() {
        // ◀️ NEW: Initialize permission types including ShiftSwap
        cbType.setItems(FXCollections.observableArrayList(
                "LateArrival", "EarlyLeave", "ShiftSwap"
        ));

        // ◀️ NEW: Load available shifts
        loadAvailableShifts();

        // ◀️ NEW: Show/hide shift selection based on permission type
        cbType.setOnAction(e -> toggleShiftSelection());

        colName.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getEmployeeName()));
        colType.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getPermissionType()));
        colDate.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(String.valueOf(data.getValue().getPermissionDate())));
        colReason.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getReason()));
        colStatus.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getStatus()));

        // ◀️ NEW: Initially hide shift selection
        toggleShiftSelection();
    }

    // ◀️ NEW: Load available shifts from database
    private void loadAvailableShifts() {
        try {
            List<Map<String, Object>> shifts = service.getAvailableShifts();
            ObservableList<String> shiftOptions = FXCollections.observableArrayList();

            for (Map<String, Object> shift : shifts) {
                String shiftName = shift.get("shiftName") + " (" + shift.get("startTime") + " - " + shift.get("endTime") + ")";
                shiftOptions.add(shift.get("shiftId") + ":" + shiftName);
            }

            cbShift.setItems(shiftOptions);
        } catch (SQLException e) {
            showAlert("Error", "Failed to load shifts: " + e.getMessage());
        }
    }

    // ◀️ NEW: Show/hide shift selection based on permission type
    private void toggleShiftSelection() {
        boolean isShiftSwap = "ShiftSwap".equals(cbType.getValue());
        cbShift.setVisible(isShiftSwap);

        // Hide time fields for ShiftSwap
        if (isShiftSwap) {
            txtStartTime.setVisible(false);
            txtEndTime.setVisible(false);
            txtHours.setVisible(false);
        } else {
            txtStartTime.setVisible(true);
            txtEndTime.setVisible(true);
            txtHours.setVisible(true);
        }
    }

    // 🔹 Add Permission handler
    @FXML
    public void onAddPermission() {
        try {
            if (txtEmployeeId.getText().isEmpty() || dpDate.getValue() == null || cbType.getValue() == null) {
                showAlert("Validation Error", "Please fill all required fields (Employee ID, Date, Type).");
                return;
            }

            // ◀️ NEW: Validation for ShiftSwap
            if ("ShiftSwap".equals(cbType.getValue()) && cbShift.getValue() == null) {
                showAlert("Validation Error", "Please select a shift for swap.");
                return;
            }

            Permission p = new Permission();
            p.setEmployeeId(Integer.parseInt(txtEmployeeId.getText()));
            p.setPermissionDate(java.sql.Date.valueOf(dpDate.getValue()));
            p.setPermissionType(cbType.getValue());

            if (!txtStartTime.getText().isEmpty()) {
                p.setStartTime(Time.valueOf(LocalTime.parse(txtStartTime.getText())));
            }
            if (!txtEndTime.getText().isEmpty()) {
                p.setEndTime(Time.valueOf(LocalTime.parse(txtEndTime.getText())));
            }
            if (!txtHours.getText().isEmpty()) {
                p.setHoursRequested(Double.parseDouble(txtHours.getText()));
            }
            p.setReason(txtReason.getText());

            // ◀️ NEW: Handle ShiftSwap additional info
            if ("ShiftSwap".equals(cbType.getValue()) && cbShift.getValue() != null) {
                String selectedShift = cbShift.getValue();
                String shiftId = selectedShift.split(":")[0]; // Extract shift_id
                p.setAdditionalInfo(shiftId);

                // Enhance reason to include shift info
                String enhancedReason = p.getReason() + " [Requested Shift: " + selectedShift.substring(selectedShift.indexOf(":") + 1) + "]";
                p.setReason(enhancedReason);
            }

            service.addPermission(p);
            showAlert("Success", "Permission added successfully!");

            clearAddForm();
            onSearch(); // Refresh table
        } catch (Exception e) {
            showAlert("Error", e.getMessage());
        }
    }

    private void clearAddForm() {
        txtEmployeeId.clear();
        dpDate.setValue(null);
        cbType.setValue(null);
        txtStartTime.clear();
        txtEndTime.clear();
        txtHours.clear();
        txtReason.clear();
        cbShift.setValue(null); // ◀️ NEW
        toggleShiftSelection(); // ◀️ NEW: Reset visibility
    }

    // 🔹 Search
    @FXML
    public void onSearch() {
        try {
            List<Permission> list = service.searchPermissions(txtSearch.getText().trim());
            ObservableList<Permission> obs = FXCollections.observableArrayList(list);
            tblPermissions.setItems(obs);
        } catch (SQLException e) {
            showAlert("Error", e.getMessage());
        }
    }

    // 🔹 Approve / Reject
    @FXML
    public void onApprove() {
        Permission selected = tblPermissions.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert("Warning", "Select a permission first."); return; }

        try {
            // TODO: Replace with actual logged-in role
            service.approvePermission(selected.getPermissionId(), "DirectManager");
            onSearch();
        } catch (SQLException e) {
            showAlert("Error", e.getMessage());
        }
    }

    @FXML
    public void onReject() {
        Permission selected = tblPermissions.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert("Warning", "Select a permission first."); return; }

        try {
            service.rejectPermission(selected.getPermissionId());
            onSearch();
        } catch (SQLException e) {
            showAlert("Error", e.getMessage());
        }
    }

    private void showAlert(String title, String msg) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}