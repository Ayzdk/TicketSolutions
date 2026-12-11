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
import java.util.List;

public class TechnicianHistoryController {

    private Stage stage;
    private Scene scene;
    private FXMLLoader fxmlLoader;

    @FXML
    private Text welcomeUser;

    @FXML
    private TableView<Ticket> ticketTable;

    private final ObservableList<Ticket> ticketList = FXCollections.observableArrayList();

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

        //date resolved
        dateResolvedColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getDateResolved())
        );

        //student id
        studentIdColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getStudentId())
        );

        //ticket id
        ticketIdColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(String.format("TCK %04d", cell.getValue().getTicketId()))
        );

        //name
        nameColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getFullName())
        );

        //priority
        priorityColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getPriority())
        );

        //category
        categoryColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getCategory())
        );

        //status
        statusColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getStatus())
        );

        //device
        deviceColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getDeviceName())
        );

        //technician
        technicianColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getAssignedTo())
        );

        //room
        roomColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getRoom())
        );

        //unit
        unitColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getUnit())
        );

        //repair time
        repairTimeColumn.setCellValueFactory(
                cell -> new SimpleIntegerProperty(cell.getValue().getRepairTime()).asObject()
        );

        //date submitted
        dateSubmittedColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getDateSubmitted())
        );

        ticketTable.setItems(ticketList);

        welcomeUser.setText(UserOnline.getFullname());

        refreshHistory();
    }

    // loads every resolved ticket (shared by all technicians), newest first
    private void refreshHistory() {
        try {
            TicketManager manager = new TicketManager();

            List<Ticket> history = manager.loadResolvedHistory();

            ticketList.setAll(history);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void TicketDashboardButton(ActionEvent event) throws IOException {
        Navigation.go(event, "TechnicianDashboard.fxml");
    }

    @FXML
    private void TicketOverviewButton(ActionEvent event) throws IOException {
        Navigation.go(event, "TechnicianOverview.fxml");
    }

    @FXML
    private void Refresh(ActionEvent event) throws IOException {
        refreshHistory();
    }
}