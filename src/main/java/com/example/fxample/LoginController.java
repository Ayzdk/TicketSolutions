package com.example.fxample;


import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.event.ActionEvent;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class LoginController {

    @FXML
    private TextField UsernameTextField;

    @FXML
    private PasswordField PasswordField;


    private Stage stage;
    private FXMLLoader fxmlLoader;
    private Scene scene;

    @FXML
    protected void onLogin(ActionEvent event) throws IOException {
        String studentID = UsernameTextField.getText();
        String password = PasswordField.getText();
        String type = "";
        String specialty = "";
        String fullname = "";
        Boolean online = false;

        String sql = "SELECT * FROM RegisteredAccounts WHERE StudentID = ? AND Password = ?";

        String setUserOnline = "UPDATE RegisteredAccounts SET Online = ? WHERE StudentID = ? ";

        try {
            Connection connection = Database.connect();

            PreparedStatement statement = connection.prepareStatement(sql);

            statement.setString(1, studentID);
            statement.setString(2, password);

            ResultSet result = statement.executeQuery();

            if (result.next()){

                type = result.getString("Type");
                specialty = result.getString("Specialty");
                fullname = result.getString("FullName");
                online = result.getBoolean("Online");

                UserOnline.setUserOnline(studentID, type, specialty, fullname, online);

                PreparedStatement anothastatement = connection.prepareStatement(setUserOnline);

                anothastatement.setBoolean(1, true);
                anothastatement.setString(2, studentID);

                anothastatement.executeUpdate();

                // technician is now online -> hand out tickets submitted while nobody was online
                if (type.equals("Technician")) {
                    new TicketManager().assignUnassignedTickets();
                }

                if (type.equals("Student")){
                    Navigation.go(event, "StudentDashboard.fxml");
                } else if (type.equals("Technician")){
                    Navigation.go(event, "TechnicianDashboard.fxml");
                }

            } else {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Login Failed");
                alert.setHeaderText(null);
                alert.setContentText("Invalid Student ID or Password.");
                alert.showAndWait();
            }
        } catch (Exception e){
            e.printStackTrace();
        }

    }

    @FXML
    protected void onSignUp(ActionEvent event) throws IOException{
        Navigation.go(event, "SignUp.fxml");
        //goes to sign up scene
    }
}