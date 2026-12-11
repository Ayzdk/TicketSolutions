package com.example.fxample;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.util.List;

public class EscalateController {

    @FXML
    private ChoiceBox<String> technicianChoice;

    @FXML
    private Button escalateButton;

    @FXML
    private Text ticketLabel;

    @FXML
    private Text noTechnicianText;

    private Ticket ticket;

    private final TicketManager manager = new TicketManager();

    @FXML
    private void initialize() {
        // can't escalate until a technician is picked
        escalateButton.disableProperty().bind(technicianChoice.valueProperty().isNull());
    }

    // called by TechnicianOverviewController right after the dialog is loaded
    public void setTicket(Ticket ticket) {
        this.ticket = ticket;
        ticketLabel.setText(String.format("TCK %04d", ticket.getTicketId()));

        try {
            // everyone online except the technician who is escalating
            // and the technicians who already tried this ticket
            List<String> online = manager.getOnlineTechnicians(UserOnline.getFullname(), ticket.getTicketId());
            technicianChoice.getItems().setAll(online);

            if (online.isEmpty()) {
                noTechnicianText.setText("No other technician is online who has not already tried this ticket.");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onEscalate(ActionEvent event) {
        String chosen = technicianChoice.getValue();

        if (chosen == null) {
            return;
        }

        try {
            manager.escalateTicket(ticket.getTicketId(), chosen);
            closeWindow();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void onUnresolved(ActionEvent event) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Move this ticket to Unresolved? Every technician will see it until someone resolves it.",
                ButtonType.YES, ButtonType.NO);

        confirm.showAndWait().ifPresent(answer -> {
            if (answer == ButtonType.YES) {
                try {
                    manager.markUnresolved(ticket.getTicketId());
                    closeWindow();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    @FXML
    private void onCancel(ActionEvent event) {
        closeWindow();
    }

    private void closeWindow() {
        ((Stage) technicianChoice.getScene().getWindow()).close();
    }
}