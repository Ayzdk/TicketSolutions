package com.example.fxample;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.*;

public class TicketManager {

    //=================   QUEUE ====================
    final class Schedule {

        private final Queue<Ticket> criticalQueue = new ArrayDeque<>();
        private final Queue<Ticket> highQueue = new ArrayDeque<>();
        private final Queue<Ticket> midQueue = new ArrayDeque<>();
        private final Queue<Ticket> lowQueue = new ArrayDeque<>();

        public boolean addQueue(Ticket ticket){

            //base case for if the ticket id is invalid or less than or equal to 0
            if (ticket.getTicketId() <= 0){
                return false;
            }

            String priority = ticket.getPriority();

            if ("Critical".equalsIgnoreCase(priority)){
                criticalQueue.offer(ticket);
            } else if ("High".equalsIgnoreCase(priority)){
                highQueue.offer(ticket);
            } else if ("Medium".equalsIgnoreCase(priority)){
                midQueue.offer(ticket);
            } else {
                lowQueue.offer(ticket);
            }
            return true;
        }

        private Queue<Ticket> selectNextQueue(){
            if(!criticalQueue.isEmpty()){
                return criticalQueue;
            }
            if(!highQueue.isEmpty()){
                return highQueue;
            }
            if(!midQueue.isEmpty()){
                return midQueue;
            }
            if(!lowQueue.isEmpty()){
                return lowQueue;
            }
            return null;
        }

        public Ticket nextTicket() {

            Queue<Ticket> selectedQueue = selectNextQueue();
            //if empty na sha
            if (selectedQueue == null) {
                return null;
            }

            return selectedQueue.poll();
        }
    }

    // ============================= REPAIR TIME ===========================

    public double repairTime(String category, String deviceName, String priority){

        double categoryTime = 0;
        double deviceTime = 0;
        double priorityTime = 0;

        switch (category) {
            case "Hardware":
                categoryTime = 60;
                break;

            case "Software":
                categoryTime = 30;
                break;

            case "Network":
                categoryTime = 45;
                break;

            case "Account":
                categoryTime = 20;
                break;

            case "Other":
                categoryTime = 30;
                break;
        }

        switch (deviceName) {
            case "Computer":
                deviceTime = 30;
                break;

            case "AirCon":
                deviceTime = 60;
                break;

            case "Printer":
                deviceTime = 30;
                break;

            case "Laptop":
                deviceTime = 30;
                break;

            case "Projector":
                deviceTime = 45;
                break;

            case "Other":
                deviceTime = 20;
                break;
        }

        switch (priority) {
            case "Low":
                priorityTime = 30;
                break;

            case "Medium":
                priorityTime = 20;
                break;

            case "High":
                priorityTime = 10;
                break;

            case "Critical":
                priorityTime = 0;
                break;
        }

        return categoryTime + deviceTime + priorityTime;
    }



    // ============================= TRIED BY ================================
    // A technician who worked on a ticket and passed it on (escalated it or moved it to
    // Unresolved) is remembered in the Tickets.TriedBy column, written like "|Ana|Ben|".
    // That technician never gets the ticket back.

    // call once at startup: adds the TriedBy column to the Tickets table if it is not there yet
    public static void ensureSchema() {
        try (Connection c = Database.connect(); Statement st = c.createStatement()) {

            try {
                st.executeQuery("SELECT TriedBy FROM Tickets WHERE 1 = 0").close();   // column exists
            } catch (SQLException missing) {
                st.executeUpdate("ALTER TABLE Tickets ADD COLUMN TriedBy TEXT(255)");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static boolean hasTried(String triedBy, String technician) {
        return triedBy != null && technician != null && triedBy.contains("|" + technician + "|");
    }

    // "|Ana|Ben|" -> {"Ana", "Ben"}
    private static Set<String> triedSet(String triedBy) {
        Set<String> names = new HashSet<>();

        if (triedBy != null) {
            for (String name : triedBy.split("\\|")) {
                if (!name.isEmpty()) {
                    names.add(name);
                }
            }
        }
        return names;
    }

    // never throws: if the column is missing the ticket simply has no history
    private String getTriedBy(int ticketId) {
        String sql = "SELECT TriedBy FROM Tickets WHERE TicketID = ?";

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, ticketId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String value = rs.getString(1);
                    return value == null ? "" : value;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "";
    }

    private void recordTried(int ticketId, String technician) {

        if (technician == null || technician.equals("Unassigned") || technician.equals(UNRESOLVED)) {
            return;
        }

        String tried = getTriedBy(ticketId);

        if (hasTried(tried, technician)) {
            return;
        }

        String updated = (tried.isEmpty() ? "|" : tried) + technician + "|";

        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement("UPDATE Tickets SET TriedBy = ? WHERE TicketID = ?")) {
            ps.setString(1, updated);
            ps.setInt(2, ticketId);
            ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ============================= TICKET ACTIONS ================================
    // value stored in the Technician and Status columns for tickets nobody owns
    public static final String UNRESOLVED = "Unresolved";

    // status of a ticket the student cancelled himself
    public static final String CANCELED = "Canceled";

    public void resolveTicket(int ticketId) throws SQLException {

        // find out who owned the ticket before resolving it
        String technician = null;
        String findSql = "SELECT Technician FROM Tickets WHERE TicketID = ?";

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(findSql)) {

                ps.setInt(1, ticketId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    technician = rs.getString("Technician");
                }
            }
        }

        String sql = "UPDATE Tickets SET Status = 'Resolved', [Date Resolved] = ? WHERE TicketId = ?";

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)){

            ps.setString(1, LocalDate.now().toString());
            ps.setInt(2, ticketId);
            ps.executeUpdate();

        }

        // a ticket from the Unresolved pool belongs to whoever resolved it (so History shows a real name)
        if (UNRESOLVED.equals(technician)) {
            String owner = "UPDATE Tickets SET Technician = ? WHERE TicketID = ?";

            try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(owner)) {
                ps.setString(1, UserOnline.getFullname());
                ps.setInt(2, ticketId);
                ps.executeUpdate();
            }
            return;   // the resolver's own queue is unchanged
        }

        // the technician is free now -> start the next ticket in their queue
        promoteNextTicket(technician);
    }

    // The student cancels one of his own open tickets. Works like resolving:
    // the ticket leaves the queue and goes to his History, but labeled Canceled.
    // Returns false if the ticket is not his, or is already resolved/canceled.
    public boolean cancelTicket(int ticketId, String studentId) throws SQLException {

        // who was working on it, so their next ticket can start
        String technician = getTicketTechnician(ticketId);

        String sql = "UPDATE Tickets SET Status = ?, [Date Resolved] = ? " +
                "WHERE TicketID = ? AND StudentID = ? AND Status <> 'Resolved' AND Status <> ?";

        int changed;

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, CANCELED);
            ps.setString(2, LocalDate.now().toString());   // the day it was closed
            ps.setInt(3, ticketId);
            ps.setString(4, studentId);
            ps.setString(5, CANCELED);
            changed = ps.executeUpdate();
        }

        if (changed == 0) {
            return false;
        }

        // the technician is free now (if it was In Progress) -> start the next ticket in their queue
        promoteNextTicket(technician);
        return true;
    }

    // ============================= ESCALATE / UNRESOLVED ================================
    private String getTicketTechnician(int ticketId) throws SQLException {
        String sql = "SELECT Technician FROM Tickets WHERE TicketID = ?";

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, ticketId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("Technician");
                }
            }
        }
        return null;
    }

    // names of the technicians that are online right now (used by the Escalate dropdown)
    public List<String> getOnlineTechnicians(String excludeName) throws SQLException {

        List<String> names = new ArrayList<>();
        String sql = "SELECT FullName FROM RegisteredAccounts WHERE Type = 'Technician' AND Online = TRUE";

        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String name = rs.getString("FullName");
                if (!name.equals(excludeName)) {
                    names.add(name);
                }
            }
        }
        return names;
    }

    // same list, but without the technicians who already tried this ticket
    public List<String> getOnlineTechnicians(String excludeName, int ticketId) throws SQLException {

        Set<String> tried = triedSet(getTriedBy(ticketId));
        List<String> names = getOnlineTechnicians(excludeName);

        names.removeIf(tried::contains);
        return names;
    }

    // Hands a ticket to another technician. It joins the END of their queue as Pending
    // (it starts right away if they are idle) and the previous owner moves on to their next ticket.
    public void escalateTicket(int ticketId, String newTechnician) throws SQLException {

        String oldTechnician = getTicketTechnician(ticketId);

        // a technician who already tried this ticket can not get it back
        if (hasTried(getTriedBy(ticketId), newTechnician)) {
            throw new SQLException(newTechnician + " already tried this ticket.");
        }

        recordTried(ticketId, oldTechnician);   // the one handing it over has now tried it

        String sql = "UPDATE Tickets SET Technician = ?, Status = 'Pending' WHERE TicketID = ?";

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, newTechnician);
            ps.setInt(2, ticketId);
            ps.executeUpdate();
        }

        promoteNextTicket(newTechnician);

        promoteNextTicket(oldTechnician);

    }

    // Any technician can take a ticket from the Unresolved pool. It joins the end of their queue
    // as Pending (starts right away if they are idle). Returns false if somebody else took it first.
    public boolean takeUnresolvedTicket(int ticketId, String technicianName) throws SQLException {

        // a technician who already tried this ticket can not take it back
        if (hasTried(getTriedBy(ticketId), technicianName)) {
            return false;
        }

        String sql = "UPDATE Tickets SET Technician = ?, Status = 'Pending' " +
                "WHERE TicketID = ? AND Status = 'Unresolved'";

        int changed;

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, technicianName);
            ps.setInt(2, ticketId);
            changed = ps.executeUpdate();
        }

        if (changed == 0) {
            return false;
        }

        promoteNextTicket(technicianName);
        return true;
    }

    // Puts a ticket in the shared Unresolved pool: every technician sees it,
    // and it stays there until somebody resolves it.
    public void markUnresolved(int ticketId) throws SQLException {

        String oldTechnician = getTicketTechnician(ticketId);

        recordTried(ticketId, oldTechnician);   // whoever gives up on it has tried it

        String sql = "UPDATE Tickets SET Technician = ?, Status = ? WHERE TicketID = ?";

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, UNRESOLVED);
            ps.setString(2, UNRESOLVED);
            ps.setInt(3, ticketId);
            ps.executeUpdate();
        }

        promoteNextTicket(oldTechnician);

    }

    // ============================= TECHNICIAN QUEUE ================================

    // ============================= CHECKS IF TECHNICIAN STILL HAS IN PROGRESS ==========================
    public boolean hasActiveTask(String technicianName) throws SQLException {

        String sql = "SELECT COUNT(*) FROM Tickets " + "WHERE Technician = ? AND Status = 'In Progress'";

        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, technicianName);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    //checks from the database if the count is greater than 0
                    //returns true if count is greater than 0
                    //what is count ba? count is the checking if may IN PROGRESS sha nga tickit NOT LESS THAN 0
                    return rs.getInt(1) > 0;
                }
            }
        }

        return false;
    }

    // Moves the technician's next Pending ticket (highest priority first,
    // oldest first within the same priority) to In Progress.
    // Does nothing if the technician is already working on a ticket,
    // so a technician never has more than one In Progress ticket.
    public void promoteNextTicket(String technicianName) throws SQLException {

        //checks if technicianName is invalid, or does not have any technician assign
        if (technicianName == null || technicianName.equals("Unassigned") || technicianName.equals(UNRESOLVED)) {
            return;
        }

        //if technician has in progress task
        if (hasActiveTask(technicianName)) {
            return;
        }


        int nextId = -1;
        int bestRank = Integer.MAX_VALUE;

        String sql = "SELECT TicketID, Priority FROM Tickets WHERE Technician = ? AND Status = 'Pending' ORDER BY TicketID";


        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, technicianName);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int rank = priorityRank(rs.getString("Priority"));

                    // strict "<" keeps the oldest ticket when priorities tie (FIFO)
                    if (rank < bestRank) {
                        //assigns if its rank is lower than bestrank
                        //assigns the id as well or rather the ticketId
                        bestRank = rank;
                        nextId = rs.getInt("TicketID");
                    }
                }
            }
        }

        if (nextId == -1) {
            return;   // nothing waiting
        }

        //updates the ticket status of the ID
        String update = "UPDATE Tickets SET Status = 'In Progress' WHERE TicketID = ?";

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(update)) {
            ps.setInt(1, nextId);
            ps.executeUpdate();
        }
    }

    // Call this when a technician logs in, AFTER their Online flag is set to TRUE.
    // Tickets submitted while nobody was online are "Unassigned"; this hands them out
    // (specialty first, then lowest load) using the same rule as pickTechnician.
    public void assignUnassignedTickets() throws SQLException {

        Map<Integer, String[]> waiting = new LinkedHashMap<>();   // ticketId -> {category, device}

        String sql = "SELECT TicketID, Category, Device FROM Tickets " + "WHERE Technician = 'Unassigned' AND Status = 'Pending' ORDER BY TicketID";

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    waiting.put(rs.getInt("TicketID"), new String[]{rs.getString("Category"), rs.getString("Device")});
                }
            }
        }

        Set<String> receivers = new LinkedHashSet<>();

        String update = "UPDATE Tickets SET Technician = ? WHERE TicketID = ?";

        for (Map.Entry<Integer, String[]> entry : waiting.entrySet()) {

            String technician = pickTechnician(entry.getValue()[0], entry.getValue()[1],
                    triedSet(getTriedBy(entry.getKey())));

            if (technician.equals("Unassigned")) {
                continue;
            }

            try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(update)) {
                ps.setString(1, technician);
                ps.setInt(2, entry.getKey());
                ps.executeUpdate();
            }

            receivers.add(technician);
        }

        // idle technicians start their first ticket right away
        for (String technician : receivers) {
            promoteNextTicket(technician);
        }
    }

    // Call this when a technician goes offline, AFTER their Online flag is set to FALSE
    // (pickTechnician only considers online technicians).
    // Moves their Pending tickets to the best online technician (specialty first, then lowest load).
    // Their In Progress ticket is left alone.
    public void reassignPendingTickets(String offlineTechnician) throws SQLException {

        if (offlineTechnician == null || offlineTechnician.equals("Unassigned")) {
            return;
        }

        // read first, so no connection is open while pickTechnician() runs its own queries
        Map<Integer, String[]> pending = new LinkedHashMap<>();   // ticketId -> {category, device}

        String sql = "SELECT TicketID, Category, Device FROM Tickets " +
                "WHERE Technician = ? AND Status = 'Pending' ORDER BY TicketID";

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, offlineTechnician);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pending.put(rs.getInt("TicketID"), new String[]{rs.getString("Category"), rs.getString("Device")});
                }
            }
        }

        Set<String> receivers = new LinkedHashSet<>();
        String update = "UPDATE Tickets SET Technician = ? WHERE TicketID = ?";

        for (Map.Entry<Integer, String[]> entry : pending.entrySet()) {

            // technicians who already tried this ticket are skipped
            String newTechnician = pickTechnician(entry.getValue()[0], entry.getValue()[1],
                    triedSet(getTriedBy(entry.getKey())));

            // nobody else online -> keep the ticket where it is
            if (newTechnician.equals("Unassigned") || newTechnician.equals(offlineTechnician)) {
                continue;
            }

            try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(update)) {
                ps.setString(1, newTechnician);
                ps.setInt(2, entry.getKey());
                ps.executeUpdate();
            }

            receivers.add(newTechnician);
        }

        // a receiving technician who was idle should start working right away
        for (String technician : receivers) {
            promoteNextTicket(technician);
        }
    }

    private int priorityRank(String priority) {
        if ("Critical".equalsIgnoreCase(priority)) return 0;
        if ("High".equalsIgnoreCase(priority)) return 1;
        if ("Medium".equalsIgnoreCase(priority)) return 2;
        return 3;
    }

    //DONE
    public void NewTicket(String fullName, String category, String deviceName, String priority, String room, String unit, String description) throws SQLException {

        String sql = "INSERT INTO Tickets (StudentID, FullName, Priority, Category, Status, Device, " +
                "Technician, Room, Unit, [Repair Time], [Estimated Time], [Date Submitted], [Description]) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        String assignedTo = pickTechnician(category, deviceName);

        String status = "Pending";

        if (!assignedTo.equals("Unassigned") && !hasActiveTask(assignedTo)) {
            status = "In Progress";
        } //if walay pa na assign and technician, kag walay active task meaning gura

        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, UserOnline.getStudentID());
            ps.setString(2, fullName);
            ps.setString(3, priority);
            ps.setString(4, category);
            ps.setString(5, status);
            ps.setString(6, deviceName);
            ps.setString(7, assignedTo);
            ps.setString(8, room);
            ps.setString(9, unit);
            ps.setInt(10, (int) repairTime(category, deviceName, priority));
            ps.setInt(11, 0);   // estimated waiting time in minutes, not computed yet
            ps.setDate(12, java.sql.Date.valueOf(LocalDate.now()));
            ps.setString(13, description);   // what the student wrote about the problem
            ps.executeUpdate();
        }
    }

    public Queue<Ticket> loadTickets() {

        Queue<Ticket> tickets = new ArrayDeque<>();
        String sql = "SELECT * FROM Tickets ORDER BY TicketID";   // ID order = submission order

        try (Connection c = Database.connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()){
                java.sql.Date date = rs.getDate("Date Submitted");

                Ticket loaded = new Ticket(
                        0,        // queue, filled in by loadScheduledTickets()
                        rs.getInt("TicketID"),
                        rs.getString("StudentID"),
                        rs.getString("FullName"),
                        rs.getString("Category"),
                        rs.getString("Device"),
                        rs.getString("Priority"),
                        rs.getString("Technician"),
                        rs.getString("Status"),
                        rs.getString("Room"),
                        rs.getString("Unit"),
                        rs.getInt("Repair Time"),
                        rs.getString("Estimated Time"),
                        date == null ? "" : date.toString()
                );
                loaded.setDescription(readText(rs, "Description"));
                loaded.setTriedBy(readText(rs, "TriedBy"));
                tickets.offer(loaded);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return tickets;
    }

    public List<Ticket> loadScheduledTickets() { //queue

        Schedule schedule = new Schedule(); //priority queue

        for (Ticket ticket : loadTickets()) { //goes through each loadTickets()/Tickets

            String status = ticket.getStatus();

            if (status.equalsIgnoreCase("Resolved") || status.equalsIgnoreCase(CANCELED)) {
                continue;   // resolved and canceled tickets are not part of the queue
            }

            schedule.addQueue(ticket); //adds the ticket inside the queue this is a filtering process for resolved
        }

        List<Ticket> ordered = new ArrayList<>(); //references of the tickets but positioned by queue

        Ticket next;
        int position = 1;

        while ((next = schedule.nextTicket()) != null) { //goes through each ticket in the new schedule object
            next.setQueue(position++); //sets the queue of the tickets in the ticket class
            //position++uses the value first increases it by one called daw 'post-increment'
            ordered.add(next); //is then added to the ordered queue
        }

        // ESTIMATED TIME = running total of each technician's repair minutes.
        // It is calculated every time the queue loads, so when a ticket is resolved or
        // escalated it leaves the stack and the totals below it go down automatically.


        //technician name, accumulated repair time
        Map<String, Integer> repairTimez = new HashMap<>(); //keeps the refence of the Ticket

        // the ticket being worked on counts first
        // goes thorugh each ticket and finds the ticket in progress
        for (Ticket t : ordered) {
            if (t.getStatus().equalsIgnoreCase("In Progress")) {
                addToStack(repairTimez, t);
            }
        }

        // then the pending ones, in queue (priority) order
        for (Ticket t : ordered) {
            if (!t.getStatus().equalsIgnoreCase("In Progress")) {
                addToStack(repairTimez, t);
            }
        }

        return ordered;
    }

    // adds the ticket's repair minutes to its technician's stack and stores the total on the ticket
    // (tickets nobody owns have no estimate)
    private void addToStack(Map<String, Integer> stack, Ticket t) {

        String technician = t.getAssignedTo();

        if (technician == null || technician.equals("Unassigned") || technician.equals(UNRESOLVED)) {
            t.setWaitingTime("");
            return; //if walay technician, unassigned or invalid
        }

        // stack.merge() adds a new value to an existing value of the same key, and CAN insert the value if key no exists yet
        int total = stack.merge(technician, t.getRepairTime(), Integer::sum); //Integer::sum adds existing value and new value together
        // so in a way instead of manually adding each repair time: u just cram them into one sum

        t.setWaitingTime(String.valueOf(total));
    }

    // for student
    // the student's closed tickets: Resolved AND Canceled (the Status column tells them apart)
    public List<Ticket> loadHistory(String studentId) {

        List<Ticket> history = new ArrayList<>();

        if (studentId == null) {
            return history;
        }

        String sql = "SELECT * FROM Tickets WHERE StudentID = ? AND (Status = 'Resolved' OR Status = ?) ORDER BY TicketID DESC";

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ps.setString(2, CANCELED);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {

                    Ticket t = new Ticket(
                            0,
                            rs.getInt("TicketID"),
                            rs.getString("StudentID"),
                            rs.getString("FullName"),
                            rs.getString("Category"),
                            rs.getString("Device"),
                            rs.getString("Priority"),
                            rs.getString("Technician"),
                            rs.getString("Status"),
                            rs.getString("Room"),
                            rs.getString("Unit"),
                            rs.getInt("Repair Time"),
                            rs.getString("Estimated Time"),
                            readDate(rs, "Date Submitted")
                    );
                    t.setDateResolved(readDate(rs, "Date Resolved")); //set the date resolved / canceled
                    t.setDescription(readText(rs, "Description"));

                    history.add(t); //add history - arraylist
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return history; //returns the arraylist of the student
    }

    //for technician
    // every resolved ticket from all technicians, newest first
    // (technician History screen is shared: the technician column shows who resolved each one)
    public List<Ticket> loadResolvedHistory() {

        List<Ticket> history = new ArrayList<>();

        String sql = "SELECT * FROM Tickets WHERE Status = 'Resolved' ORDER BY TicketID DESC";

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {

                    Ticket t = new Ticket(
                            0,
                            rs.getInt("TicketID"),
                            rs.getString("StudentID"),
                            rs.getString("FullName"),
                            rs.getString("Category"),
                            rs.getString("Device"),
                            rs.getString("Priority"),
                            rs.getString("Technician"),
                            rs.getString("Status"),
                            rs.getString("Room"),
                            rs.getString("Unit"),
                            rs.getInt("Repair Time"),
                            rs.getString("Estimated Time"),
                            readDate(rs, "Date Submitted")
                    );
                    t.setDateResolved(readDate(rs, "Date Resolved"));

                    history.add(t);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
        return history;
    }

    // reads a text column, "" when it is empty (old tickets have no description)
    private String readText(ResultSet rs, String column) {
        try {
            String s = rs.getString(column);
            return s == null ? "" : s;
        } catch (Exception e) {
            return "";
        }
    }

    private String readDate(ResultSet rs, String column) { //read date
        try {
            java.sql.Date d = rs.getDate(column);
            return d.toString();
        } catch (Exception e) {
            return "";
        }
    }


    //DONE
    //=====================================(TECHNICIAN)==============================================

    // The specialties that fit a ticket, best fit first.
    // A Printer ticket goes to a Printer specialist first. Network and Account tickets go to their
    // own specialist first, then to the old Hardware / Software technicians, so nobody is left out.
    private List<String> specialtyChain(String category, String device) {

        List<String> chain = new ArrayList<>();

        if ("Printer".equals(device)) {
            chain.add("Printer");
        }

        if ("Hardware".equals(category)) {
            chain.add("Hardware");
        } else if ("Network".equals(category)) {
            chain.add("Network");
            chain.add("Hardware");
        } else if ("Software".equals(category)) {
            chain.add("Software");
        } else if ("Account".equals(category)) {
            chain.add("Account");
            chain.add("Software");
        } else {
            chain.add("Others");
        }

        return chain;
    }

    // total repair minutes of a technician's open tickets (resolved and canceled ones don't count)
    private int getRepairMinutes(String TechnicianName) throws SQLException {
        //SELECTS THE SUM OF ALL REPAIR TIME OF A TECHNICIAN
        String sql = "SELECT SUM([Repair Time]) FROM Tickets WHERE Technician = ? AND Status <> 'Resolved' AND Status <> ?";

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, TechnicianName);
            ps.setString(2, CANCELED);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    // CHECK IF TECHNICIAN STILL HAS PENDING IF NOT THEN GET THE NEXT TO BE ASSIGNED

    // SCHEDULING GREEDY ALGORITHM
    //Used by Benchmark
    public String pickTechnician(String category) throws SQLException {
        return pickTechnician(category, "", new HashSet<>());
    }
    //Used by NewTicket()
    public String pickTechnician(String category, String device) throws SQLException {
        return pickTechnician(category, device, new HashSet<>());
    }

    // "excluded" = technicians that must not get this ticket (the ones who already tried it)
    // Used by assignUnassignedTickets() and reassignPendingTickets()
    public String pickTechnician(String category, String device, Set<String> excluded) throws SQLException {

        List<String> wantedSpecialties = specialtyChain(category, device);

        Map<String, String> technicians = new LinkedHashMap<>();

        try (Connection c = Database.connect()) {

            //GET EVERYONE WHO IS ONLINE
            String sql = "SELECT FullName, Specialty FROM RegisteredAccounts WHERE Type = 'Technician' AND Online = TRUE";

            try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    String name = rs.getString("FullName");
                    String specialty = rs.getString("Specialty");

                    if (excluded.contains(name)) {
                        continue;   // already tried this ticket
                    }

                    technicians.put(name, specialty);
                }
            }
        }

        // how busy is each technician (total repair minutes of their open tickets)
        Map<String, Integer> loads = new LinkedHashMap<>();

        for (String name : technicians.keySet()) {
            loads.put(name, getRepairMinutes(name));
        }

        // GREEDY ALGORITHM
        // best fitting specialty first; inside a specialty the technician with the lowest load wins
        for (String wanted : wantedSpecialties) {

            String best = null;
            int bestLoad = Integer.MAX_VALUE;

            for (Map.Entry<String, String> entry : technicians.entrySet()) {

                int load = loads.get(entry.getKey());

                if (wanted.equals(entry.getValue()) && load < bestLoad) {
                    best = entry.getKey();
                    bestLoad = load;
                }
            }

            if (best != null) {
                return best;
            }
        }

        // nobody has a fitting specialty -> the technician with the lowest load (or "Unassigned")
        String fallback = "Unassigned";
        int fallbackLoad = Integer.MAX_VALUE;

        for (Map.Entry<String, Integer> entry : loads.entrySet()) {
            if (entry.getValue() < fallbackLoad) {
                fallback = entry.getKey();
                fallbackLoad = entry.getValue();
            }
        }

        return fallback;
    }
}
