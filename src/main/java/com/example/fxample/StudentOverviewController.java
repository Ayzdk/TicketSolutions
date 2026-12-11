package com.example.fxample;

import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TextArea;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.scene.control.TableView;
import javafx.scene.text.Text;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

public class    StudentOverviewController {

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
    private Button cancelButton;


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

        // Cancel is only clickable when one of the student's OWN tickets is selected
        cancelButton.disableProperty().bind(Bindings.createBooleanBinding(
                () -> {
                    Ticket t = ticketTable.getSelectionModel().getSelectedItem();
                    return t == null || !Objects.equals(t.getStudentId(), UserOnline.getStudentID());
                },
                ticketTable.getSelectionModel().selectedItemProperty()));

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
        Navigation.go(event, "StudentDashboard.fxml");
    }

    @FXML
    private void TicketHistoryButton(ActionEvent event) throws IOException{
        Navigation.go(event, "StudentHistory.fxml");
    }

    @FXML
    private void refreshTickets() {

        try {
            TicketManager manager = new TicketManager();

            // the queue numbers and waiting times are calculated over ALL tickets inside
            // loadScheduledTickets(), so filtering AFTER that keeps each ticket's real position
            // (e.g. a student may see only #3 and #7). Do NOT renumber here.
            List<Ticket> tickets = manager.loadScheduledTickets();

            tickets.removeIf(t -> !Objects.equals(t.getStudentId(), UserOnline.getStudentID()));

            ticketList.setAll(tickets);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void OnNewTicket(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("NewTicket.fxml"));
        Parent root = loader.load();

        Stage owner = (Stage) ((Node) event.getSource()).getScene().getWindow();

        Stage popup = new Stage();
        popup.setTitle("New Ticket");
        popup.initModality(Modality.APPLICATION_MODAL);
        popup.initOwner(owner);
        popup.setScene(new Scene(root));
        popup.showAndWait();

        refreshTickets(); // pop-up closed, show the new ticket
    }

    // the student cancels the selected ticket; it leaves the queue and goes to History as Canceled
    @FXML
    private void OnCancelTicket(ActionEvent event) {
        Ticket selected = ticketTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a ticket from the table!").showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Cancel TCK " + String.format("%04d", selected.getTicketId()) + "? It will move to your History.",
                ButtonType.YES, ButtonType.NO);
        confirm.initOwner(ticketTable.getScene().getWindow());

        confirm.showAndWait().ifPresent(answer -> {
            if (answer == ButtonType.YES) {
                try {
                    boolean canceled = new TicketManager().cancelTicket(selected.getTicketId(), UserOnline.getStudentID());

                    if (!canceled) {
                        new Alert(Alert.AlertType.INFORMATION,
                                "This ticket can no longer be canceled. It may already be resolved.").showAndWait();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                refreshTickets();
            }
        });
    }

    @FXML
    private void Refresh(ActionEvent event) throws IOException{
        refreshTickets();
    }
}
