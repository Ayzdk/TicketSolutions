package com.example.fxample;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.io.IOException;

public class TechnicianDashboardController {

    private Stage stage;
    private Scene scene;
    private FXMLLoader fxmlLoader;

    @FXML
    private Text welcomeUser;

    @FXML
    private Text YourTicket;

    @FXML
    private Text PendingTicket;

    @FXML
    private Text ResolvedTicket;

    @FXML
    private Text UnresolvedTicket;

    @FXML
    private LineChart<String, Number> ticketChart;

    @FXML
    private void initialize() {
        welcomeUser.setText(UserOnline.getFullname());
        refreshDashboard();
    }

    // loads the tickets this technician processed and updates the numbers + the chart
    private void refreshDashboard() {
        try {
            DashboardStats stats = DashboardStats.forTechnician(UserOnline.getFullname());

            YourTicket.setText("Your Ticket: " + stats.getTotal());
            PendingTicket.setText("Pending Ticket: " + stats.getPending());
            ResolvedTicket.setText("Resolved Ticket: " + stats.getResolved());
            UnresolvedTicket.setText("Unresolved Ticket: " + stats.getUnresolved());   // shared pool

            stats.fillChart(ticketChart, false);   // tickets he resolved per day
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void Refresh(ActionEvent event) {
        refreshDashboard();
    }

    @FXML
    private void TicketOverviewButton(ActionEvent event) throws IOException {
        Navigation.go(event, "TechnicianOverview.fxml");
    }

    @FXML
    private void TicketHistoryButton(ActionEvent event) throws IOException {
        Navigation.go(event, "TechnicianHistory.fxml");
    }

    @FXML
    private void onLogout(ActionEvent event) throws IOException {
        UserOnline.logout();   // offline in the database + hands pending tickets to someone else + forget the user

        Navigation.go(event, "Login.fxml");
    }
}