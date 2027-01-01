# University Scholarship Selection Portal

A staff-facing Java Servlet/JSP and MariaDB application for managing scholarship records and preparing ranked candidate lists.

## Stack

- Java 17+, Jakarta Servlet 6, JSP/JSTL
- MySQL/MariaDB with XAMPP and MariaDB Connector/J
- Apache Tomcat 10.1
- Apache Ant

## Database setup

1. Start MySQL from XAMPP.
2. In phpMyAdmin, import `src/main/resources/schema.sql`.
3. If your database was created before January 2027, also import `src/main/resources/upgrade-2027.sql` once. It adds the `username` and `resolved` columns and keeps your data.
4. Optionally import `src/main/resources/demo-data.sql` to create synthetic batches, results, and rules. Replace the `example.edu` addresses before enabling mail.
5. Configure these environment variables before starting Tomcat:

   - `DB_URL`: e.g. `jdbc:mariadb://localhost:3307/university_scholarship`
   - `DB_USER`
   - `DB_PASSWORD`
   - `STAFF_INVITE_CODE`: overrides the local demo invitation code (`qwerty123`)

Example PowerShell setup for a local XAMPP MariaDB server (adjust the username/password to match your MySQL settings):

```powershell
$env:DB_URL = "jdbc:mariadb://localhost:3307/university_scholarship"
$env:DB_USER = "root"
$env:DB_PASSWORD = "<your local database password>"
$env:STAFF_INVITE_CODE = "<choose a private invitation code>"
```

For the included XAMPP setup, the application defaults to MariaDB on port `3307` with the `root` user and an empty local password when these database variables are not supplied. Set the variables explicitly for any non-default or shared database.

Do not commit real passwords, SMTP credentials, invite codes, or student data. The included SQL demo records are synthetic.

## Ant build and deploy

Install Apache Ant and Tomcat 10.1, then run from this directory:

```text
ant clean war
```

The generated file is `dist\scholarship-selection.war`. Copy it into Tomcat's `webapps` directory and start Tomcat. The required dependency JARs are stored in `lib`, as expected for an Ant/NetBeans-style Java web project.

### Run from VS Code

Open the project folder in VS Code and run **Scholarship Portal: Build and Run** from the Tasks menu (`Ctrl+Shift+B`). It builds the WAR, copies it to Tomcat, and opens the portal at `http://localhost:8081/scholarship-selection/`. Use **Scholarship Portal: Stop** to stop Tomcat. The launcher defaults to `C:\Users\<your-user>\Tools\apache-tomcat-10.1.34`; set `CATALINA_HOME` if Tomcat is installed elsewhere.

### Host it online (Vercel and TiDB Cloud)

Live site: https://university-scholarship-selection.vercel.app

Vercel builds the `Dockerfile` and runs it as a container. TiDB Cloud Starter supplies the MySQL-compatible database. Every push to `main` publishes a new version. Other branches get a preview address.

1. Create a free TiDB Cloud Starter instance (MySQL compatible). In its SQL editor, run `schema.sql`, then `demo-data.sql`. For a database made before January 2027, run `upgrade-2027.sql` instead.
2. In Vercel, import the GitHub repository. Set **Root Directory** to `University-Scholarship-Selection` and choose the **Container** preset if Vercel does not detect the Dockerfile.
3. Add these environment variables. The database values come from TiDB's **Connect** window:
   - `DB_URL`: `jdbc:mariadb://<host>:4000/university_scholarship?sslMode=verify-full`
   - `DB_USER` and `DB_PASSWORD`
   - `STAFF_INVITE_CODE`: a private code. The container refuses to start with the demo code.
   - `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD`, and `SMTP_FROM`, if award emails should be sent.
4. Deploy. The build also runs the unit tests and stops if one fails.

`vercel.json` runs the app in Singapore (`sin1`), the same region as the database, so pages load faster.

The first visit after a quiet period takes a few seconds while the container starts. Signing in again may be needed after that. Use synthetic data only.

### Open in Apache NetBeans

Open the project folder in NetBeans using **File > Open Project**. NetBeans uses the included `nbproject\project.xml` and `build.xml` files to load it as an Ant freeform project. If the folder was already shown as `[unloadable]`, close the Open Project dialog, reopen it, and select the same project folder again.

## Initial staff account

Use the staff registration page and the demo invitation code `qwerty123` to create the first staff account. Set `STAFF_INVITE_CODE` to a private value before sharing the app or using it outside a local demonstration. Passwords are stored using PBKDF2; login sessions are staff-only.

Staff registration requires a full name of 12-120 characters (letters and spaces only), a username of 4-30 characters with both letters and numbers, a valid work email, and a password of 12-128 characters with uppercase and lowercase letters, a number, and a symbol. Staff can sign in with the username or the email.

## Current features

The application includes:

1. Home, staff registration, staff sign-in, and Contact Us pages.
2. Client- and server-side validation for forms, email addresses, and strong passwords.
3. Staff authentication and protected dashboard and record-management pages.
4. List, add, edit, and delete for students, results, scholarship rules, batches, and result periods, plus contact messages (resolve, reopen, delete) and the staff member's own account. Released results are read only, and a student on an unconfirmed ranked list cannot be changed until that run is discarded.
5. GPA-based candidate ranking within each batch, with configured minimum GPA, scholarship slots, and cutoff-tie handling.
6. Candidate review pages backed by saved selection runs.
7. A fixed-answer FAQ assistant served through a localhost-only Java TCP socket server.
8. A REST API at `/api`, with a test page at `/staff/api`.
9. Ranking, award emails, and FAQ clients handled on background threads.
10. 47 JUnit tests (`ant test`). Functional results are in the test case document.
11. Student search by ID, from the dashboard or by clicking an ID in Records.

Staff confirm awards once per result period, which releases the period and queues one payment check per winner. Winners are emailed through SMTP when `SMTP_HOST` is set, and every attempt is recorded in the `email_logs` table. The portal is staff-facing; students do not apply directly through it.

## REST API

Resources: `students`, `results`, `rules`, `batches`, and `periods`. Sign in with HTTP Basic authentication, using a staff username and password.

| Method | Address | Result |
|---|---|---|
| GET | `/api/students?q=demo` | 200 and a list |
| GET | `/api/students/DEMO-001` | 200 and one record |
| POST | `/api/batches` | 201 and the new record |
| PUT | `/api/batches/5` | 200 and the updated record |
| DELETE | `/api/batches/5` | 204 |

Errors are JSON, for example `{"error": "..."}`, with status 400, 401, 404, 409, or 415.

```text
curl -u ayesha24:YourPassword -H "Content-Type: application/json" -d "{\"batch_name\":\"BSIT-2027\",\"program_name\":\"BS IT\"}" http://localhost:8081/scholarship-selection/api/batches
```

## FAQ assistant and tests

The **FAQ assistant** link opens `/chatbot`. Its page sends a question to a servlet. The servlet checks the input and calls `FaqSocketClient`, which sends the question over a TCP socket to `FaqSocketServer` on `127.0.0.1:5051`. Like the lab example, the server uses `ServerSocket.accept()` to wait for the client and reads/writes through buffered streams. This app's simple protocol is one question line followed by one answer line, then the connection closes. The listener starts and stops the server with Tomcat. The socket is available only on this computer; it does not access the database. Each client is answered on a pool thread. If port 5051 is already in use, only the FAQ page is affected and the rest of the portal still works.

JUnit 4.13.2 and Hamcrest 1.3 are test-only dependencies in `test-lib`; they are not packaged into the web application. Run `ant test` from this project directory to compile and run all tests. Run `ant clean war` (or the VS Code **Scholarship Portal: Build and Run** task) to rebuild and deploy the app.

## Understanding the Servlets

A **servlet** is a Java request handler that Tomcat calls when a browser visits its URL. The `@WebServlet` annotation connects a URL to a Java class. `doGet` usually displays a page; `doPost` usually handles a submitted form. The servlet can put data on the request with `setAttribute` and `forward` to a JSP, which builds the page the browser sees. A redirect tells the browser to make a new request.

For example, the FAQ page sends a question to `/faq-chat`. Tomcat calls `FaqChatServlet.doPost`; it validates the question, calls `FaqSocketClient`, and writes the answer to the HTTP response. The browser then displays that answer. The socket server does not replace the servlet: the servlet connects the browser's HTTP request to the separate TCP FAQ service.

| URL | Servlet | Purpose |
|---|---|---|
| `/` | `HomeServlet` | Forwards the home-page request to `home.jsp`. |
| `/login` and `/logout` | `AuthServlet` | Displays sign-in, checks submitted credentials, or ends the session. |
| `/staff/records` | `ScholarshipRecordsServlet` | Lists, adds, edits, and deletes students, results, scholarship rules, batches, and result periods. |
| `/staff/student` | `StudentLookupServlet` | Finds one student by ID and shows their details, results, and scholarship history. |
| `/staff/ranking` | `CandidateRankingServlet` | Handles a ranking submission and saves the ranked candidates. |
| `/staff/account` | `StaffAccountServlet` | Updates or deletes the signed-in staff account. |
| `/api/*` | `ApiServlet` | REST API for the same records. |
| `/faq-chat` | `FaqChatServlet` | Validates a question and returns the fixed FAQ answer. |

## Prototype boundaries

- This prototype does not connect to an existing university student-information/results system. Student and result records must be loaded into the database before a staff member releases a result period.
- Scholarship rules can be added or updated from `/staff/records` for any `IMPORTED` result period.
- The included demo records are synthetic. Replace them with authorized test data before demonstrating the workflow.
