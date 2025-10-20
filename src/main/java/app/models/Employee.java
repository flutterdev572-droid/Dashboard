package app.models;

import java.sql.Date;

public class Employee {
    private int id;
    private String name;
    private String email;
    private String phone;
    private String role;
    private int departmentId;
    private Integer managerId;
    private String password;
    private Date hireDate;
    private double salary;

    // 🔹 New fields for shift
    private Integer shiftId;
    private String shiftTitle; // for dashboard/display

    public Employee() {}

    // Full constructor (with shift)
    public Employee(int id, String name, String email, String phone, String role,
                    int departmentId, Integer managerId, String password,
                    Date hireDate, double salary, Integer shiftId, String shiftTitle) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.departmentId = departmentId;
        this.managerId = managerId;
        this.password = password;
        this.hireDate = hireDate;
        this.salary = salary;
        this.shiftId = shiftId;
        this.shiftTitle = shiftTitle;
    }

    // Constructor used in some controllers (simplified)
    public Employee(int id, String name, String email, String phone, String role,
                    Date hireDate, double salary) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.hireDate = hireDate;
        this.salary = salary;
    }

    // Getter/Setter for employeeId (alias for id)
    public int getEmployeeId() { return id; }
    public void setEmployeeId(int id) { this.id = id; }

    // Existing getters/setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public int getDepartmentId() { return departmentId; }
    public void setDepartmentId(int departmentId) { this.departmentId = departmentId; }

    public Integer getManagerId() { return managerId; }
    public void setManagerId(Integer managerId) { this.managerId = managerId; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public Date getHireDate() { return hireDate; }
    public void setHireDate(Date hireDate) { this.hireDate = hireDate; }

    public double getSalary() { return salary; }
    public void setSalary(double salary) { this.salary = salary; }

    // 🔹 Getter & Setter for Shift ID
    public Integer getShiftId() { return shiftId; }
    public void setShiftId(Integer shiftId) { this.shiftId = shiftId; }

    // 🔹 Getter & Setter for Shift Title
    public String getShiftTitle() { return shiftTitle; }
    public void setShiftTitle(String shiftTitle) { this.shiftTitle = shiftTitle; }

    @Override
    public String toString() {
        return name + (shiftTitle != null ? " - " + shiftTitle : "");
    }
}
