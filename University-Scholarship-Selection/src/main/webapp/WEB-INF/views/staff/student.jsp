<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Find a student | University Scholarship Office"/>
<%@ include file="../fragments/head.jspf" %>
<section class="dashboard-heading">
  <div>
    <span class="eyebrow">Student records</span>
    <h1>Find a student</h1>
    <p>Enter a student ID to see that student's details, results, and scholarship history.</p>
  </div>
  <a class="button secondary" href="${pageContext.request.contextPath}/staff/records?view=students">All students</a>
</section>

<form class="search-bar" method="get" action="${pageContext.request.contextPath}/staff/student" role="search">
  <label for="id">Student ID</label>
  <div>
    <input id="id" name="id" type="search" maxlength="32" required value="<c:out value='${searchedId}'/>">
    <button class="button primary" type="submit">Find student</button>
  </div>
</form>

<c:if test="${not empty lookupError}">
  <div class="notice error" role="alert">
    <c:out value="${lookupError}"/> To search by name, use the <a href="${pageContext.request.contextPath}/staff/records?view=students">student list</a>.
  </div>
</c:if>

<c:if test="${not empty student}">
  <section class="dashboard-section">
    <h2><c:out value="${student.full_name}"/></h2>
    <dl class="detail-list">
      <div><dt>Student ID</dt><dd><c:out value="${student.student_id}"/></dd></div>
      <div><dt>Email</dt><dd><c:out value="${student.email}"/></dd></div>
      <div><dt>Batch</dt><dd><c:out value="${student.batch_name}"/></dd></div>
      <div><dt>Program</dt><dd><c:out value="${student.program_name}"/></dd></div>
    </dl>
    <c:url var="editUrl" value="/staff/records">
      <c:param name="view" value="students"/>
      <c:param name="edit" value="${student.student_id}"/>
    </c:url>
    <a class="button secondary" href="<c:out value='${editUrl}'/>">Edit student</a>
  </section>

  <section class="dashboard-section">
    <h2>Results</h2>
    <div class="table-wrap">
      <table>
        <thead><tr><th>Period</th><th>GPA</th><th>Period status</th></tr></thead>
        <tbody>
          <c:forEach var="row" items="${results}">
            <tr>
              <td><c:out value="${row.period_code}"/></td>
              <td><strong><c:out value="${row.gpa}"/></strong></td>
              <td><c:out value="${row.period_status == 'RELEASED' ? 'Released' : 'Imported'}"/></td>
            </tr>
          </c:forEach>
          <c:if test="${empty results}"><tr><td colspan="3" class="empty-cell">No results yet.</td></tr></c:if>
        </tbody>
      </table>
    </div>
  </section>

  <section class="dashboard-section">
    <h2>Scholarship history</h2>
    <div class="table-wrap">
      <table>
        <thead><tr><th>Run</th><th>Period</th><th>Batch rank</th><th>Decision</th><th>Payment check</th><th>Award email</th><th>Collection email</th></tr></thead>
        <tbody>
          <c:forEach var="row" items="${awards}">
            <tr>
              <td><a class="table-link" href="${pageContext.request.contextPath}/staff/candidates?runId=${row.run_id}">#<c:out value="${row.run_id}"/></a></td>
              <td><c:out value="${row.period_code}"/></td>
              <td><c:out value="${row.batch_rank}"/></td>
              <td>
                <c:choose>
                  <c:when test="${row.decision == 'SELECTED'}"><span class="status-pill success">Selected</span></c:when>
                  <c:when test="${row.decision == 'NOT_SELECTED'}"><span class="status-pill danger">Not selected</span></c:when>
                  <c:otherwise><span class="status-pill pending">Under review</span></c:otherwise>
                </c:choose>
              </td>
              <td>
                <c:choose>
                  <c:when test="${row.check_status == 'PREPARED'}">Prepared</c:when>
                  <c:when test="${row.check_status == 'PENDING'}">Pending</c:when>
                  <c:otherwise>—</c:otherwise>
                </c:choose>
              </td>
              <td><c:out value="${empty row.award_email_status ? '—' : row.award_email_status}"/></td>
              <td><c:out value="${empty row.collection_email_status ? '—' : row.collection_email_status}"/></td>
            </tr>
          </c:forEach>
          <c:if test="${empty awards}"><tr><td colspan="7" class="empty-cell">This student has not been on a ranked list yet.</td></tr></c:if>
        </tbody>
      </table>
    </div>
  </section>
</c:if>
<%@ include file="../fragments/foot.jspf" %>
