package com.example.fxample;

import java.sql.Connection;
import java.sql.PreparedStatement;

public class UserOnline {
    private static String studentID;
    private static String type;
    private static String fullname;
    private static String specialty;
    private static Boolean online;

    public static void setUserOnline(String studentID, String type, String specialty, String fullname, Boolean Online){
        UserOnline.studentID = studentID;
        UserOnline.type = type;
        UserOnline.fullname = fullname;
        UserOnline.specialty = specialty;
        UserOnline.online = Online;
    }

    public static String getStudentID(){
        return studentID;
    }

    public static String getType(){
        return type;
    }

    public static String getFullname(){
        return fullname;
    }

    public static String getSpecialty(){
        return specialty;
    }

    public static Boolean getOnline(){
        return online;
    }

    // sets the user offline in the database, hands a technician's Pending tickets to
    // someone else who is online, then forgets who was logged in
    public static void logout(){
        if (studentID == null) {
            return;   // nobody was logged in
        }

        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE RegisteredAccounts SET Online = ? WHERE StudentID = ?")) {

            ps.setBoolean(1, false);
            ps.setString(2, studentID);
            ps.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }

        // must run AFTER the Online flag is FALSE (pickTechnician only looks at online technicians)
        if ("Technician".equals(type)) {
            try {
                new TicketManager().reassignPendingTickets(fullname);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        clear();
    }

    public static void clear(){
        studentID = null;
        type = null;
        fullname = null;
        specialty = null;
        online = null;
    }


}