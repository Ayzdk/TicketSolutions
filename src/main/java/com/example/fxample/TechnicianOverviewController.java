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
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.scene.text.Text;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;

public class TechnicianOverviewController {

    private Stage stage;
    private Scene scene;
    private FXMLLoader fxmlLoader;

    @FXML
    private Text welcomeUser;

    @FXML
    private TableView<Ticket> ticketTable;

    private ObservableList<Ticket> ticketList = FXCollections.observableArrayList();


    @FXML
    private TableColumn<Ticket, Integer> queueColumn;

    @FXML
    private TableColumn<Ticket, String> ticketIdColumn;

    @FXML
    private TableColumn<Ticket, String> studentIdColumn; //username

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
    private TableColumn<Ticket, String> estimatedWaitingTimeColumn; //YET TO BE IMPLEMENTED

    @FXML
    private TableColumn<Ticket, String> dateSubmittedColumn;

    @FXML
    private TableColumn<Ticket, String> descriptionColumn;

    @FXML
    private Button resolveButton;

    @FXML
    private Button escalateButton;

    @FXML
    private Button takeButton;



    // shows 5 as "0005 mins"; anything that is not a number is shown as is
    private static String formatMins(String value) {
        try {
            return String.format("%04d mins", Integer.parseInt(value.trim()));
        } catch (Exception e) {
            return value;
        }
    }

    @FXML
    private void initialize(){

        resolveButton.disableProperty().bind(
                ticketTable.getSelectionModel().selectedItemProperty().isNull());

        escalateButton.disableProperty().bind(
                ticketTable.getSelectionModel().selectedItemProperty().isNull());

        // Take Ticket is only available when an Unresolved ticket is selected
        takeButton.disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                () -> {
                    Ticket t = ticketTable.getSelectionModel().getSelectedItem();
                    return t == null || !t.getStatus().equalsIgnoreCase(TicketManager.UNRESOLVED);
                },
                ticketTable.getSelectionModel().selectedItemProperty()));

        ticketTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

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

        //queue position
        queueColumn.setCellValueFactory(
                cell -> new SimpleIntegerProperty(cell.getValue().getQueue()).asObject()
        );

        //priority (already text in the database, sorted by importance instead of alphabetically)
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

        //estimated waiting time
        estimatedWaitingTimeColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(formatMins(cell.getValue().getWaitingTime()))
        );

        //date
        dateSubmittedColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getDateSubmitted())
        );

        //description (one line in the table, the full text opens on double-click)
        descriptionColumn.setCellValueFactory(
                cell -> new SimpleStringProperty(cell.getValue().getDescription().replace('\n', ' '))
        );

        ticketTable.setRowFactory(tv -> {
            TableRow<Ticket> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    showDescription(row.getItem());
                }
            });
            return row;
        });

        ticketTable.setItems(ticketList);

        welcomeUser.setText(UserOnline.getFullname());

        refreshTickets();
    }

    // shows the full description of a ticket in a small dialog
    private void showDescription(Ticket ticket) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Ticket description");
        alert.setHeaderText(String.format("TCK %04d  -  %s, %s %s",
                ticket.getTicketId(), ticket.getFullName(), ticket.getRoom(), ticket.getUnit()));

        String text = ticket.getDescription().isEmpty() ? "(no description was given)" : ticket.getDescription();
        TextArea area = new TextArea(text);
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(6);
        alert.getDialogPane().setContent(area);
        alert.initOwner(ticketTable.getScene().getWindow());
        alert.showAndWait();
    }

    @FXML
    private void TicketDashboardButton(ActionEvent event) throws IOException {
        Navigation.go(event, "TechnicianDashboard.fxml");
    }

    @FXML
    private void TicketHistoryButton(ActionEvent event) throws IOException{
        Navigation.go(event, "TechnicianHistory.fxml");
    }

    @FXML
    private void refreshTickets() {

        try {
            TicketManager manager = new TicketManager();

            List<Ticket> tickets = manager.loadScheduledTickets();

            // this is technicians own tickets + the shared Unresolved pool (every technician sees those)
            tickets.removeIf(t -> !UserOnline.getFullname().equals(t.getAssignedTo()) && !t.getStatus().equalsIgnoreCase(TicketManager.UNRESOLVED));

            // a technician who already tried a ticket never sees it again in the Unresolved pool
            tickets.removeIf(t -> t.getStatus().equalsIgnoreCase(TicketManager.UNRESOLVED)
                    && t.hasTried(UserOnline.getFullname()));

            // In Progress on top, then Pending in priority order, Unresolved pool last
            tickets.sort(Comparator.comparingInt(t -> {
                if (t.getStatus().equalsIgnoreCase("In Progress")) return 0;
                if (t.getStatus().equalsIgnoreCase(TicketManager.UNRESOLVED)) return 2;
                return 1;
            }));

            // renumber so this technician's queue goes 1, 2, 3...
            int pos = 1;
            for (Ticket t : tickets) {
                t.setQueue(pos++);
            }

            ticketList.setAll(tickets);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void OnResolveTicket(ActionEvent event) throws IOException {
        Ticket selected = ticketTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Please select a ticket from the table!");
            alert.showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Mark TCK "+ String.format("%04d", selected.getTicketId())+ " as resolved?",
                ButtonType.YES, ButtonType.NO);

        confirm.showAndWait().ifPresent(answer ->{

            if (answer == ButtonType.YES){
                try {
                    TicketManager manager = new TicketManager();
                    manager.resolveTicket(selected.getTicketId());

                    refreshTickets();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    @FXML
    private void OnEscalateTicket(ActionEvent event) throws IOException {
        Ticket selected = ticketTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Please select a ticket from the table!");
            alert.showAndWait();
            return;
        }

        // only your own tickets can be escalated (the Unresolved pool can only be resolved)
        if (!UserOnline.getFullname().equals(selected.getAssignedTo())) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "You can only escalate your own tickets.");
            alert.showAndWait();
            return;
        }

        FXMLLoader loader = new FXMLLoader(Application.class.getResource("Escalate.fxml"));
        Scene dialogScene = new Scene(loader.load());

        EscalateController controller = loader.getController();
        controller.setTicket(selected);

        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initOwner(((Node) event.getSource()).getScene().getWindow());
        dialog.setTitle("Escalate Ticket");
        dialog.setScene(dialogScene);
        dialog.showAndWait();

        // dialog closed -> show the new queue
        refreshTickets();
    }

    @FXML
    private void OnTakeTicket(ActionEvent event) {
        Ticket selected = ticketTable.getSelectionModel().getSelectedItem();

        if (selected == null || !selected.getStatus().equalsIgnoreCase(TicketManager.UNRESOLVED)) {
            return;
        }

        try {
            boolean taken = new TicketManager().takeUnresolvedTicket(selected.getTicketId(), UserOnline.getFullname());

            if (!taken) {
                new Alert(Alert.AlertType.INFORMATION, "Another technician already took this ticket.").showAndWait();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        refreshTickets();
    }

    @FXML
    private void Refresh(ActionEvent event) throws IOException{
        refreshTickets();
    }
}