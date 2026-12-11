package com.example.fxample;

import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;

public class Application extends javafx.application.Application {

    @Override
    public void init() {
        // runs before the window opens: if the app crashed or was killed last time, nobody
        // logged out, so every account would still be marked Online. Start with a clean slate.
        resetAllOnline();

        // makes sure the Tickets table has the TriedBy column
        TicketManager.ensureSchema();
    }

    @Override
    public void start(Stage stage) throws IOException {

        FXMLLoader fxmlLoader = new FXMLLoader(Application.class.getResource("Login.fxml"));
        Scene scene = new Scene(fxmlLoader.load());

        //sets icon
        Image icon = new Image("TicketSolutions.png");
        stage.getIcons().add(icon);
        //

        stage.setTitle("TicketSolutions");
        stage.setScene(scene);
        stage.setMinWidth(1000);
        stage.setMinHeight(640);
        stage.setMaximized(true);   // every screen fills the window
        stage.show();

    }

    @Override
    public void stop() {
        // runs automatically when the app closes
        UserOnline.logout();
    }

    private void resetAllOnline() {
        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE RegisteredAccounts SET Online = FALSE")) {
            ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}