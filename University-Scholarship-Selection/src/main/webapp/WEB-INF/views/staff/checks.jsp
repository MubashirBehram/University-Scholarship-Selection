<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Payment checks | University Scholarship Office"/>
<%@ include file="../fragments/head.jspf" %>
<section class="dashboard-heading">
  <div>
    <span class="eyebrow">Award disbursement</span>
    <h1>Payment checks</h1>
    <p>Prepare payment checks for confirmed scholarship recipients and track notification status.</p>
  </div>
  <a class="button secondary" href="${pageContext.request.contextPath}/staff/dashboard">Back to dashboard</a>
</section>

<c:if test="${not empty flashMessage}">
  <div class="notice ${flashType}" role="${flashType == 'error' ? 'alert' : 'status'}"><c:out value="${flashMessage}"/></div>
</c:if>

<section class="dashboard-section">
  <div class="table-wrap">
    <table>
      <thead>
        <tr>
          <th>Student</th>
          <th>Batch</th>
          <th>Period</th>
          <th>Award email</th>
          <th>Check status</th>
          <th>Collection email</th>
          <th>Action</th>
        </tr>
      </thead>
      <tbody>
        <c:forEach var="check" items="${checks}">
          <tr>
            <td>
              <strong><c:out value="${check.full_name}"/></strong>
              <span class="table-sub"><c:out value="${check.student_id}"/> · <c:out value="${check.email}"/></span>
            </td>
            <td><c:out value="${check.batch_name}"/></td>
            <td><c:out value="${check.period_code}"/></td>
            <td><c:out value="${empty check.award_email_status ? '—' : check.award_email_status}"/></td>
            <td>
              <c:choose>
                <c:when test="${check.status == 'PREPARED'}"><span class="status-pill success">Prepared</span></c:when>
                <c:otherwise><span class="status-pill pending">Pending</span></c:otherwise>
              </c:choose>
            </td>
            <td><c:out value="${empty check.collection_email_status ? '—' : check.collection_email_status}"/></td>
            <td>
              <c:choose>
                <c:when test="${check.status == 'PENDING'}">
                  <form method="post" action="${pageContext.request.contextPath}/staff/checks">
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                    <input type="hidden" name="checkId" value="<c:out value='${check.check_id}'/>">
                    <button class="button primary" type="submit">Mark prepared</button>
                  </form>
                </c:when>
                <c:otherwise>
                  <span class="muted">Done</span>
                </c:otherwise>
              </c:choose>
            </td>
          </tr>
        </c:forEach>
        <c:if test="${empty checks}">
          <tr><td colspan="7" class="empty-cell">No payment checks yet. Confirm a selection run first.</td></tr>
        </c:if>
      </tbody>
    </table>
  </div>
</section>
<%@ include file="../fragments/foot.jspf" %>
