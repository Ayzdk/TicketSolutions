package com.example.fxample;

import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;

import java.io.IOException;

/*
 * Navigation
 * ----------
 * Switches screens by replacing the ROOT of the current scene instead of creating a new Scene.
 * A new Scene makes the window shrink back to the FXML's preferred size (1200 x 720);
 * swapping only the root keeps the window exactly as it is (maximized), so every screen fits.
 *
 * Usage (from any controller):  Navigation.go(event, "StudentDashboard.fxml");
 */
public class Navigation {

    public static void go(ActionEvent event, String fxml) throws IOException {
        Parent root = FXMLLoader.load(Application.class.getResource(fxml));
        ((Node) event.getSource()).getScene().setRoot(root);
    }
}
