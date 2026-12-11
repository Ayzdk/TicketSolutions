package com.example.fxample;

import java.sql.Connection;
import java.sql.DriverManager;

public class Database {

    public static Connection connect() {

        String url = "jdbc:ucanaccess://HDTS_Database.accdb";

        try {

            Connection connection = DriverManager.getConnection(url);

            System.out.println("Database connected!");

            return connection;

        } catch (Exception e) {

            e.printStackTrace();
            return null;
        }
    }
}