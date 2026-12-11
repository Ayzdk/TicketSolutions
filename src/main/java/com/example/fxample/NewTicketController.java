package com.example.fxample;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextFormatter;
import javafx.stage.Stage;

import java.io.IOException;

public class NewTicketController {

    @FXML
    private ChoiceBox<String> categoryChoiceBox;
    @FXML
    private ChoiceBox<String> deviceChoiceBox;
    @FXML
    private ChoiceBox<String> priorityChoiceBox;
    @FXML
    private ChoiceBox<String> roomChoiceBox;
    @FXML
    private ChoiceBox<String> unitChoiceBox;
    @FXML
    private TextArea descriptionTextArea;

    // the Description column in Access is Short Text (255 characters)
    private static final int MAX_DESCRIPTION = 255;

    @FXML
    private void initialize() {
        categoryChoiceBox.setItems(FXCollections.observableArrayList(
                "Hardware", "Software", "Network", "Account", "Other"
        ));
        categoryChoiceBox.setValue("Hardware"); // optional default selection

        priorityChoiceBox.setItems(FXCollections.observableArrayList(
                "Low", "Medium", "High", "Critical"
        ));
        priorityChoiceBox.setValue("Low");

        deviceChoiceBox.setItems(FXCollections.observableArrayList(
                "Computer", "AirCon", "Printer", "Laptop", "Projector", "Other"
        ));
        deviceChoiceBox.setValue("Computer");

        roomChoiceBox.setItems(FXCollections.observableArrayList(
                "Sel01", "Sel02", "Sel03", "Sel04", "Sel05"
        ));
        roomChoiceBox.setValue("Sel01");

        unitChoiceBox.setItems(FXCollections.observableArrayList(
                "01", "02", "03", "04", "05", "06"
        ));
        unitChoiceBox.setValue("01");

        // stop typing/pasting past 255 characters
        descriptionTextArea.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().length() <= MAX_DESCRIPTION ? change : null));
    }

    @FXML
    private void onAddNewTicket(ActionEvent event) {
        String description = descriptionTextArea.getText() == null ? "" : descriptionTextArea.getText().trim();

        if (description.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Please describe the problem before submitting.").showAndWait();
            descriptionTextArea.requestFocus();
            return;
        }

        try {
            TicketManager manager = new TicketManager();
            manager.NewTicket(UserOnline.getFullname(),
                    categoryChoiceBox.getValue(), deviceChoiceBox.getValue(), priorityChoiceBox.getValue(), roomChoiceBox.getValue(), unitChoiceBox.getValue(), description);
            closeWindow(event);
        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Ticket Failed");
            alert.setHeaderText(null);
            alert.setContentText("Could not save the ticket.");
            alert.showAndWait();
        }
    }
    @FXML
    private void onCancel(ActionEvent event) {
        closeWindow(event);
    }

    @FXML
    private void closeWindow(ActionEvent event) {
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.close();
    }
}