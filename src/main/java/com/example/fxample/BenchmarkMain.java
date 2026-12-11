package com.example.fxample;

import java.io.OutputStream;
import java.io.PrintStream;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Random;

/*
 * BenchmarkMain
 * -------------
 * A second main (run this instead of Launcher). It seeds 100, then 500, then 1000
 * test tickets and measures:
 *     - TicketManager.loadScheduledTickets()
 *     - TicketManager.pickTechnician()
 * as an average in milliseconds, plus the growth compared with the previous size.
 *
 * !! RUN IT ON A COPY OF HDTS_Database.accdb !!
 * It adds 3 fake online technicians and fake tickets (StudentID starts with "BENCH")
 * and deletes them again when it finishes. Close the real app first (Access allows one writer).
 *
 * The real tickets already in the database are counted too: only (n - real tickets) fake
 * ones are added, so the "rows" column equals n (100 / 500 / 1000).
 */
public class BenchmarkMain {

    private static final int[] SIZES = {100, 500, 1000};

    private static final int WARM_UP_RUNS = 3;    // not counted (class loading, JIT)
    private static final int TIMED_RUNS = 20;     // averaged

    private static final String TAG = "BENCH";     // every fake row starts with this

    // fake technicians, all online, one per specialty
    private static final String[] TECH_IDS = {"BENCH_T1", "BENCH_T2", "BENCH_T3"};
    private static final String[] TECH_NAMES = {"BENCH Tech A", "BENCH Tech B", "BENCH Tech C"};
    private static final String[] TECH_SPECIALTY = {"Hardware", "Software", "Others"};

    // same choices as the New Ticket screen
    private static final String[] CATEGORIES = {"Hardware", "Software", "Network", "Account", "Other"};
    private static final String[] DEVICES = {"Computer", "AirCon", "Printer", "Laptop", "Projector", "Other"};
    private static final String[] PRIORITIES = {"Low", "Medium", "High", "Critical"};
    private static final String[] ROOMS = {"Sel01", "Sel02", "Sel03", "Sel04", "Sel05"};
    private static final String[] UNITS = {"01", "02", "03", "04", "05", "06"};

    // something that can throw, so the timing helper can run both methods
    private interface Task {
        void run() throws Exception;
    }

    public static void main(String[] args) throws Exception {

        TicketManager manager = new TicketManager();
        PrintStream console = System.out;

        // leftovers from an earlier run that crashed
        cleanUp();
        addFakeTechnicians();

        // tickets already in the database (the real ones). The fake tickets are topped up
        // so the TOTAL in the table is exactly 100 / 500 / 1000.
        int realTickets = countAllTickets();

        console.println();
        console.printf("%-8s %-8s %-22s %-8s %-22s %-8s%n",
                "n", "rows", "loadScheduled (ms)", "growth", "pickTechnician (ms)", "growth");
        console.println("----------------------------------------------------------------------------------");

        double previousLoad = 0;
        double previousPick = 0;

        try {
            for (int size : SIZES) {

                deleteFakeTickets();
                seedTickets(Math.max(0, size - realTickets));

                int rows = countAllTickets();

                double loadMs = average(() -> manager.loadScheduledTickets());
                double pickMs = average(() -> manager.pickTechnician("Hardware"));

                console.printf("%-8d %-8d %-22.2f %-8s %-22.2f %-8s%n",
                        size, rows,
                        loadMs, growth(previousLoad, loadMs),
                        pickMs, growth(previousPick, pickMs));

                previousLoad = loadMs;
                previousPick = pickMs;
            }
        } finally {
            cleanUp();   // always remove the fake rows, even if something failed
        }

        console.println();
        console.println("growth = this average / the previous size's average (x1.00 = no change)");
    }

    // ============================= TIMING ================================

    // runs the task a few times to warm up, then returns the average of the timed runs in ms
    private static double average(Task task) throws Exception {

        PrintStream console = System.out;

        // Database.connect() prints "Database connected!" on every call, hide it while timing
        System.setOut(new PrintStream(new OutputStream() {
            @Override
            public void write(int b) {
                // throw the output away
            }
        }));

        try {
            for (int i = 0; i < WARM_UP_RUNS; i++) {
                task.run();
            }

            long totalNanos = 0;

            for (int i = 0; i < TIMED_RUNS; i++) {
                long start = System.nanoTime();
                task.run();
                totalNanos += System.nanoTime() - start;
            }

            return totalNanos / 1_000_000.0 / TIMED_RUNS;

        } finally {
            System.setOut(console);
        }
    }

    private static String growth(double previous, double current) {
        if (previous <= 0) {
            return "-";   // first size, nothing to compare with
        }
        return String.format("x%.2f", current / previous);
    }

    // ============================= SEEDING ================================

    // inserts the "online technician" accounts that pickTechnician() looks for
    private static void addFakeTechnicians() throws Exception {

        String sql = "INSERT INTO RegisteredAccounts (StudentID, Password, Type, Specialty, FullName, Online) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection c = Database.connect(); PreparedStatement ps = c.prepareStatement(sql)) {

            for (int i = 0; i < TECH_IDS.length; i++) {
                ps.setString(1, TECH_IDS[i]);
                ps.setString(2, "bench");
                ps.setString(3, "Technician");
                ps.setString(4, TECH_SPECIALTY[i]);
                ps.setString(5, TECH_NAMES[i]);
                ps.setBoolean(6, true);
                ps.executeUpdate();
            }
        }
    }

    // inserts "count" fake tickets in ONE connection (one batch), spread over the fake technicians.
    // Each technician's first ticket is In Progress, the rest are Pending, like the real app.
    private static void seedTickets(int count) throws Exception {

        TicketManager manager = new TicketManager();
        Random random = new Random(42);   // same seed -> same tickets every run
        boolean[] hasActive = new boolean[TECH_NAMES.length];

        String sql = "INSERT INTO Tickets (StudentID, FullName, Priority, Category, Status, Device, "
                + "Technician, Room, Unit, [Repair Time], [Estimated Time], [Date Submitted]) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection c = Database.connect()) {

            c.setAutoCommit(false);

            try (PreparedStatement ps = c.prepareStatement(sql)) {

                for (int i = 0; i < count; i++) {

                    String category = pick(random, CATEGORIES);
                    String device = pick(random, DEVICES);
                    String priority = pick(random, PRIORITIES);

                    int tech = i % TECH_NAMES.length;   // round robin
                    String status = "Pending";

                    if (!hasActive[tech]) {
                        status = "In Progress";
                        hasActive[tech] = true;
                    }

                    ps.setString(1, TAG);
                    ps.setString(2, "BENCH Student " + i);
                    ps.setString(3, priority);
                    ps.setString(4, category);
                    ps.setString(5, status);
                    ps.setString(6, device);
                    ps.setString(7, TECH_NAMES[tech]);
                    ps.setString(8, pick(random, ROOMS));
                    ps.setString(9, pick(random, UNITS));
                    ps.setInt(10, (int) manager.repairTime(category, device, priority));
                    ps.setInt(11, 0);
                    ps.setDate(12, Date.valueOf(LocalDate.now().minusDays(random.nextInt(7))));
                    ps.addBatch();
                }

                ps.executeBatch();
            }

            c.commit();
        }
    }

    private static String pick(Random random, String[] choices) {
        return choices[random.nextInt(choices.length)];
    }

    // ============================= CLEAN UP ================================

    private static void deleteFakeTickets() throws Exception {
        try (Connection c = Database.connect(); Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM Tickets WHERE StudentID = '" + TAG + "'");
        }
    }

    // removes every fake ticket and fake technician
    private static void cleanUp() throws Exception {
        deleteFakeTickets();

        try (Connection c = Database.connect(); Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM RegisteredAccounts WHERE StudentID LIKE 'BENCH%'");
        }
    }

    private static int countAllTickets() throws Exception {
        try (Connection c = Database.connect();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM Tickets")) {

            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}