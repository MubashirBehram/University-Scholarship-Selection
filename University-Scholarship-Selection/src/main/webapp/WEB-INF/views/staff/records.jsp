<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Manage records | University Scholarship Office"/>
<%@ include file="../fragments/head.jspf" %>
<section class="dashboard-heading">
  <div>
    <span class="eyebrow">Database management</span>
    <h1>Manage scholarship records</h1>
    <p>Add student results and configure scholarship rules. Both forms save directly to the database.</p>
  </div>
  <a class="button secondary" href="${pageContext.request.contextPath}/staff/dashboard">Back to dashboard</a>
</section>

<c:if test="${not empty flashMessage}">
  <div class="notice ${flashType}" role="status"><c:out value="${flashMessage}"/></div>
</c:if>

<c:if test="${empty batches or empty periods}">
  <div class="notice warning" role="status">Add at least one batch and one result period to the database before entering records.</div>
</c:if>

<section class="management-grid">
  <article class="form-card">
    <span class="eyebrow">Student academic record</span>
    <h2>Add student and result</h2>
    <p class="muted">The student and their result are saved together. Student IDs must be unique.</p>
    <form method="post" action="${pageContext.request.contextPath}/staff/records">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <input type="hidden" name="action" value="add-student-result">
      <label for="studentId">Student ID</label>
      <input id="studentId" name="studentId" type="text" minlength="2" maxlength="32"
             title="Use 2-32 letters, numbers, or hyphens." required>
      <label for="fullName">Full name</label>
      <input id="fullName" name="fullName" type="text" minlength="2" maxlength="120" autocomplete="name" required>
      <label for="email">Student email</label>
      <input id="email" name="email" type="email" maxlength="254" autocomplete="email" required>
      <label for="studentBatch">Batch</label>
      <select id="studentBatch" name="batchId" required>
        <option value="">Select a batch</option>
        <c:forEach var="batch" items="${batches}">
          <option value="<c:out value='${batch.id}'/>"><c:out value="${batch.name}"/></option>
        </c:forEach>
      </select>
      <label for="studentPeriod">Result period</label>
      <select id="studentPeriod" name="periodCode" required>
        <option value="">Select a period</option>
        <c:forEach var="period" items="${periods}">
          <c:if test="${period.status == 'IMPORTED'}">
            <option value="<c:out value='${period.code}'/>"><c:out value="${period.code}"/> — <c:out value="${period.status}"/></option>
          </c:if>
        </c:forEach>
      </select>
      <label for="gpa">GPA (0.00-4.00)</label>
      <input id="gpa" name="gpa" type="number" min="0" max="4" step="0.01" inputmode="decimal" required>
      <button class="button primary full-width" type="submit">Save student result</button>
    </form>
  </article>

  <article class="form-card">
    <span class="eyebrow">Eligibility configuration</span>
    <h2>Save scholarship rule</h2>
    <p class="muted">Set the eligible GPA and available scholarship slots for a batch and period.</p>
    <form method="post" action="${pageContext.request.contextPath}/staff/records">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <input type="hidden" name="action" value="save-rule">
      <label for="ruleBatch">Batch</label>
      <select id="ruleBatch" name="batchId" required>
        <option value="">Select a batch</option>
        <c:forEach var="batch" items="${batches}">
          <option value="<c:out value='${batch.id}'/>"><c:out value="${batch.name}"/></option>
        </c:forEach>
      </select>
      <label for="rulePeriod">Result period</label>
      <select id="rulePeriod" name="periodCode" required>
        <option value="">Select a period</option>
        <c:forEach var="period" items="${periods}">
          <c:if test="${period.status == 'IMPORTED'}">
            <option value="<c:out value='${period.code}'/>"><c:out value="${period.code}"/> — <c:out value="${period.status}"/></option>
          </c:if>
        </c:forEach>
      </select>
      <label for="slots">Scholarship slots</label>
      <input id="slots" name="slots" type="number" min="1" max="100" step="1" value="1" required>
      <label for="minimumGpa">Minimum GPA (0.00-4.00)</label>
      <input id="minimumGpa" name="minimumGpa" type="number" min="0" max="4" step="0.01" value="3.00" required>
      <button class="button primary full-width" type="submit">Save scholarship rule</button>
    </form>
  </article>

  <article class="form-card">
    <span class="eyebrow">Academic structure</span>
    <h2>Add batch</h2>
    <p class="muted">Create a new student batch (for example, BSSE-2026) so results and rules can use it.</p>
    <form method="post" action="${pageContext.request.contextPath}/staff/records">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <input type="hidden" name="action" value="add-batch">
      <label for="batchName">Batch name</label>
      <input id="batchName" name="batchName" type="text" minlength="2" maxlength="80" placeholder="e.g. BSSE-2026" required>
      <label for="programName">Program name</label>
      <input id="programName" name="programName" type="text" minlength="2" maxlength="120" placeholder="e.g. BS Software Engineering" required>
      <button class="button primary full-width" type="submit">Add batch</button>
    </form>
  </article>

  <article class="form-card">
    <span class="eyebrow">Semester cycle</span>
    <h2>Add result period</h2>
    <p class="muted">Create a new IMPORTED result period (for example, 2026-FALL) for upcoming results.</p>
    <form method="post" action="${pageContext.request.contextPath}/staff/records">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <input type="hidden" name="action" value="add-period">
      <label for="newPeriodCode">Period code</label>
      <input id="newPeriodCode" name="periodCode" type="text" minlength="2" maxlength="32" placeholder="e.g. 2026-FALL" required>
      <button class="button primary full-width" type="submit">Add result period</button>
    </form>
  </article>
</section>
<%@ include file="../fragments/foot.jspf" %>
