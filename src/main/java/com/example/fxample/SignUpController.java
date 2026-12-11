package com.example.fxample;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ChoiceBox;
import javafx.stage.Stage;
import javafx.event.ActionEvent;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.io.IOException;
import java.security.spec.ECField;
import java.sql.Connection;
import java.sql.PreparedStatement;

public class SignUpController {
    @FXML
    private TextField UsernameTextField;

    @FXML
    private PasswordField PasswordField;

    private Stage stage;
    private Scene scene;
    private FXMLLoader fxmlLoader;

    @FXML
    private ChoiceBox<String> Type;

    @FXML
    private ChoiceBox<String> Specialty;

    @FXML
    public void initialize(){
        Type.getItems().add("Student");
        Type.getItems().add("Technician");
        Type.setValue("Student");

        Specialty.getItems().add("Hardware");
        Specialty.getItems().add("Software");
        Specialty.getItems().add("Network");
        Specialty.getItems().add("Account");
        Specialty.getItems().add("Printer");
        Specialty.getItems().add("Others");
        Specialty.setValue("Others");

        // specialty only matters for technicians: locked while "Student" is selected
        Specialty.disableProperty().bind(Type.valueProperty().isNotEqualTo("Technician"));

        // going back to Student puts the specialty back to the default
        Type.valueProperty().addListener((obs, oldType, newType) -> {
            if (!"Technician".equals(newType)) {
                Specialty.setValue("Others");
            }
        });
    }

    @FXML
    private TextField FullName;

    @FXML
    protected void onSignUp() {


        String studentID = UsernameTextField.getText();
        String password = PasswordField.getText();
        String type = Type.getValue();
        String specialty = Specialty.getValue();
        String fullname = FullName.getText();


        if (fullname.trim().isEmpty()){
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("SignUp Failed");
            alert.setHeaderText(null);
            alert.setContentText("Invalid full name must not be blanked.");
            alert.showAndWait();
            return;
        }

        if (studentID.trim().isEmpty()){
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("SignUp Failed");
            alert.setHeaderText(null);
            alert.setContentText("Invalid studentId must not be blanked.");
            alert.showAndWait();
            return;
        }

        if (password.isEmpty()){
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("SignUp Failed");
            alert.setHeaderText(null);
            alert.setContentText("Invalid password must not be blanked.");
            alert.showAndWait();
            return;
        }

        if (fullname.matches(".*\\d.*")) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("SignUp Failed");
            alert.setHeaderText(null);
            alert.setContentText("Invalid full name must not have digits.");
            alert.showAndWait();
            return;
        }

        try{
            String sql = "SELECT * FROM RegisteredAccounts WHERE StudentID = ?";

            Connection connection = Database.connect();
            PreparedStatement statement = connection.prepareStatement(sql);

            statement.setString(1, studentID);

            java.sql.ResultSet result = statement.executeQuery();

            if (result.next()){
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("SignUp Failed");
                alert.setHeaderText(null);
                alert.setContentText("StudentID already Registered!");
                alert.showAndWait();
                return;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }

        String sql = "INSERT INTO RegisteredAccounts (StudentID, Password, Type, Specialty, FullName, Online) " + "VALUES (?, ?, ?, ?, ?, ?)";

        try{
            Connection connection = Database.connect();
            PreparedStatement statement = connection.prepareStatement(sql);

            statement.setString(1, studentID);
            statement.setString(2, password);
            statement.setString(3, type);
            statement.setString(4, specialty);
            statement.setString(5, fullname);
            statement.setBoolean(6, false);

            statement.executeUpdate();
        } catch (Exception e){
            e.printStackTrace();
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Login Success");
        alert.setHeaderText(null);
        alert.setContentText("Succesfully Registered" + studentID + ":" + fullname);
        alert.showAndWait();

    }

    @FXML
    protected void onLogin(ActionEvent event) throws IOException {
        Navigation.go(event, "Login.fxml");
        //goes to log in scene
    }
}
