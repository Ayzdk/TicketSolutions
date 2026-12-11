module com.example.fxample {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;
    requires java.sql;
    requires mysql.connector.j;


    exports com.example.fxample;
    opens com.example.fxample to javafx.fxml;
}