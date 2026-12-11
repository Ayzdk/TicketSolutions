package com.example.fxample;

public class Ticket {

    private int queue;
    private int ticketId;
    private String studentId;
    private String fullName;
    private String category;
    private String deviceName;
    private String priority;
    private String assignedTo;
    private String status;
    private String room;
    private String unit;
    private int repairTime;
    private String waitingTime;
    private String dateSubmitted;
    private String dateResolved = "";
    private String description = "";
    private String triedBy = "";   // technicians who already tried this ticket, like "|Ana|Ben|"

    public Ticket(int queue, int ticketId, String studentId, String fullName, String category,
                  String deviceName, String priority, String assignedTo, String status,
                  String room, String unit, int repairTime, String waitingTime, String dateSubmitted) {

        this.queue = queue;
        this.ticketId = ticketId;
        this.studentId = studentId;
        this.fullName = fullName;
        this.category = category;
        this.deviceName = deviceName;
        this.priority = priority;
        this.assignedTo = assignedTo;
        this.status = status;
        this.room = room;
        this.unit = unit;
        this.repairTime = repairTime;
        this.waitingTime = waitingTime;
        this.dateSubmitted = dateSubmitted;
    }

    public int getQueue() {
        return queue;
    }

    public int getTicketId() {
        return ticketId;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getCategory() {
        return category;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public String getPriority() {
        return priority;
    }

    public String getAssignedTo() {
        return assignedTo;
    }

    public String getStatus() {
        return status;
    }

    public String getRoom() {
        return room;
    }

    public String getUnit() {
        return unit;
    }

    public int getRepairTime() {
        return repairTime;
    }

    public String getWaitingTime() {
        return waitingTime;
    }

    public String getDateSubmitted() {
        return dateSubmitted;
    }

    public String getDateResolved() {
        return dateResolved;
    }

    public String getDescription() {
        return description;
    }

    public String getTriedBy() {
        return triedBy;
    }

    public void setTriedBy(String triedBy) {
        this.triedBy = triedBy == null ? "" : triedBy;
    }

    // true if this technician already tried the ticket (and passed it on)
    public boolean hasTried(String technician) {
        return TicketManager.hasTried(triedBy, technician);
    }

    public void setDescription(String description) {
        this.description = description == null ? "" : description;
    }

    public void setTicketId(int id) {
        this.ticketId = id;
    }

    public void setQueue(int queue) {
        this.queue = queue;
    }

    public void setAssignedTo(String assignedTo) {
        this.assignedTo = assignedTo;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setRepairTime(int repairTime) {
        this.repairTime = repairTime;
    }

    public void setWaitingTime(String waitingTime) {
        this.waitingTime = waitingTime;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public void setDateResolved(String dateResolved) {
        this.dateResolved = dateResolved;
    }
}