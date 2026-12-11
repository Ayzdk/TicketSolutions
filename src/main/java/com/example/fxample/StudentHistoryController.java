package com.example.fxample;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.io.IOException;

public class StudentHistoryController {

    private Stage stage;
    private Scene scene;
    private FXMLLoader fxmlLoader;

    @FXML
    private Text welcomeUser;

    @FXML
    private TableView<Ticket> ticketTable;

    private ObservableList<Ticket> historyList = FXCollections.observableArrayList();

    @FXML
    private TableColumn<Ticket, String> dateResolvedColumn;

    @FXML
    private TableColumn<Ticket, String> studentIdColumn;

    @FXML
    private TableColumn<Ticket, String> ticketIdColumn;

    @FXML
    private TableColumn<Ticket, String> nameColumn;

    @FXML
    private TableColumn<Ticket, String> priorityColumn;

    @FXML
    private TableColumn<Ticket, String> categoryColumn;

    @FXML
    private TableColumn<Ticket, String> statusColumn;

    @FXML
    private TableColumn<Ticket, String> deviceColumn;

    @FXML
    private TableColumn<Ticket, String> technicianColumn;

    @FXML
    private TableColumn<Ticket, String> roomColumn;

    @FXML
    private TableColumn<Ticket, String> unitColumn;

    @FXML
    private TableColumn<Ticket, Integer> repairTimeColumn;

    @FXML
    private TableColumn<Ticket, String> dateSubmittedColumn;

    @FXML
    private void initialize() {

        dateResolvedColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getDateResolved())
        );

        studentIdColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getStudentId())
        );

        ticketIdColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(String.format("TCK %04d", cell.getValue().getTicketId()))
        );

        nameColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getFullName())
        );

        priorityColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getPriority())
        );

        categoryColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getCategory())
        );

        statusColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getStatus())
        );

        deviceColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getDeviceName())
        );

        technicianColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getAssignedTo())
        );

        roomColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getRoom())
        );

        unitColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getUnit())
        );

        repairTimeColumn.setCellValueFactory(
                cell -> new SimpleIntegerProperty(cell.getValue().getRepairTime()).asObject()
        );

        dateSubmittedColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getDateSubmitted())
        );

        ticketTable.setItems(historyList); //sets the observable arraylist of history

        welcomeUser.setText(UserOnline.getFullname());

        refreshHistory(); //reloads the whole arraylist but this time loads the history
    }

    @FXML
    private void refreshHistory() {
        try {
            TicketManager manager = new TicketManager();
            // it is possible with this ->
            // only the logged-in student's own resolved tickets (filtered in the SQL query)
            historyList.setAll(manager.loadHistory(UserOnline.getStudentID()));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void Refresh(ActionEvent event) {
        refreshHistory();
    }

    @FXML
    private void TicketDashboardButton(ActionEvent event) throws IOException {
        Navigation.go(event, "StudentDashboard.fxml");
    }

    @FXML
    private void TicketOverviewButton(ActionEvent event) throws IOException {
        Navigation.go(event, "StudentOverview.fxml");
    }
}