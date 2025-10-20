package app.models;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Duration;

public class AttendanceRecord {
    private int attendanceId;
    private int employeeId;
    private String employeeName;
    private LocalDate date;
    private LocalTime checkIn;
    private LocalTime checkOut;
    private String status;
    private String remarks;
    private Integer vacationRequestId;
    private boolean vacation;
    private String permissionType;
    private Double permissionHours;
    // Overtime fields
    private double overtimeHours;
    private double overtimeMoney;
    private Integer permissionId;

    public AttendanceRecord() {}

    public AttendanceRecord(int employeeId, String employeeName, LocalDate date,
                            LocalTime checkIn, LocalTime checkOut, String status ) {
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.date = date;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.status = status;

        calculateOvertime();
        setVacationBasedOnStatus();
    }
    public Integer getPermissionId() { return permissionId; }
    public void setPermissionId(Integer permissionId) { this.permissionId = permissionId; }
    public String getPermissionType() { return permissionType; }
    public void setPermissionType(String permissionType) { this.permissionType = permissionType; }

    public Double getPermissionHours() { return permissionHours; }
    public void setPermissionHours(Double permissionHours) { this.permissionHours = permissionHours; }
    // --- Getters & Setters ---
    public int getAttendanceId() { return attendanceId; }
    public void setAttendanceId(int attendanceId) { this.attendanceId = attendanceId; }

    public int getEmployeeId() { return employeeId; }
    public void setEmployeeId(int employeeId) { this.employeeId = employeeId; }

    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public LocalTime getCheckIn() { return checkIn; }
    public void setCheckIn(LocalTime checkIn) { this.checkIn = checkIn; }

    public LocalTime getCheckOut() { return checkOut; }
    public void setCheckOut(LocalTime checkOut) { this.checkOut = checkOut; }

    public String getStatus() { return status; }
    public void setStatus(String status) {
        this.status = status;
        setVacationBasedOnStatus();
    }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public Integer getVacationRequestId() { return vacationRequestId; }
    public void setVacationRequestId(Integer vacationRequestId) { this.vacationRequestId = vacationRequestId; }

    public boolean isVacation() { return vacation; }
    public void setVacation(boolean vacation) { this.vacation = vacation; }

    public double getOvertimeHours() { return overtimeHours; }
    public double getOvertimeMoney() { return overtimeMoney; }
    public void setOvertimeMoney(double overtimeMoney) { this.overtimeMoney = overtimeMoney; }

    // --- Helper methods ---
    public double getWorkedHours() {
        if (checkIn != null && checkOut != null) {
            return Duration.between(checkIn, checkOut).toMinutes() / 60.0;
        }
        return 0.0;
    }

    public void calculateOvertime() {
        if (checkOut != null) {
            LocalTime workEnd = LocalTime.of(16, 0); // 4 PM
            overtimeHours = checkOut.isAfter(workEnd) ? Duration.between(workEnd, checkOut).toMinutes() / 60.0 : 0.0;
            double hourlyRate = 50; // Example rate, you can customize
            overtimeMoney = overtimeHours * hourlyRate;
        } else {
            overtimeHours = 0;
            overtimeMoney = 0;
        }
    }

    private void setVacationBasedOnStatus() {
        this.vacation = "On Vacation".equalsIgnoreCase(status) ||
                "Absent".equalsIgnoreCase(status) ||
                "Sick Leave".equalsIgnoreCase(status);
    }

    @Override
    public String toString() {
        return "AttendanceRecord{" +
                "employeeId=" + employeeId +
                ", employeeName='" + employeeName + '\'' +
                ", date=" + date +
                ", checkIn=" + checkIn +
                ", checkOut=" + checkOut +
                ", status='" + status + '\'' +
                ", remarks='" + remarks + '\'' +
                ", vacationRequestId=" + vacationRequestId +
                ", vacation=" + vacation +
                ", overtimeHours=" + overtimeHours +
                ", overtimeMoney=" + overtimeMoney +
                '}';
    }
}
