package app.models;

import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;

public class Permission {
    private int permissionId;
    private int employeeId;
    private String employeeName; // from Employees table (JOIN)
    private Date permissionDate;
    private String permissionType; // LateArrival / EarlyLeave
    private Time startTime;
    private Time endTime;
    private double hoursRequested;
    private String reason;
    private boolean directManagerApproved;
    private boolean factoryManagerApproved;
    private boolean hrApproved;
    private String status;
    private Timestamp createdDate;
    private String additionalInfo; // ◀️ NEW: for ShiftSwap (stores shift_id)


    // --- Getters & Setters ---
    public int getPermissionId() { return permissionId; }
    public void setPermissionId(int permissionId) { this.permissionId = permissionId; }

    public int getEmployeeId() { return employeeId; }
    public void setEmployeeId(int employeeId) { this.employeeId = employeeId; }

    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }

    public Date getPermissionDate() { return permissionDate; }
    public void setPermissionDate(Date permissionDate) { this.permissionDate = permissionDate; }

    public String getPermissionType() { return permissionType; }
    public void setPermissionType(String permissionType) { this.permissionType = permissionType; }

    public Time getStartTime() { return startTime; }
    public void setStartTime(Time startTime) { this.startTime = startTime; }

    public Time getEndTime() { return endTime; }
    public void setEndTime(Time endTime) { this.endTime = endTime; }

    public double getHoursRequested() { return hoursRequested; }
    public void setHoursRequested(double hoursRequested) { this.hoursRequested = hoursRequested; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public boolean isDirectManagerApproved() { return directManagerApproved; }
    public void setDirectManagerApproved(boolean directManagerApproved) { this.directManagerApproved = directManagerApproved; }

    public boolean isFactoryManagerApproved() { return factoryManagerApproved; }
    public void setFactoryManagerApproved(boolean factoryManagerApproved) { this.factoryManagerApproved = factoryManagerApproved; }

    public boolean isHrApproved() { return hrApproved; }
    public void setHrApproved(boolean hrApproved) { this.hrApproved = hrApproved; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Timestamp getCreatedDate() { return createdDate; }
    public void setCreatedDate(Timestamp createdDate) { this.createdDate = createdDate; }
    public String getAdditionalInfo() { return additionalInfo; }
    public void setAdditionalInfo(String additionalInfo) { this.additionalInfo = additionalInfo; }
}
