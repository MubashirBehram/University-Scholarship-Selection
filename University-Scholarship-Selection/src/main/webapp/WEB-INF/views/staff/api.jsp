<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="REST API | University Scholarship Office"/>
<%@ include file="../fragments/head.jspf" %>
<section class="dashboard-heading">
  <div>
    <h1>REST API</h1>
    <p>Other university systems can read and change scholarship records as JSON. Try a request below.</p>
  </div>
  <a class="button secondary" href="${pageContext.request.contextPath}/staff/dashboard">Back to dashboard</a>
</section>

<section class="management-grid">
  <article class="form-card">
    <h2>Send a request</h2>
    <form id="api-form" data-base="${pageContext.request.contextPath}/api/" data-csrf="<c:out value='${csrfToken}'/>">
      <label for="api-example">Start from an example</label>
      <select id="api-example">
        <option value="list">GET: list all batches</option>
        <option value="search">GET: search students by name</option>
        <option value="create">POST: add a batch</option>
        <option value="update">PUT: change a batch</option>
        <option value="delete">DELETE: remove a batch</option>
      </select>
      <div class="api-address">
        <div>
          <label for="api-method">Method</label>
          <select id="api-method">
            <option>GET</option><option>POST</option><option>PUT</option><option>DELETE</option>
          </select>
        </div>
        <div>
          <label for="api-path">Address after /api/</label>
          <input id="api-path" type="text" value="batches" autocomplete="off" spellcheck="false" required>
        </div>
      </div>
      <label for="api-body">JSON body (POST and PUT only)</label>
      <textarea id="api-body" class="code" rows="6" spellcheck="false"></textarea>
      <button class="button primary" type="submit">Send request</button>
    </form>
    <p class="form-footnote">PUT, POST, and DELETE change the real database.</p>
  </article>

  <article class="form-card">
    <h2>Response</h2>
    <p class="muted" id="api-status" role="status">Nothing sent yet.</p>
    <pre class="code api-output" id="api-output" tabindex="0" aria-label="Response body"></pre>
  </article>
</section>

<section class="dashboard-section">
  <div class="section-heading compact">
    <h2>Addresses</h2>
    <p>Programs such as Postman sign in with HTTP Basic authentication, using a staff username and password.</p>
  </div>
  <div class="table-wrap">
    <table>
      <thead><tr><th>Address</th><th>Fields for POST</th><th>Fields for PUT</th></tr></thead>
      <tbody>
        <tr><td><strong>/api/students</strong></td><td>student_id, full_name, email, batch_id, period_code, gpa</td><td>full_name, email, batch_id</td></tr>
        <tr><td><strong>/api/results</strong></td><td>student_id, period_code, gpa</td><td>gpa</td></tr>
        <tr><td><strong>/api/rules</strong></td><td>batch_id, period_code, slots_per_batch, minimum_gpa</td><td>slots_per_batch, minimum_gpa</td></tr>
        <tr><td><strong>/api/batches</strong></td><td>batch_name, program_name</td><td>batch_name, program_name</td></tr>
        <tr><td><strong>/api/periods</strong></td><td>period_code</td><td>period_code</td></tr>
      </tbody>
    </table>
  </div>
  <p class="form-footnote">GET and POST use the address shown. Add /ID to read one record, or to use PUT and DELETE.</p>
</section>
<script src="${pageContext.request.contextPath}/assets/js/api.js" defer></script>
<%@ include file="../fragments/foot.jspf" %>
