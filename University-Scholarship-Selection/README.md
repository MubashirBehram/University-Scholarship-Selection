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
3. Optionally import `src/main/resources/demo-data.sql` to create synthetic batches, results, and rules. Replace the `example.edu` addresses before enabling mail.
4. Configure these environment variables before starting Tomcat:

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

### Deploy to Vercel (Container Runtime beta)

The root `Dockerfile` builds and tests the WAR, then runs it in Tomcat with the app deployed at `/`. Vercel's Container Runtime is in beta and supplies a free `*.vercel.app` deployment address on its Hobby plan, subject to that plan's usage limits.

1. Push the project to GitHub. In Vercel, import the repository and set its **Root Directory** to `University-Scholarship-Selection` because the repository also contains files outside the Java project folder.
2. Select the **Container** framework preset if Vercel does not detect the Dockerfile automatically.
3. Configure `DB_URL`, `DB_USER`, `DB_PASSWORD`, and a private `STAFF_INVITE_CODE` in Vercel's environment-variable settings. `DB_URL` must point to an externally hosted MariaDB/MySQL database, for example `jdbc:mariadb://db-host:3306/university_scholarship`; do not use `localhost` or the local XAMPP address. Follow the database provider's TLS requirements.
4. Deploy. The container listens on port 80 by default; if changing it, set Vercel's `PORT` environment variable to the same port.

Vercel does not provide this app's MariaDB database. Arrange an external database separately, apply `src/main/resources/schema.sql`, and use a database account with a strong password. The Docker build runs `ant clean test war`, so a deployment build fails if compilation or JUnit tests fail. The FAQ TCP listener binds to loopback port 5051 inside the app container and is not exposed as a public port.

This is suitable for a low-traffic demonstration, not production student records: the Container Runtime is beta, free-plan usage is limited, and Tomcat's in-memory login sessions can be lost when an idle container is stopped or restarted. Do not upload real student data or secrets to source control.

### Open in Apache NetBeans

Open the project folder in NetBeans using **File > Open Project**. NetBeans uses the included `nbproject\project.xml` and `build.xml` files to load it as an Ant freeform project. If the folder was already shown as `[unloadable]`, close the Open Project dialog, reopen it, and select the same project folder again.

## Initial staff account

Use the staff registration page and the demo invitation code `qwerty123` to create the first staff account. Set `STAFF_INVITE_CODE` to a private value before sharing the app or using it outside a local demonstration. Passwords are stored using PBKDF2; login sessions are staff-only.

Staff registration requires a 2-120 character name containing letters and common name punctuation, and a 12-128 character password containing uppercase and lowercase letters, a number, and a symbol.

## Current features

The application includes:

1. Home, staff registration, staff sign-in, and Contact Us pages.
2. Client- and server-side validation for forms, email addresses, and strong passwords.
3. Staff authentication and protected dashboard and record-management pages.
4. Database-backed student result and scholarship-rule entry.
5. GPA-based candidate ranking within each batch, with configured minimum GPA, scholarship slots, and cutoff-tie handling.
6. Candidate review pages backed by saved selection runs.
7. A fixed-answer FAQ assistant served through a localhost-only Java TCP socket server.
8. JUnit tests for ranking rules and password validation (`ant test`).

Award confirmation, payment-check preparation, and real SMTP notifications are not active features. The portal is staff-facing; students do not apply directly through it.

## FAQ assistant and tests

The **FAQ assistant** link opens `/chatbot`. Its page sends a question to a servlet. The servlet checks the input and calls `FaqSocketClient`, which sends the question over a TCP socket to `FaqSocketServer` on `127.0.0.1:5051`. Like the lab example, the server uses `ServerSocket.accept()` to wait for the client and reads/writes through buffered streams. This app's simple protocol is one question line followed by one answer line, then the connection closes. The listener starts and stops the server with Tomcat. The socket is available only on this computer; it does not access the database. If port 5051 is already occupied, Tomcat reports that the FAQ service could not start.

JUnit 4.13.2 and Hamcrest 1.3 are test-only dependencies in `test-lib`; they are not packaged into the web application. Run `ant test` from this project directory to compile and run the ranking and password-validation tests. Run `ant clean war` (or the VS Code **Scholarship Portal: Build and Run** task) to rebuild and deploy the app.

## Understanding the Servlets

A **servlet** is a Java request handler that Tomcat calls when a browser visits its URL. The `@WebServlet` annotation connects a URL to a Java class. `doGet` usually displays a page; `doPost` usually handles a submitted form. The servlet can put data on the request with `setAttribute` and `forward` to a JSP, which builds the page the browser sees. A redirect tells the browser to make a new request.

For example, the FAQ page sends a question to `/faq-chat`. Tomcat calls `FaqChatServlet.doPost`; it validates the question, calls `FaqSocketClient`, and writes the answer to the HTTP response. The browser then displays that answer. The socket server does not replace the servlet: the servlet connects the browser's HTTP request to the separate TCP FAQ service.

| URL | Servlet | Purpose |
|---|---|---|
| `/` | `HomeServlet` | Forwards the home-page request to `home.jsp`. |
| `/login` and `/logout` | `AuthServlet` | Displays sign-in, checks submitted credentials, or ends the session. |
| `/staff/records` | `ScholarshipRecordsServlet` | Displays record forms and handles saving student results or scholarship rules. |
| `/staff/ranking` | `CandidateRankingServlet` | Handles a ranking submission and saves the ranked candidates. |
| `/faq-chat` | `FaqChatServlet` | Validates a question and returns the fixed FAQ answer. |

## Prototype boundaries

- This prototype does not connect to an existing university student-information/results system. Student and result records must be loaded into the database before a staff member releases a result period.
- Scholarship rules can be added or updated from `/staff/records` for any `IMPORTED` result period. Batch creation and result-period creation are still done directly in the database.
- The included demo records are synthetic. Replace them with authorized test data before demonstrating the workflow.
