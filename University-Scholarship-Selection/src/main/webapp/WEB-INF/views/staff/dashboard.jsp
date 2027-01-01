<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Staff dashboard | University Scholarship Office"/>
<%@ include file="../fragments/head.jspf" %>
<section class="dashboard-heading">
  <div>
    <span class="eyebrow">Scholarship administration</span>
    <h1>Staff dashboard</h1>
    <p>Welcome, <strong><c:out value="${sessionScope.staffName}"/></strong>. Manage scholarship records, confirm awards, and prepare payment checks.</p>
  </div>
  <a class="button secondary" href="${pageContext.request.contextPath}/staff/checks">Payment checks</a>
</section>
<p class="dashboard-section"><a class="button primary" href="${pageContext.request.contextPath}/staff/records">Manage student results and scholarship rules</a></p>

<form class="search-bar" method="get" action="${pageContext.request.contextPath}/staff/student" role="search">
  <label for="id">Find a student by ID</label>
  <div>
    <input id="id" name="id" type="search" maxlength="32" required>
    <button class="button secondary" type="submit">Find student</button>
  </div>
</form>

<c:if test="${not empty flashMessage}">
  <div class="notice ${flashType}" role="status"><c:out value="${flashMessage}"/></div>
</c:if>

<section class="section-block">
  <div class="section-heading compact">
    <span class="eyebrow">Scholarship records</span>
    <h2>Current records</h2>
    <p>Review the records currently available to the scholarship office.</p>
  </div>
  <div class="feature-grid stats-grid">
    <article class="feature-card"><span class="feature-number">01</span><h3>Batches</h3><p><strong><c:out value="${batchCount}"/></strong> batch records</p></article>
    <article class="feature-card"><span class="feature-number">02</span><h3>Students</h3><p><strong><c:out value="${studentCount}"/></strong> student records</p></article>
    <article class="feature-card"><span class="feature-number">03</span><h3>Results</h3><p><strong><c:out value="${resultCount}"/></strong> result records</p></article>
    <article class="feature-card"><span class="feature-number">04</span><h3>Scholarship rules</h3><p><strong><c:out value="${ruleCount}"/></strong> configured rules</p></article>
  </div>
</section>

<section class="callout">
  <div>
    <span class="eyebrow">Candidate selection</span>
    <h2>Rank scholarship candidates</h2>
    <p>Use result GPAs and batch scholarship rules to prepare a ranked candidate list for review.</p>
    <c:forEach var="period" items="${resultPeriods}">
      <form class="inline-form" method="post" action="${pageContext.request.contextPath}/staff/ranking">
        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
        <input type="hidden" name="period" value="<c:out value='${period.code}'/>">
        <button class="button primary rank-button" type="submit">Rank <c:out value="${period.code}"/></button>
        <span class="muted">Status: <c:out value="${period.status}"/></span>
      </form>
    </c:forEach>
    <c:if test="${empty resultPeriods}">
      <p class="muted">No imported result periods are waiting to be ranked.</p>
    </c:if>
  </div>
</section>

<section class="dashboard-section">
  <div class="section-heading compact">
    <span class="eyebrow">Selection history</span>
    <h2>Saved selection runs</h2>
    <p>Open any selection run to review candidates, resolve cutoff ties, or confirm scholarship awards.</p>
  </div>
  <div class="table-wrap">
    <table>
      <thead>
        <tr><th>Run ID</th><th>Period</th><th>Candidates</th><th>Status</th><th>Created</th><th>Action</th></tr>
      </thead>
      <tbody>
        <c:forEach var="run" items="${selectionRuns}">
          <tr>
            <td>#<c:out value="${run.run_id}"/></td>
            <td><c:out value="${run.period_code}"/></td>
            <td><c:out value="${run.candidate_count}"/></td>
            <td>
              <c:choose>
                <c:when test="${run.status == 'CONFIRMED'}"><span class="status-pill success">Confirmed</span></c:when>
                <c:otherwise><span class="status-pill pending">Review pending</span></c:otherwise>
              </c:choose>
            </td>
            <td><c:out value="${run.created_at}"/></td>
            <td><a class="table-link" href="${pageContext.request.contextPath}/staff/candidates?runId=${run.run_id}">Open run</a></td>
          </tr>
        </c:forEach>
        <c:if test="${empty selectionRuns}">
          <tr><td colspan="6" class="empty-cell">No selection runs have been created yet.</td></tr>
        </c:if>
      </tbody>
    </table>
  </div>
</section>
<%@ include file="../fragments/foot.jspf" %>
