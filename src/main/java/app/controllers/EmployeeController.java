package app.controllers;

import app.models.Employee;
import app.services.EmployeeService;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.sql.Date;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

public class EmployeeController {

    @FXML private TableView<Employee> employeeTable;
    @FXML private TableColumn<Employee, Integer> colId;
    @FXML private TableColumn<Employee, String> colName, colEmail, colPhone, colRole, colShift;
    @FXML private TableColumn<Employee, Date> colHireDate;
    @FXML private TableColumn<Employee, Double> colSalary;

    @FXML private TextField txtName, txtEmail, txtPhone, txtSalary;
    @FXML private PasswordField txtPassword;
    @FXML private ComboBox<String> cbRole;
    @FXML private ComboBox<String> cbDepartment;
    @FXML private ComboBox<String> cbManager;
    @FXML private ComboBox<String> cbShift;
    @FXML private DatePicker dpHireDate;
    @FXML private Label lblStatus;

    private ObservableList<Employee> employeeList = FXCollections.observableArrayList();
    private final EmployeeService employeeService = new EmployeeService();

    private Map<String, Integer> departmentMap = new HashMap<>();
    private Map<String, Integer> shiftMap = new HashMap<>();

    @FXML
    public void initialize() {
        setupTableColumns();
        loadRoles();
        loadDepartments();
        loadManagers();
        loadShifts();
        loadEmployees();
        setupTableSelection();
    }

    private void setupTableSelection() {
        employeeTable.setRowFactory(tv -> {
            TableRow<Employee> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 1) {
                    if (row.isEmpty()) {
                        clearForm();
                        employeeTable.getSelectionModel().clearSelection();
                        lblStatus.setText("Ready to add new employee...");
                    } else {
                        Employee emp = row.getItem();
                        if (emp != null) {
                            loadEmployeeIntoForm(emp);
                            lblStatus.setText("Editing employee: " + emp.getName());
                        }
                    }
                }
            });
            return row;
        });
    }

    private void setupTableColumns() {
        colId.setCellValueFactory(cell -> new SimpleIntegerProperty(cell.getValue().getEmployeeId()).asObject());
        colName.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getName()));
        colEmail.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getEmail()));
        colPhone.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getPhone()));
        colRole.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getRole()));
        colHireDate.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getHireDate()));
        colSalary.setCellValueFactory(cell -> new SimpleDoubleProperty(cell.getValue().getSalary()).asObject());

        // 🔹 Display shift name in dashboard/table
        if (colShift != null) {
            colShift.setCellValueFactory(cell -> new SimpleStringProperty(
                    cell.getValue().getShiftTitle() != null ? cell.getValue().getShiftTitle() : "N/A"
            ));
        }
    }

    private void loadRoles() {
        cbRole.setItems(FXCollections.observableArrayList(
                "Worker", "DepartmentManager", "FactoryManager", "CEO","Engineer","institution"
        ));
    }

    private void loadDepartments() {
        try {
            Map<Integer, String> departments = employeeService.getAllDepartments();
            departmentMap.clear();

            ObservableList<String> departmentNames = FXCollections.observableArrayList();
            for (Map.Entry<Integer, String> entry : departments.entrySet()) {
                departmentNames.add(entry.getValue());
                departmentMap.put(entry.getValue(), entry.getKey());
            }

            cbDepartment.setItems(departmentNames);
        } catch (SQLException e) {
            e.printStackTrace();
            lblStatus.setText("Failed to load departments: " + e.getMessage());
            cbDepartment.setItems(FXCollections.observableArrayList());
        }
    }

    private void loadManagers() {
        try {
            Map<Integer, String> managers = employeeService.getAllManagers();
            ObservableList<String> managerNames = FXCollections.observableArrayList();
            managerNames.add("No Manager");

            for (Map.Entry<Integer, String> entry : managers.entrySet()) {
                managerNames.add(entry.getValue());
            }

            cbManager.setItems(managerNames);
        } catch (SQLException e) {
            e.printStackTrace();
            lblStatus.setText("Failed to load managers.");
            cbManager.setItems(FXCollections.observableArrayList("No Manager"));
        }
    }

    private void loadShifts() {
        try {
            Map<Integer, String> shifts = employeeService.getAllShifts();
            shiftMap.clear();

            ObservableList<String> shiftNames = FXCollections.observableArrayList();
            for (Map.Entry<Integer, String> entry : shifts.entrySet()) {
                shiftNames.add(entry.getValue());
                shiftMap.put(entry.getValue(), entry.getKey());
            }

            cbShift.setItems(shiftNames);
            lblStatus.setText("Loaded " + shifts.size() + " shifts.");
        } catch (SQLException e) {
            e.printStackTrace();
            lblStatus.setText("Failed to load shifts: " + e.getMessage());
            cbShift.setItems(FXCollections.observableArrayList());
        }
    }

    private void loadEmployeeIntoForm(Employee emp) {
        txtName.setText(emp.getName());
        txtEmail.setText(emp.getEmail());
        txtPhone.setText(emp.getPhone());
        cbRole.setValue(emp.getRole());
        dpHireDate.setValue(emp.getHireDate() != null ? emp.getHireDate().toLocalDate() : null);
        txtSalary.setText(String.valueOf(emp.getSalary()));

        try {
            if (emp.getDepartmentId() > 0) {
                String deptName = employeeService.getDepartmentNameById(emp.getDepartmentId());
                cbDepartment.setValue(deptName);
            } else cbDepartment.setValue(null);

            if (emp.getManagerId() != null && emp.getManagerId() > 0) {
                String managerName = employeeService.getEmployeeNameById(emp.getManagerId());
                cbManager.setValue(managerName);
            } else cbManager.setValue("No Manager");

            if (emp.getShiftId() != null && emp.getShiftId() > 0) {
                String shiftName = employeeService.getShiftNameById(emp.getShiftId());
                cbShift.setValue(shiftName);
            } else cbShift.setValue(null);
        } catch (SQLException e) {
            cbDepartment.setValue(null);
            cbManager.setValue("No Manager");
            cbShift.setValue(null);
        }

        txtPassword.clear();
    }

    private void loadEmployees() {
        employeeList.clear();
        try {
            // 🔹 load with join to get shift name
            employeeList.addAll(employeeService.getAllEmployeesWithShift());
            employeeTable.setItems(employeeList);
        } catch (SQLException e) {
            e.printStackTrace();
            lblStatus.setText("Failed to load employees.");
        }
    }

    @FXML
    private void handleAdd() {
        try {
            if (txtName.getText().isEmpty() || cbRole.getValue() == null ||
                    dpHireDate.getValue() == null || txtSalary.getText().isEmpty() ||
                    cbDepartment.getValue() == null || txtPassword.getText().isEmpty() ||
                    cbShift.getValue() == null) {
                lblStatus.setText("Please fill all required fields.");
                return;
            }

            Employee emp = new Employee();
            emp.setName(txtName.getText());
            emp.setEmail(txtEmail.getText());
            emp.setPhone(txtPhone.getText());
            emp.setRole(cbRole.getValue());
            emp.setHireDate(Date.valueOf(dpHireDate.getValue()));
            emp.setSalary(Double.parseDouble(txtSalary.getText()));

            String selectedDept = cbDepartment.getValue();
            emp.setDepartmentId(departmentMap.get(selectedDept));

            String selectedManager = cbManager.getValue();
            if (selectedManager != null && !selectedManager.equals("No Manager")) {
                Integer managerId = employeeService.getManagerIdByName(selectedManager);
                emp.setManagerId(managerId);
            } else emp.setManagerId(null);

            String selectedShift = cbShift.getValue();
            if (selectedShift != null && shiftMap.containsKey(selectedShift)) {
                emp.setShiftId(shiftMap.get(selectedShift));
                emp.setShiftTitle(selectedShift);
            }

            emp.setPassword(txtPassword.getText());
            employeeService.addEmployee(emp);
            lblStatus.setText("Employee added successfully!");
            clearForm();
            loadEmployees();
            employeeTable.getSelectionModel().clearSelection();

        } catch (SQLException e) {
            e.printStackTrace();
            lblStatus.setText("Error adding employee: " + e.getMessage());
        } catch (NumberFormatException e) {
            lblStatus.setText("Please enter a valid salary.");
        }
    }

    @FXML
    private void handleUpdate() {
        Employee selected = employeeTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            lblStatus.setText("Select an employee to update.");
            return;
        }

        try {
            selected.setName(txtName.getText());
            selected.setEmail(txtEmail.getText());
            selected.setPhone(txtPhone.getText());
            selected.setRole(cbRole.getValue());
            selected.setHireDate(Date.valueOf(dpHireDate.getValue()));
            selected.setSalary(Double.parseDouble(txtSalary.getText()));

            String selectedDept = cbDepartment.getValue();
            if (selectedDept != null && departmentMap.containsKey(selectedDept)) {
                selected.setDepartmentId(departmentMap.get(selectedDept));
            }

            String selectedShift = cbShift.getValue();
            if (selectedShift != null && shiftMap.containsKey(selectedShift)) {
                selected.setShiftId(shiftMap.get(selectedShift));
                selected.setShiftTitle(selectedShift);
            }

            if (!txtPassword.getText().isEmpty()) {
                selected.setPassword(txtPassword.getText());
            }

            employeeService.updateEmployee(selected);
            lblStatus.setText("Employee updated successfully!");
            loadEmployees();
        } catch (SQLException e) {
            e.printStackTrace();
            lblStatus.setText("Error updating employee.");
        } catch (NumberFormatException e) {
            lblStatus.setText("Please enter a valid salary.");
        }
    }

    @FXML
    private void handleDelete() {
        Employee selected = employeeTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            lblStatus.setText("Select an employee to delete.");
            return;
        }
        try {
            employeeService.deleteEmployee(selected.getEmployeeId());
            lblStatus.setText("Employee deleted successfully!");
            clearForm();
            loadEmployees();
            employeeTable.getSelectionModel().clearSelection();
        } catch (SQLException e) {
            e.printStackTrace();
            lblStatus.setText("Error deleting employee.");
        }
    }

    private void clearForm() {
        txtName.clear();
        txtEmail.clear();
        txtPhone.clear();
        txtSalary.clear();
        txtPassword.clear();
        cbRole.setValue(null);
        cbDepartment.setValue(null);
        cbManager.setValue("No Manager");
        cbShift.setValue(null);
        dpHireDate.setValue(null);
    }
}
