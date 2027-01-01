<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Manage records | University Scholarship Office"/>
<%@ include file="../fragments/head.jspf" %>
<c:set var="recordsUrl" value="${pageContext.request.contextPath}/staff/records"/>
<c:set var="editing" value="${not empty form.edit_id}"/>
<section class="dashboard-heading">
  <div>
    <span class="eyebrow">Database management</span>
    <h1>Manage scholarship records</h1>
    <p>List, add, edit, and delete the records used for scholarship selection.</p>
  </div>
  <a class="button secondary" href="${pageContext.request.contextPath}/staff/dashboard">Back to dashboard</a>
</section>

<nav class="tabs" aria-label="Record types">
  <a href="${recordsUrl}?view=students" <c:if test="${view == 'students'}">aria-current="page"</c:if>>Students</a>
  <a href="${recordsUrl}?view=results" <c:if test="${view == 'results'}">aria-current="page"</c:if>>Results</a>
  <a href="${recordsUrl}?view=rules" <c:if test="${view == 'rules'}">aria-current="page"</c:if>>Scholarship rules</a>
  <a href="${recordsUrl}?view=batches" <c:if test="${view == 'batches'}">aria-current="page"</c:if>>Batches</a>
  <a href="${recordsUrl}?view=periods" <c:if test="${view == 'periods'}">aria-current="page"</c:if>>Result periods</a>
</nav>

<c:if test="${not empty flashMessage}">
  <div class="notice ${flashType}" role="${flashType == 'error' ? 'alert' : 'status'}"><c:out value="${flashMessage}"/></div>
</c:if>

<c:if test="${(view == 'students' or view == 'results' or view == 'rules') and (empty batches or empty periods)}">
  <div class="notice warning" role="status">Add at least one batch and one result period first.</div>
</c:if>

<section class="records-layout">
  <div>
    <c:if test="${view == 'students' or view == 'results'}">
      <form class="search-bar" method="get" action="${recordsUrl}" role="search">
        <input type="hidden" name="view" value="${view}">
        <label for="q">Search by name or student ID</label>
        <div>
          <input id="q" name="q" type="search" maxlength="120" value="<c:out value='${search}'/>">
          <button class="button secondary" type="submit">Search</button>
          <c:if test="${not empty search}"><a href="${recordsUrl}?view=${view}">Clear</a></c:if>
        </div>
      </form>
    </c:if>

    <div class="table-wrap">
      <c:choose>
        <c:when test="${view == 'students'}">
          <table>
            <thead><tr><th>Student ID</th><th>Name</th><th>Email</th><th>Batch</th><th>Actions</th></tr></thead>
            <tbody>
              <c:forEach var="row" items="${students}">
                <tr>
                  <td><a class="table-link" href="${pageContext.request.contextPath}/staff/student?id=<c:out value='${row.student_id}'/>"><c:out value="${row.student_id}"/></a></td>
                  <td><c:out value="${row.full_name}"/></td>
                  <td><c:out value="${row.email}"/></td>
                  <td><c:out value="${row.batch_name}"/></td>
                  <c:set var="rowId" value="${row.student_id}"/>
                  <c:set var="rowName" value="${row.full_name} and all their results"/>
                  <c:set var="locked" value="${false}"/>
                  <%@ include file="../fragments/record-actions.jspf" %>
                </tr>
              </c:forEach>
              <c:if test="${empty students}"><tr><td colspan="5" class="empty-cell">No students found.</td></tr></c:if>
            </tbody>
          </table>
        </c:when>

        <c:when test="${view == 'results'}">
          <table>
            <thead><tr><th>Student ID</th><th>Name</th><th>Batch</th><th>Period</th><th>GPA</th><th>Actions</th></tr></thead>
            <tbody>
              <c:forEach var="row" items="${results}">
                <tr>
                  <td><a class="table-link" href="${pageContext.request.contextPath}/staff/student?id=<c:out value='${row.student_id}'/>"><c:out value="${row.student_id}"/></a></td>
                  <td><c:out value="${row.full_name}"/></td>
                  <td><c:out value="${row.batch_name}"/></td>
                  <td><c:out value="${row.period_code}"/></td>
                  <td><c:out value="${row.gpa}"/></td>
                  <c:set var="rowId" value="${row.result_id}"/>
                  <c:set var="rowName" value="the ${row.period_code} result for ${row.full_name}"/>
                  <c:set var="locked" value="${row.period_status == 'RELEASED'}"/>
                  <%@ include file="../fragments/record-actions.jspf" %>
                </tr>
              </c:forEach>
              <c:if test="${empty results}"><tr><td colspan="6" class="empty-cell">No results found.</td></tr></c:if>
            </tbody>
          </table>
        </c:when>

        <c:when test="${view == 'rules'}">
          <table>
            <thead><tr><th>Batch</th><th>Period</th><th>Slots</th><th>Minimum GPA</th><th>Actions</th></tr></thead>
            <tbody>
              <c:forEach var="row" items="${rules}">
                <tr>
                  <td><strong><c:out value="${row.batch_name}"/></strong><span class="table-sub"><c:out value="${row.program_name}"/></span></td>
                  <td><c:out value="${row.period_code}"/></td>
                  <td><c:out value="${row.slots_per_batch}"/></td>
                  <td><c:out value="${row.minimum_gpa}"/></td>
                  <c:set var="rowId" value="${row.rule_id}"/>
                  <c:set var="rowName" value="the ${row.period_code} rule for ${row.batch_name}"/>
                  <c:set var="locked" value="${row.period_status == 'RELEASED'}"/>
                  <%@ include file="../fragments/record-actions.jspf" %>
                </tr>
              </c:forEach>
              <c:if test="${empty rules}"><tr><td colspan="5" class="empty-cell">No scholarship rules yet.</td></tr></c:if>
            </tbody>
          </table>
        </c:when>

        <c:when test="${view == 'batches'}">
          <table>
            <thead><tr><th>Batch</th><th>Program</th><th>Students</th><th>Actions</th></tr></thead>
            <tbody>
              <c:forEach var="row" items="${batches}">
                <tr>
                  <td><strong><c:out value="${row.batch_name}"/></strong></td>
                  <td><c:out value="${row.program_name}"/></td>
                  <td><c:out value="${row.student_count}"/></td>
                  <c:set var="rowId" value="${row.batch_id}"/>
                  <c:set var="rowName" value="batch ${row.batch_name}"/>
                  <c:set var="locked" value="${false}"/>
                  <%@ include file="../fragments/record-actions.jspf" %>
                </tr>
              </c:forEach>
              <c:if test="${empty batches}"><tr><td colspan="4" class="empty-cell">No batches yet.</td></tr></c:if>
            </tbody>
          </table>
        </c:when>

        <c:otherwise>
          <table>
            <thead><tr><th>Period</th><th>Status</th><th>Results</th><th>Actions</th></tr></thead>
            <tbody>
              <c:forEach var="row" items="${periods}">
                <tr>
                  <td><strong><c:out value="${row.period_code}"/></strong></td>
                  <td><c:out value="${row.status == 'RELEASED' ? 'Released' : 'Imported'}"/></td>
                  <td><c:out value="${row.result_count}"/></td>
                  <c:set var="rowId" value="${row.period_code}"/>
                  <c:set var="rowName" value="period ${row.period_code}"/>
                  <c:set var="locked" value="${row.status == 'RELEASED'}"/>
                  <%@ include file="../fragments/record-actions.jspf" %>
                </tr>
              </c:forEach>
              <c:if test="${empty periods}"><tr><td colspan="4" class="empty-cell">No result periods yet.</td></tr></c:if>
            </tbody>
          </table>
        </c:otherwise>
      </c:choose>
    </div>
  </div>

  <article class="form-card" id="record-form">
    <c:choose>
      <c:when test="${view == 'students'}"><c:set var="recordName" value="student"/></c:when>
      <c:when test="${view == 'results'}"><c:set var="recordName" value="result"/></c:when>
      <c:when test="${view == 'rules'}"><c:set var="recordName" value="scholarship rule"/></c:when>
      <c:when test="${view == 'batches'}"><c:set var="recordName" value="batch"/></c:when>
      <c:otherwise><c:set var="recordName" value="result period"/></c:otherwise>
    </c:choose>
    <h2>${editing ? 'Edit' : 'Add'} ${recordName}</h2>

    <form method="post" action="${recordsUrl}">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <input type="hidden" name="view" value="${view}">
      <input type="hidden" name="action" value="${editing ? 'edit' : 'add'}">
      <c:if test="${editing}"><input type="hidden" name="edit_id" value="<c:out value='${form.edit_id}'/>"></c:if>

      <c:if test="${view == 'students' or view == 'results'}">
        <label for="student_id">Student ID</label>
        <%-- The ID identifies the record, so it cannot be changed while editing. --%>
        <input id="student_id" name="student_id" type="text" minlength="2" maxlength="32" pattern="[A-Za-z0-9\-]{2,32}"
               title="Use 2-32 letters, numbers, or hyphens." value="<c:out value='${form.student_id}'/>"
               ${editing ? 'readonly' : ''} required>
      </c:if>

      <c:if test="${view == 'students'}">
        <label for="full_name">Full name</label>
        <input id="full_name" name="full_name" type="text" minlength="2" maxlength="120"
               value="<c:out value='${form.full_name}'/>" required>
        <label for="email">Student email</label>
        <input id="email" name="email" type="email" maxlength="254" value="<c:out value='${form.email}'/>" required>
      </c:if>

      <c:if test="${view == 'students' or (view == 'rules' and not editing)}">
        <label for="batch_id">Batch</label>
        <select id="batch_id" name="batch_id" required>
          <option value="">Select a batch</option>
          <c:forEach var="batch" items="${batches}">
            <option value="<c:out value='${batch.batch_id}'/>" ${batch.batch_id eq form.batch_id ? 'selected' : ''}><c:out value="${batch.batch_name}"/></option>
          </c:forEach>
        </select>
      </c:if>

      <c:if test="${(view == 'students' or view == 'results' or view == 'rules') and not editing}">
        <label for="period_code">Result period</label>
        <select id="period_code" name="period_code" required>
          <option value="">Select a period</option>
          <c:forEach var="period" items="${periods}">
            <c:if test="${period.status == 'IMPORTED'}">
              <option value="<c:out value='${period.period_code}'/>" ${period.period_code eq form.period_code ? 'selected' : ''}><c:out value="${period.period_code}"/></option>
            </c:if>
          </c:forEach>
        </select>
      </c:if>

      <c:if test="${view == 'results' or (view == 'students' and not editing)}">
        <label for="gpa">GPA (0.00-4.00)</label>
        <input id="gpa" name="gpa" type="number" min="0" max="4" step="0.01" inputmode="decimal"
               value="<c:out value='${form.gpa}'/>" required>
      </c:if>

      <c:if test="${view == 'rules'}">
        <label for="slots_per_batch">Scholarship slots</label>
        <input id="slots_per_batch" name="slots_per_batch" type="number" min="1" max="100" step="1"
               value="<c:out value='${form.slots_per_batch}' default='1'/>" required>
        <label for="minimum_gpa">Minimum GPA (0.00-4.00)</label>
        <input id="minimum_gpa" name="minimum_gpa" type="number" min="0" max="4" step="0.01" inputmode="decimal"
               value="<c:out value='${form.minimum_gpa}' default='3.00'/>" required>
      </c:if>

      <c:if test="${view == 'batches'}">
        <label for="batch_name">Batch name</label>
        <input id="batch_name" name="batch_name" type="text" minlength="2" maxlength="80" placeholder="e.g. BSSE-2026"
               value="<c:out value='${form.batch_name}'/>" required>
        <label for="program_name">Program name</label>
        <input id="program_name" name="program_name" type="text" minlength="2" maxlength="120"
               placeholder="e.g. BS Software Engineering" value="<c:out value='${form.program_name}'/>" required>
      </c:if>

      <c:if test="${view == 'periods'}">
        <label for="period_code">Period code</label>
        <input id="period_code" name="period_code" type="text" maxlength="32" placeholder="e.g. 2026-FALL"
               value="<c:out value='${form.period_code}'/>" required>
        <c:if test="${editing}"><p class="form-footnote">A period can be renamed only while it has no results or rules.</p></c:if>
      </c:if>

      <button class="button primary full-width" type="submit">${editing ? 'Save changes' : 'Add'} ${editing ? '' : recordName}</button>
      <c:if test="${editing}"><p class="form-footnote"><a href="${recordsUrl}?view=${view}">Cancel and add a new ${recordName}</a></p></c:if>
    </form>
  </article>
</section>
<%@ include file="../fragments/foot.jspf" %>
