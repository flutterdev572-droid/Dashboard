package app.controllers;

import app.db.DatabaseConnection;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.net.URL;

public class DashboardController {

    @FXML private BorderPane rootPane;
    @FXML private Label lblDbStatus; // Connection status indicator

    // Navigation buttons
    @FXML private Button btnEmployees;
    @FXML private Button btnDepartments;
    @FXML private Button btnAttendance;
    @FXML private Button btnPayroll;
    @FXML private Button btnBonus;
    @FXML private Button btnOvertime;
    @FXML private Button btnVacations;
    @FXML private Button btnPermissions;

    private Button currentSelected; // track selected button


    @FXML
    public void initialize() {
        // Test and display database connection status
        updateConnectionStatus();

        // Optional: Auto-refresh status every 30 seconds
        setupConnectionMonitor();

        // Default: highlight first tab (or none if you want just logo showing)
        // setSelectedButton(btnEmployees);
    }

    /**
     * Helper: highlight selected nav button
     */
    private void setSelectedButton(Button button) {
        if (currentSelected != null) {
            currentSelected.getStyleClass().remove("selected");
        }
        if (!button.getStyleClass().contains("selected")) {
            button.getStyleClass().add("selected");
        }
        currentSelected = button;
    }

    /**
     * Test database connection and update status label
     */
    private void updateConnectionStatus() {
        new Thread(() -> {
            String status = DatabaseConnection.testConnection();

            // Update UI on JavaFX Application Thread
            Platform.runLater(() -> {
                lblDbStatus.setText(status);

                if (status.startsWith("✅")) {
                    lblDbStatus.setTextFill(Color.GREEN);
                } else if (status.startsWith("⚠️")) {
                    lblDbStatus.setTextFill(Color.ORANGE);
                } else if (status.startsWith("❌")) {
                    lblDbStatus.setTextFill(Color.RED);
                }

                lblDbStatus.setTooltip(new javafx.scene.control.Tooltip(
                        "Database: Chemtech_management\nHost: 16.0.1000.6\n" + status
                ));
            });
        }).start();
    }

    private void setupConnectionMonitor() {
        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(
                        javafx.util.Duration.seconds(30),
                        e -> updateConnectionStatus()
                )
        );
        timeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        timeline.play();
    }

    // === NAVIGATION ===
    @FXML
    public void openEmployees() {
        setSelectedButton(btnEmployees);
        loadView("/ui/employee.fxml");
    }

    @FXML
    public void openDepartments() {
        setSelectedButton(btnDepartments);
        loadView("/ui/departments.fxml");
    }

    @FXML
    private void openAttendance() {
        setSelectedButton(btnAttendance);
        loadView("/ui/AttendanceView.fxml");
    }

    @FXML
    private void openPayroll() {
        setSelectedButton(btnPayroll);
        loadView("/ui/PayrollView.fxml");
    }

    @FXML
    private void openBonusDeduction() {
        setSelectedButton(btnBonus);
        loadView("/ui/BonusDeductionView.fxml");
    }

    @FXML
    private void openOvertimeLateness() {
        setSelectedButton(btnOvertime);
        loadView("/ui/overtime_lateness.fxml");
    }

    @FXML
    private void openVacations() {
        setSelectedButton(btnVacations);
        loadView("/ui/vacation_requests.fxml");
    }


    @FXML
    private void openPermissions() {
        setSelectedButton(btnPermissions);
        loadView("/ui/PermissionView.fxml");
    }


    @FXML
    public void refreshConnectionStatus() {
        updateConnectionStatus();
    }

    @FXML
    private void returnToDashboard(MouseEvent event) {
        try {
            // Reload the original dashboard FXML to restore logo and layout
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/dashboard.fxml"));
            Parent dashboardView = loader.load();

            // Replace the entire rootPane content with the fresh dashboard
            rootPane.getScene().setRoot(dashboardView);

        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("Error returning to Dashboard: " + e.getMessage());
        }
    }


    private void loadView(String fxmlPath) {
        try {
            System.out.println("Loading FXML: " + fxmlPath);

            URL fxmlUrl = getClass().getResource(fxmlPath);
            if (fxmlUrl == null) {
                fxmlUrl = getClass().getClassLoader().getResource(fxmlPath);
            }

            if (fxmlUrl == null) {
                System.err.println("FXML file not found: " + fxmlPath);
                return;
            }

            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Parent view = loader.load();
            rootPane.setCenter(view);

        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("Error loading FXML: " + fxmlPath);
            System.err.println("Error message: " + e.getMessage());
        }
    }
}
