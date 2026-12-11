package com.example.fxample;

import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/*
 * DashboardStats
 * --------------
 * Holds the numbers and the chart data shown on the Student and Technician dashboards.
 *
 * How to use it (from a dashboard controller):
 *   DashboardStats stats = DashboardStats.forStudent(studentId);     // or forTechnician(name)
 *   stats.getTotal(), stats.getPending(), ...                        // the numbers
 *   stats.fillChart(chart, true);                                    // draw the chart
 */
public class DashboardStats {

    // how many days the chart shows (today + the 6 days before it)
    private static final int CHART_DAYS = 7;

    // how dates look on the chart, e.g. "Oct 26"
    private static final DateTimeFormatter CHART_LABEL = DateTimeFormatter.ofPattern("MMM d");

    // ---------- the numbers shown on the dashboard ----------
    private int total;        // "Your Ticket"
    private int pending;      // Pending + In Progress (not done yet)
    private int resolved;
    private int unresolved;

    // ---------- chart data ----------
    // date -> how many tickets were submitted / resolved on that date
    private final Map<LocalDate, Integer> submittedPerDay = new HashMap<>();
    private final Map<LocalDate, Integer> resolvedPerDay = new HashMap<>();

    // ============================= GETTERS ================================

    public int getTotal() {
        return total;
    }

    public int getPending() {
        return pending;
    }

    public int getResolved() {
        return resolved;
    }

    public int getUnresolved() {
        return unresolved;
    }

    // ============================= STUDENT ================================

    // Counts every ticket that this student submitted.
    public static DashboardStats forStudent(String studentId) {

        DashboardStats stats = new DashboardStats();

        // nobody is logged in -> return empty stats (all zeros)
        if (studentId == null) {
            return stats;
        }

        TicketManager manager = new TicketManager();

        // Step 1: go through all tickets and keep only this student's tickets
        for (Ticket t : manager.loadTickets()) {

            if (!studentId.equals(t.getStudentId())) {
                continue;   // not this student's ticket, skip it
            }

            stats.total++;
            stats.countStatus(t);                                   // Pending / Resolved / Unresolved
            stats.addDay(stats.submittedPerDay, t.getDateSubmitted());
        }

        // Step 2: the student's resolved tickets give us the "Resolved" line on the chart
        // (History also holds Canceled tickets, those are not resolved)
        for (Ticket t : manager.loadHistory(studentId)) {
            if ("Resolved".equalsIgnoreCase(t.getStatus())) {
                stats.addDay(stats.resolvedPerDay, t.getDateResolved());
            }
        }

        return stats;
    }

    // ============================= TECHNICIAN ================================

    // Counts the tickets this technician is handling or has resolved.
    // Unresolved tickets are a shared pool that every technician sees,
    // so they are counted for everyone.
    public static DashboardStats forTechnician(String technicianName) {

        DashboardStats stats = new DashboardStats();

        // nobody is logged in -> return empty stats (all zeros)
        if (technicianName == null) {
            return stats;
        }

        TicketManager manager = new TicketManager();

        // Step 1: count the technician's tickets
        for (Ticket t : manager.loadTickets()) {

            // shared Unresolved pool: count it, then move on to the next ticket
            // (not the ones this technician already tried, he never sees those)
            if (TicketManager.UNRESOLVED.equalsIgnoreCase(t.getStatus())) {
                if (!t.hasTried(technicianName)) {
                    stats.unresolved++;
                }
                continue;
            }

            // ticket belongs to a different technician, skip it
            if (!technicianName.equals(t.getAssignedTo())) {
                continue;
            }

            // the student canceled it, it is no longer the technician's work
            if (TicketManager.CANCELED.equalsIgnoreCase(t.getStatus())) {
                continue;
            }

            stats.total++;
            stats.countStatus(t);
        }

        // Step 2: resolved tickets give us the "Resolved" line on the chart.
        // resolveTicket() saves the resolver's name on the ticket,
        // so "assigned to him" here means "resolved by him".
        for (Ticket t : manager.loadResolvedHistory()) {
            if (technicianName.equals(t.getAssignedTo())) {
                stats.addDay(stats.resolvedPerDay, t.getDateResolved());
            }
        }

        return stats;
    }

    // ============================= CHART ================================

    // Draws the last 7 days on the chart, one point per day.
    // includeSubmitted = true  -> two lines: Submitted + Resolved (student)
    // includeSubmitted = false -> one line: Resolved (technician)
    public void fillChart(LineChart<String, Number> chart, boolean includeSubmitted) {

        chart.setAnimated(false);
        chart.getData().clear();   // remove the old lines first

        if (includeSubmitted) {
            chart.getData().add(makeSeries("Submitted", submittedPerDay));
        }
        chart.getData().add(makeSeries("Resolved", resolvedPerDay));

        int highest = findHighestCount(includeSubmitted);
        setUpYAxis(chart, highest);
    }

    // Builds one line for the chart: one point for each of the last 7 days.
    private XYChart.Series<String, Number> makeSeries(String name, Map<LocalDate, Integer> perDay) {

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(name);

        for (LocalDate day : getLastDays()) {
            int count = getCount(perDay, day);
            series.getData().add(new XYChart.Data<>(day.format(CHART_LABEL), count));
        }

        return series;
    }

    // Finds the biggest number on the chart, so the y axis is tall enough.
    private int findHighestCount(boolean includeSubmitted) {

        int highest = 0;

        for (LocalDate day : getLastDays()) {

            int resolvedCount = getCount(resolvedPerDay, day);
            highest = Math.max(highest, resolvedCount);

            if (includeSubmitted) {
                int submittedCount = getCount(submittedPerDay, day);
                highest = Math.max(highest, submittedCount);
            }
        }

        return highest;
    }

    // Sets the y axis so it only shows whole numbers (you can't have half a ticket).
    private void setUpYAxis(LineChart<String, Number> chart, int highest) {

        NumberAxis yAxis = (NumberAxis) chart.getYAxis();

        int upper = Math.max(4, highest + 1);   // always at least 4, so a mostly empty chart still looks right

        yAxis.setAutoRanging(false);
        yAxis.setLowerBound(0);
        yAxis.setUpperBound(upper);
        yAxis.setTickUnit(Math.max(1, upper / 5));
        yAxis.setMinorTickVisible(false);
    }

    // ============================= HELPERS ================================

    // The last 7 days as a list, oldest first, today last.
    private List<LocalDate> getLastDays() {

        List<LocalDate> days = new ArrayList<>();
        LocalDate today = LocalDate.now();

        for (int i = CHART_DAYS - 1; i >= 0; i--) {
            days.add(today.minusDays(i));
        }

        return days;
    }

    // How many tickets happened on this day? (0 if the day is not in the map)
    private int getCount(Map<LocalDate, Integer> perDay, LocalDate day) {
        return perDay.getOrDefault(day, 0);
    }

    // Adds the ticket's status to the right counter.
    // Canceled tickets are not counted in any of the four boxes (only in the total).
    private void countStatus(Ticket t) {

        String status = t.getStatus();

        if ("Resolved".equalsIgnoreCase(status)) {
            resolved++;
        } else if (TicketManager.UNRESOLVED.equalsIgnoreCase(status)) {
            unresolved++;
        } else if (TicketManager.CANCELED.equalsIgnoreCase(status)) {
            // canceled by the student: not pending anymore
        } else {
            pending++;   // Pending or In Progress
        }
    }

    // Adds 1 to the count for a date.
    // Dates are saved as text like "2026-10-26". Blank or unreadable dates are skipped.
    private void addDay(Map<LocalDate, Integer> perDay, String date) {

        if (date == null || date.length() < 10) {
            return;   // nothing to add
        }

        try {
            LocalDate day = LocalDate.parse(date.substring(0, 10));   // keep only yyyy-MM-dd

            int oldCount = getCount(perDay, day);
            perDay.put(day, oldCount + 1);

        } catch (Exception e) {
            // not a real date -> it just won't appear on the chart
        }
    }
}
