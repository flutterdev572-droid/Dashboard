package app.models;

import java.time.LocalDate;

public class VacationRequest {
    private int requestId;
    private int employeeId;
    private String employeeName;
    private String vacationType;
    private LocalDate startDate;
    private LocalDate endDate;
    private int totalDays;
    private String reason;
    private boolean directManagerApproved;
    private boolean factoryManagerApproved;
    private boolean hrApproved;
    private String status;
    private LocalDate createdDate;
    private String notes;

    public VacationRequest() {}

    public VacationRequest(int employeeId, String employeeName, String vacationType,
                           LocalDate startDate, LocalDate endDate, String reason) {
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.vacationType = vacationType;
        this.startDate = startDate;
        this.endDate = endDate;
        this.reason = reason;
        this.totalDays = calculateTotalDays();
        this.status = "Pending";
        this.createdDate = LocalDate.now();
        this.directManagerApproved = false;
        this.factoryManagerApproved = false;
        this.hrApproved = false;
    }

    private int calculateTotalDays() {
        if (startDate == null || endDate == null) return 0;
        // Calculate days between (exclusive) and add 1 to include both start and end dates
        long daysBetween = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate);
        return (int) daysBetween + 1;
    }

    // Getters and Setters
    public int getRequestId() { return requestId; }
    public void setRequestId(int requestId) { this.requestId = requestId; }

    public int getEmployeeId() { return employeeId; }
    public void setEmployeeId(int employeeId) { this.employeeId = employeeId; }

    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }

    public String getVacationType() { return vacationType; }
    public void setVacationType(String vacationType) { this.vacationType = vacationType; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
        this.totalDays = calculateTotalDays();
    }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
        this.totalDays = calculateTotalDays();
    }

    public int getTotalDays() { return totalDays; }
    public void setTotalDays(int totalDays) { this.totalDays = totalDays; }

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

    public LocalDate getCreatedDate() { return createdDate; }
    public void setCreatedDate(LocalDate createdDate) { this.createdDate = createdDate; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public boolean isFullyApproved() {
        return directManagerApproved && factoryManagerApproved && hrApproved;
    }

    @Override
    public String toString() {
        return "VacationRequest{" +
                "requestId=" + requestId +
                ", employeeId=" + employeeId +
                ", employeeName='" + employeeName + '\'' +
                ", vacationType='" + vacationType + '\'' +
                ", startDate=" + startDate +
                ", endDate=" + endDate +
                ", totalDays=" + totalDays +
                ", status='" + status + '\'' +
                ", fullyApproved=" + isFullyApproved() +
                '}';
    }
}