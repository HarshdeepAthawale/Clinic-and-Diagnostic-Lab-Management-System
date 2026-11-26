# JDK only clinic application

This application uses Java 21 and only APIs included with the JDK. It does not use Maven, Gradle, Spring, Thymeleaf, JavaScript, Node.js, a database driver, or any third-party library.

## Run

```powershell
cd backend
.\run.ps1
```

Open `http://localhost:8080`. All demo accounts use `Demo@12345`:

- `reception@demo.cdlms.dev`
- `doctor@demo.cdlms.dev`
- `lab@demo.cdlms.dev`
- `pathologist@demo.cdlms.dev`
- `admin@demo.cdlms.dev`
- `patient@demo.cdlms.dev`

## Test

```powershell
.\test.ps1
```

Data is stored in memory and returns to the demo values when the server restarts. This keeps the project dependency-free and easy to understand.
