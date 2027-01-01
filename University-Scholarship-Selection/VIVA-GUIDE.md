# Viva guide

Each marking criterion, where it is in the code, how to show it, and questions you may be asked. Open each file and follow the code while you read.

## 1. Database and CRUD

- **Files:** `config/Db.java` (connection), `config/ScholarshipRecordsDao.java` and `config/StaffUserDao.java` (SQL), `web/RecordsService.java` (validation), `schema.sql` (tables).
- **Show:** Records page: add, edit, and delete a batch. Then refresh the table in phpMyAdmin.
- **Student search:** `web/StudentLookupServlet.java` and `staff/student.jsp`. Type an ID on the dashboard. The servlet checks the ID, three DAO queries load the details, results, and scholarship history, and the JSP shows them. `LEFT JOIN` keeps a ranked student in the list even when there is no check or email yet.
- **How do you prevent SQL injection?** Every value is bound with `PreparedStatement`, so input is never part of the SQL text.
- **What is a transaction here for?** Adding a student writes to two tables. If the second insert fails, `rollback()` undoes the first.
- **Why can't I delete a batch that has students?** A foreign key blocks it (error 1451). `Web.conflictMessage` turns that into a readable message.

## 2. REST API

- **Files:** `web/ApiServlet.java`, `web/ApiAuthFilter.java`, page `staff/api.jsp`.
- **Show:** REST API page: run the GET, POST, PUT, and DELETE examples in that order.
- **What makes it RESTful?** The URL names the resource (`/api/batches/5`), the HTTP method names the action, and the status code tells the result.
- **Status codes used:** 200 OK, 201 created, 204 deleted, 400 invalid data, 401 not signed in, 404 not found, 409 conflict, 415 not JSON.
- **POST or PUT?** POST creates a new record and the server gives it an ID. PUT updates the record at a known address, and repeating it gives the same result.
- **How is it protected?** HTTP Basic sign-in for programs such as Postman. The web page uses the login session plus a CSRF token.

## 3. User interface

- **Files:** `WEB-INF/views/*.jsp`, `assets/css/site.css`. The shared header and footer are in `views/fragments`.
- **HCI points:** same layout on every page, errors beside the field, typed values are kept after an error, delete asks for confirmation, keyboard focus is visible, and it works on a phone.

## 4. Unit testing

- **Files:** `src/test/java`. Run `ant test` and it should say `OK (47 tests)`.
- **Unit or functional test?** A unit test checks one class alone. A functional test uses the running application. The test case document has both.
- **A bug the tests found:** every last-place winner was marked as tied. See `TopNPerBatchStrategyTest.doesNotReportATieWhenOnlyOneStudentIsAtTheCutoff`.

## 5. Threads

- **Files:** `web/RankingExecutorListener.java` (creates threads), `web/CandidateRankingServlet.java` (ranking), `workflow/ScholarshipSelectionFacade.java` (emails).
- **Where are threads used?** Ranking runs one task per batch on a pool of 2 to 8 threads. Emails go to one background thread, so staff do not wait for the mail server. The FAQ server has a pool of 4.
- **Why a thread pool?** Creating a thread costs time and memory. A pool reuses threads and limits how many run.
- **What is a `Future`?** A handle to a result that is not ready yet. `get()` waits for it.
- **Two staff confirm at the same moment?** `SELECT ... FOR UPDATE` locks the row. The second person waits, then sees the awards are already confirmed.

## 6. Sockets

- **Files:** `chatbot/FaqSocketServer.java`, `chatbot/FaqSocketClient.java`, `web/FaqChatServlet.java`.
- **Path of a question:** browser, then `FaqChatServlet`, then TCP socket on port 5051, then `FaqSocketServer`, then the answer comes back the same way.
- **`ServerSocket` or `Socket`?** `ServerSocket` waits for connections with `accept()`. `Socket` is one connection between two programs.
- **Why TCP and not UDP?** TCP delivers every byte in order. UDP can lose messages.
- **Can it serve many clients?** Yes. `accept()` runs on one thread, and each client is answered on a pool thread.

## 7. Hosting

- **Files:** `Dockerfile`, `scripts/start-tomcat-container.sh`. Steps are in `README.md`.
- **What is a WAR file?** The packaged web application that Tomcat runs.
- **Live site:** https://university-scholarship-selection.vercel.app. Vercel builds the Dockerfile and runs Tomcat. TiDB Cloud holds the database.
- **Why does the online version wait for emails?** Vercel can pause the app between requests, which would stall the email thread. `EMAIL_WAIT_SECONDS` makes the request wait up to 25 seconds. On your own computer it does not wait.
- **Where are passwords kept?** In environment variables on the host, never in the code.

## 8. Validation and exceptions

- **Files:** `web/Web.java`, `web/RecordValidator.java`, `web.xml`, `views/error.jsp`.
- **Show:** register with username `ayesha` (no number), then password `scholarship1!` (no uppercase letter).
- **Why check on the server too?** Browser checks can be skipped, for example by calling the API directly.
- **How are passwords stored?** As a PBKDF2 hash with a random salt and 210,000 rounds. The original cannot be read back.
- **What happens on an unexpected error?** `web.xml` sends it to `error.jsp`. The details go to the Tomcat log only.

## Design patterns

- **Strategy:** `TopNPerBatchStrategy` is the ranking rule and can be replaced.
- **Facade:** `ScholarshipSelectionFacade` hides the steps of confirming awards behind one method.
- **MVC:** servlets are the controllers, JSP pages are the views, and the DAO, service, and workflow classes are the model.
- **Observer:** `EmailNotificationService` is told when awards are confirmed or a check is prepared, and sends the emails.
- **DAO:** `ScholarshipRecordsDao` and `StaffUserDao` hold the SQL for records and staff accounts. The ranking, review, checks, and messages servlets run their own queries.
