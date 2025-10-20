package app.controllers;

import app.models.Department;
import app.services.DepartmentService;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class DepartmentController {

    @FXML private TableView<Department> deptTable;
    @FXML private TableColumn<Department, Number> colId;
    @FXML private TableColumn<Department, String> colName;
    @FXML private TextField txtDeptName;
    @FXML private Label lblStatus;

    private final DepartmentService deptService = new DepartmentService();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(data ->
                new javafx.beans.property.SimpleIntegerProperty(data.getValue().getDepartmentId()));
        colName.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(data.getValue().getDepartmentName()));
        loadDepartments();
    }

    private void loadDepartments() {
        ObservableList<Department> list = deptService.getAllDepartments();
        deptTable.setItems(list);
    }

    @FXML
    private void handleAdd() {
        String name = txtDeptName.getText();
        if (name == null || name.isEmpty()) {
            lblStatus.setText("Name required");
            return;
        }
        Department d = new Department();
        d.setDepartmentName(name);
        deptService.addDepartment(d);
        lblStatus.setText("Added.");
        loadDepartments();
        txtDeptName.clear();
    }

    @FXML
    private void handleUpdate() {
        Department sel = deptTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            lblStatus.setText("Select department.");
            return;
        }
        String name = txtDeptName.getText();
        if (name == null || name.isEmpty()) {
            lblStatus.setText("Name required");
            return;
        }
        sel.setDepartmentName(name);
        deptService.updateDepartment(sel);
        lblStatus.setText("Updated.");
        loadDepartments();
        txtDeptName.clear();
    }

    @FXML
    private void handleDelete() {
        Department sel = deptTable.getSelectionModel().getSelectedItem();
        if (sel == null) {
            lblStatus.setText("Select department.");
            return;
        }
        deptService.deleteDepartment(sel.getDepartmentId());
        lblStatus.setText("Deleted.");
        loadDepartments();
    }
}
