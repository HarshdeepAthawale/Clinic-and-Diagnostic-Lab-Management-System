# Clinic and Diagnostic Lab Management System (CDLMS)

CDLMS is a full-featured web application that manages the end-to-end workflow of a combined clinic and diagnostic laboratory — from patient registration and doctor consultations through lab sample processing, result verification, report generation, billing, and admin analytics.

Built as a beginner-friendly Java project using only Java 21 and standard JDK APIs, with no external libraries, frameworks, or databases.

---

## Technology

| Layer | Technology |
|-------|-----------|
| Language | Java 21 |
| HTTP server | JDK `com.sun.net.httpserver.HttpServer` |
| HTML generation | Java text blocks (server-rendered pages) |
| Data storage | Java records + `ArrayList` (in-memory) |
| Auth / sessions | Cookie-based sessions with CSRF protection |
| Tests | JDK `HttpClient` + plain assertions |
| Build / run | PowerShell scripts (`run.ps1`, `test.ps1`) |

There is no JavaScript, Node.js, Maven, Gradle, Spring, Thymeleaf, database driver, Docker requirement, or external library.

---

## Roles

The system has six roles, each with a distinct set of screens:

| Role | What they do |
|------|-------------|
| **Reception** | Register patients, manage the appointment queue, process billing and payments |
| **Doctor** | View schedule, conduct consultations, write prescriptions, order lab tests |
| **Lab Technician** | Collect and log samples, receive samples, enter test results |
| **Pathologist** | Verify results and digitally sign off before a report can be issued |
| **Admin** | View analytics dashboard, manage staff accounts, monitor inventory |
| **Patient** | Book appointments, track sample progress, download reports, pay invoices |

Demo accounts (all use password `Demo@12345`):

```
reception@demo.cdlms.dev
doctor@demo.cdlms.dev
lab@demo.cdlms.dev
pathologist@demo.cdlms.dev
admin@demo.cdlms.dev
patient@demo.cdlms.dev
```

---

## Application Flow

### Core end-to-end flow

```
Patient books appointment
        │
        ▼
Receptionist registers the patient and assigns a queue token
        │
        ▼
Doctor conducts consultation, writes prescription, orders lab test(s)
        │
        ▼
Lab Technician collects the sample and logs it (tube type, timestamp, staff ID)
        │
        ▼
Sample received at lab — inspected and either Received or Rejected (reason logged)
        │
        ▼
Technician runs the test and enters the result
        │
        ▼
Pathologist reviews the result — verifies and signs, or returns for retest
        │
        ▼
Report generated (PDF, dispatched to patient)
        │
        ▼
Invoice created (consultation fee + test charges) → payment collected at counter
```

### Sample state machine

```
Ordered → Collected → Received at Lab → In Testing → Result Entered → Verified → Report Generated → Dispatched
                              │                │
                              ▼                ▼
                           Rejected        Rejected
                      (quality check)   (sample exhausted)
                              │                │
                              └────────────────┘
                                       │
                              Notify front desk → patient redraw
```

A result returned by the pathologist sends the same sample back to **In Testing** while keeping the original result on record.

---

## How the Application Works

### Server
`ClinicServer.java` registers a single root context on `HttpServer` and routes all requests by method + path. Each route reads the session cookie to identify the user, checks their role, then calls the appropriate `ClinicData` method and renders a response with `Pages.java`.

### Data
`ClinicData.java` holds the application state as plain Java records in `ArrayList` collections. The class is thread-safe on mutations (`synchronized`). Data resets to built-in demo values on each restart — no persistence layer is needed for this project.

### HTML
`Pages.java` generates every screen as a Java text block. Navigation, tables, forms, and status badges are built directly in Java strings. There is no template engine.

### Auth & Sessions
`Security.java` manages user accounts, password checks, and an in-memory session map keyed to a secure random cookie. Each request is authenticated from that cookie before routing.

### Tests
`AppTest.java` starts a real `ClinicServer` on a random port, fires HTTP requests with `java.net.http.HttpClient`, and asserts on status codes and response bodies — no mocking.

---

## Run the project

Ensure Java 21 or newer is installed:

```powershell
java -version
javac -version
```

Then:

```powershell
cd backend
.\run.ps1
```

Open [http://localhost:8080](http://localhost:8080).

## Run the tests

```powershell
cd backend
.\test.ps1
```

---

## Project structure

```text
backend/
  src/com/cdlms/
    Main.java           starts the server
    ClinicServer.java   handles routes, forms and cookies
    ClinicData.java     stores clinic data (in-memory records)
    Security.java       handles users and sessions
    Pages.java          generates HTML and CSS
  test/com/cdlms/
    AppTest.java        dependency-free integration tests
  build.ps1
  run.ps1
  test.ps1

Docs/                   design documents, schema, decisions, appflow
phases/                 phase-by-phase build plan (01–10)
```
