# TicketSolutions

A help desk ticketing system for school computer labs, built with Java and JavaFX.

Students report broken equipment (computers, aircons, printers, laptops, projectors). The system orders tickets by urgency and hands each one to the best available technician. Technicians work through their queue one ticket at a time, escalating or releasing tickets they can't fix.

---

## Features

### Students
- Sign up and log in
- Submit a ticket with category, device, priority, room, unit and a description (up to 255 characters)
- See open tickets with their queue position, assigned technician and estimated wait
- Cancel their own open tickets
- View a history of resolved and canceled tickets
- Dashboard with ticket counts and a 7-day chart of submitted and resolved tickets

### Technicians
- Sign up with a specialty: Hardware, Software, Network, Account, Printer or Others
- Receive tickets automatically, matched by specialty and current workload
- Work on one ticket at a time; the next one starts automatically when the current one is resolved
- Escalate a ticket to another online technician
- Move a ticket to the shared Unresolved pool, where any other technician can take it
- Shared history of every resolved ticket
- Dashboard with workload counts and a 7-day chart of resolved tickets

### Automatic behavior
- Tickets submitted while no technician is online are marked `Unassigned` and handed out when a technician logs in
- When a technician logs out, their Pending tickets move to other online technicians (their In Progress ticket stays with them)
- A technician who escalated or gave up on a ticket never receives it again
- On startup, every account is reset to offline, in case the app was closed without logging out

---

## Data Structures and Algorithms

| Concept | Where | Purpose |
| --- | --- | --- |
| Multi-level queue (four `ArrayDeque`s) | `TicketManager.Schedule`, `loadScheduledTickets()` | Orders tickets Critical → High → Medium → Low, first-in-first-out within each level. O(n). |
| Greedy assignment | `pickTechnician()`, `specialtyChain()` | Picks the best-fitting specialty, then the technician with the lowest load (total open repair minutes). Falls back to the least busy technician. O(T) per ticket for T online technicians. |
| Linear minimum scan | `promoteNextTicket()` | Starts the technician's highest-priority Pending ticket. A strict `<` keeps the oldest ticket on ties. |
| Running total in a `HashMap` | `addToStack()` | Accumulates repair minutes per technician in queue order to estimate waiting time. |
| `HashSet` | `triedSet()`, `getOnlineTechnicians()` | O(1) check that keeps a ticket away from technicians who already tried it. |
| `HashMap<LocalDate, Integer>` | `DashboardStats` | Counts tickets per day for the dashboard charts. |
| Additive estimate | `repairTime()` | Repair minutes = category time + device time + priority time. |

### Repair time table (minutes)

| Category | Time | Device | Time | Priority | Time |
| --- | --- | --- | --- | --- | --- |
| Hardware | 60 | Computer | 30 | Low | 30 |
| Software | 30 | AirCon | 60 | Medium | 20 |
| Network | 45 | Printer | 30 | High | 10 |
| Account | 20 | Laptop | 30 | Critical | 0 |
| Other | 30 | Projector | 45 | | |
| | | Other | 20 | | |

### Specialty fallback chain

| Ticket | Specialists tried, in order |
| --- | --- |
| Device is Printer | Printer, then the category's chain below |
| Hardware | Hardware |
| Network | Network → Hardware |
| Software | Software |
| Account | Account → Software |
| Other | Others |

If nobody with a matching specialty is online, the ticket goes to the least busy online technician. If no technician is online, it stays `Unassigned`.

---

## Tech Stack

- **Java** with **JavaFX** (FXML screens, one shared `styles.css`)
- **Microsoft Access** database (`HDTS_Database.accdb`)
- **UCanAccess** JDBC driver

---

## Getting Started

### Requirements
- A JDK with JavaFX available (either a JavaFX-bundled JDK or the OpenJFX libraries added to the project)
- The UCanAccess driver and its dependencies on the classpath
- `HDTS_Database.accdb` in the working directory the app runs from (the connection URL is `jdbc:ucanaccess://HDTS_Database.accdb`)

### Run
Run the `main` method in `com.example.fxample.Launcher`.

On startup, the app sets every account offline and adds the `TriedBy` column to the `Tickets` table if it is missing.

### First use
1. Click **Create an account** and register at least one Student and one Technician.
2. Log in as the Technician once so the account is online.
3. Log in as the Student and submit a ticket from **Ticket overview → New ticket**.

---

## Database

### `RegisteredAccounts`
| Column | Notes |
| --- | --- |
| `StudentID` | Login ID, unique |
| `Password` | |
| `Type` | `Student` or `Technician` |
| `Specialty` | Hardware, Software, Network, Account, Printer, Others |
| `FullName` | Also used as the technician's name on tickets |
| `Online` | Boolean |

### `Tickets`
| Column | Notes |
| --- | --- |
| `TicketID` | AutoNumber; also gives submission order |
| `StudentID`, `FullName` | Who submitted it |
| `Priority`, `Category`, `Device`, `Room`, `Unit` | From the New Ticket form |
| `Description` | Short Text (255) |
| `Status` | `Pending`, `In Progress`, `Resolved`, `Unresolved`, `Canceled` |
| `Technician` | Assigned technician's full name, `Unassigned`, or `Unresolved` |
| `Repair Time` | Minutes, from `repairTime()` |
| `Estimated Time` | Stored as 0; the wait is computed live when the queue loads |
| `Date Submitted`, `Date Resolved` | `Date Resolved` is also used for canceled tickets |
| `TriedBy` | Technicians who passed the ticket on, stored like `\|Ana\|Ben\|` |

### Ticket lifecycle

```
            submit
              │
     ┌────────┴─────────┐
 no tech online     tech assigned
     │                  │
 Unassigned ──login──► Pending ──(technician free)──► In Progress ──► Resolved
                        ▲                                 │
                        │ escalate / take                 │ move to Unresolved
                        └──────────── Unresolved ◄────────┘

 Student can cancel any open ticket ──► Canceled
```

---

## Project Structure

```
com.example.fxample
├── Launcher.java                  Entry point
├── Application.java               JavaFX app: startup reset, schema check, logout on close
├── Database.java                  UCanAccess connection
├── UserOnline.java                The logged-in user; logout and ticket hand-off
├── Navigation.java                Swaps screens without resizing the window
├── Ticket.java                    Ticket model
├── TicketManager.java             Queue, assignment, escalation, history, all ticket logic
├── DashboardStats.java            Dashboard counts and chart data
├── BenchmarkMain.java             Performance benchmark (separate main)
│
├── LoginController.java           Login.fxml
├── SignUpController.java          SignUp.fxml
├── StudentDashboardController.java    StudentDashboard.fxml
├── StudentOverviewController.java     StudentOverview.fxml
├── StudentHistoryController.java      StudentHistory.fxml
├── NewTicketController.java           NewTicket.fxml (dialog)
├── TechnicianDashboardController.java TechnicianDashboard.fxml
├── TechnicianOverviewController.java  TechnicianOverview.fxml
├── TechnicianHistoryController.java   TechnicianHistory.fxml
├── EscalateController.java            Escalate.fxml (dialog)
└── TechnicianAccountsController.java  TechnicianAccounts.fxml (placeholder, not used yet)

resources
├── *.fxml
├── styles.css
└── TicketSolutions.png            Window icon
```

---

## Benchmark

`BenchmarkMain` measures the average time of `loadScheduledTickets()` and `pickTechnician()` at 100, 500 and 1000 tickets (3 warm-up runs, 20 timed runs each) and prints how much each grows compared with the previous size.

> **Run it on a copy of the database**, with the main app closed. It inserts temporary technicians and tickets (IDs starting with `BENCH`) and deletes them when it finishes.

---

## Known Limitations

- Passwords are stored in plain text.
- Only one person can be logged in per app window, and Access supports limited concurrent writers.
- Scheduling is non-preemptive: a new Critical ticket waits until the technician finishes their current ticket.
- The Technician Accounts screen is a placeholder.
