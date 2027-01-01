<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Candidate ranking | University Scholarship Office"/>
<%@ include file="../fragments/head.jspf" %>
<section class="dashboard-heading">
  <div>
    <span class="eyebrow">Batch-wise GPA ranking</span>
    <h1>Ranked candidates <span class="heading-sub">Run #<c:out value="${runId}"/></span></h1>
    <p>
      Status: <strong><c:out value="${runStatus}"/></strong>.
      Review ranked students and cutoff ties, then confirm the final scholarship recipients.
    </p>
  </div>
  <a class="button secondary" href="${pageContext.request.contextPath}/staff/dashboard">Back to dashboard</a>
</section>

<c:if test="${not empty flashMessage}">
  <div class="notice ${flashType}" role="status"><c:out value="${flashMessage}"/></div>
</c:if>

<c:if test="${not empty exceptions}">
  <div class="notice warning" role="status">
    <strong>Selection exceptions noted:</strong>
    <ul>
      <c:forEach var="reason" items="${exceptions}">
        <li><c:out value="${reason}"/></li>
      </c:forEach>
    </ul>
  </div>
</c:if>

<section class="dashboard-section">
  <form method="post" action="${pageContext.request.contextPath}/staff/candidates">
    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
    <input type="hidden" name="runId" value="<c:out value='${runId}'/>">
    <div class="table-wrap">
      <table>
        <thead>
          <tr>
            <th>Select</th>
            <th>Batch</th>
            <th>Rank</th>
            <th>Student</th>
            <th>Student ID</th>
            <th>GPA</th>
            <th>Recommendation</th>
            <th>Cutoff tie</th>
            <th>Final decision</th>
          </tr>
        </thead>
        <tbody>
          <c:forEach var="candidate" items="${candidates}">
            <tr class="${candidate.proposed ? 'candidate-row' : ''}">
              <td>
                <c:choose>
                  <c:when test="${runStatus == 'REVIEW_PENDING'}">
                    <input type="checkbox" name="selectedCandidateId"
                           value="<c:out value='${candidate.candidate_id}'/>"
                           aria-label="Select ${candidate.full_name}"
                           <c:if test="${candidate.proposed}">checked</c:if>>
                  </c:when>
                  <c:otherwise>
                    <c:out value="${candidate.decision == 'SELECTED' ? 'Yes' : 'No'}"/>
                  </c:otherwise>
                </c:choose>
              </td>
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
              <td>
                <c:choose>
                  <c:when test="${candidate.decision == 'SELECTED'}"><span class="status-pill success">Selected</span></c:when>
                  <c:when test="${candidate.decision == 'NOT_SELECTED'}"><span class="status-pill danger">Not selected</span></c:when>
                  <c:otherwise><span class="status-pill pending">Pending</span></c:otherwise>
                </c:choose>
              </td>
            </tr>
          </c:forEach>
          <c:if test="${empty candidates}"><tr><td colspan="9" class="empty-cell">No ranked candidates were generated.</td></tr></c:if>
        </tbody>
      </table>
    </div>
    <div class="review-actions">
      <p class="muted">Confirming saves decisions, marks the period as released, and queues payment checks.</p>
      <c:choose>
        <c:when test="${runStatus == 'REVIEW_PENDING' and not empty candidates}">
          <button class="button primary" type="submit">Confirm awards &amp; release period</button>
        </c:when>
        <c:when test="${runStatus == 'CONFIRMED'}">
          <a class="button primary" href="${pageContext.request.contextPath}/staff/checks">Open payment checks</a>
        </c:when>
      </c:choose>
    </div>
  </form>
  <c:if test="${runStatus == 'REVIEW_PENDING'}">
    <details class="confirm-delete">
      <summary>Discard this run</summary>
      <form method="post" action="${pageContext.request.contextPath}/staff/candidates">
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
        <input type="hidden" name="runId" value="<c:out value='${runId}'/>">
        <input type="hidden" name="action" value="discard">
        <p>Discard run #<c:out value="${runId}"/>? The ranked list is deleted. Students and results are kept, so you can rank again.</p>
        <button class="button danger-button" type="submit">Discard run</button>
      </form>
    </details>
  </c:if>
</section>
<%@ include file="../fragments/foot.jspf" %>
