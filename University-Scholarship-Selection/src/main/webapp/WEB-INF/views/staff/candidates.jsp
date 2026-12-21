<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Candidate ranking | University Scholarship Office"/>
<%@ include file="../fragments/head.jspf" %>
<section class="dashboard-heading">
  <div>
    <span class="eyebrow">Batch-wise GPA ranking</span>
    <h1>Ranked candidates <span class="heading-sub">Run #<c:out value="${runId}"/></span></h1>
    <p>Students are ranked within each batch by GPA. The configured top slots are marked as recommended.</p>
  </div>
  <a class="button secondary" href="${pageContext.request.contextPath}/staff/dashboard">Back to dashboard</a>
</section>
<c:if test="${not empty flashMessage}">
  <div class="notice ${flashType}" role="status"><c:out value="${flashMessage}"/></div>
</c:if>
<section class="dashboard-section">
  <div class="table-wrap">
    <table>
      <thead>
        <tr><th>Batch</th><th>Rank</th><th>Student</th><th>Student ID</th><th>GPA</th><th>Recommendation</th><th>Cutoff tie</th></tr>
      </thead>
      <tbody>
        <c:forEach var="candidate" items="${candidates}">
          <tr class="${candidate.proposed ? 'candidate-row' : ''}">
            <td><c:out value="${candidate.batch_name}"/></td>
            <td><c:out value="${candidate.batch_rank}"/></td>
            <td><c:out value="${candidate.full_name}"/></td>
            <td><c:out value="${candidate.student_id}"/></td>
            <td><c:out value="${candidate.gpa}"/></td>
            <td>
              <c:choose>
                <c:when test="${candidate.proposed}"><span class="status-pill success">Review candidate</span></c:when>
                <c:otherwise><span class="status-pill">Below configured slots</span></c:otherwise>
              </c:choose>
            </td>
            <td><c:if test="${candidate.tie_at_cutoff}"><span class="status-pill warning-pill">Tie at cutoff</span></c:if></td>
          </tr>
        </c:forEach>
        <c:if test="${empty candidates}"><tr><td colspan="7" class="empty-cell">No ranked candidates were generated.</td></tr></c:if>
      </tbody>
    </table>
  </div>
  <p class="muted">Review the ranked candidates and cutoff ties before making scholarship decisions.</p>
</section>
<%@ include file="../fragments/foot.jspf" %>
