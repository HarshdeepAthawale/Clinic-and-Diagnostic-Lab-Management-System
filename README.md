# Clinic and Diagnostic Lab Management System

A beginner-friendly Java web application built with only Java 21 and JDK APIs.

## Technology

- Java 21
- JDK `HttpServer` for HTTP requests
- Java collections for application data
- Java text blocks for server-generated HTML
- JDK `HttpClient` and normal assertions for tests

There is no JavaScript, Node.js, Maven, Gradle, Spring, Thymeleaf, database driver, Docker requirement, or external library.

## Run the project

Make sure Java 21 or newer is installed:

```powershell
java -version
javac -version
```

Then run:

```powershell
cd backend
.\run.ps1
```

Open [http://localhost:8080](http://localhost:8080).

All demo users use `Demo@12345`. For example, sign in as `doctor@demo.cdlms.dev` or `reception@demo.cdlms.dev`.

## Run the tests

```powershell
cd backend
.\test.ps1
```

## Project structure

```text
backend/
  src/com/cdlms/
    Main.java          starts the server
    ClinicServer.java  handles routes, forms and cookies
    ClinicData.java    stores the clinic data
    Security.java      handles users and sessions
    Pages.java         generates HTML and CSS
  test/com/cdlms/
    AppTest.java       dependency-free tests
  build.ps1
  run.ps1
  test.ps1
```

The application intentionally stores data in memory. It resets to the supplied demo data on restart. A real database requires a vendor JDBC driver, which would violate the strict JDK-only requirement.
