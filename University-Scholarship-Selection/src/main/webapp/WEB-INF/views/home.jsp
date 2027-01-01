<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %> <%@
taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Home | University Scholarship Office" />
<%@ include file="fragments/head.jspf" %>
<c:if test="${not empty flashMessage}">
  <div class="notice ${flashType}" role="status">
    <c:out value="${flashMessage}" />
  </div>
</c:if>
<section class="hero">
  <div class="hero-copy">
    <span class="eyebrow">A clearer scholarship process</span>
    <h1>Recognize achievement.<br /><span>Reach students on time.</span></h1>
    <p>
      Use university result records to rank scholarship candidates by batch.
      Staff can manage student records, configure eligibility rules, and review
      candidate rankings.
    </p>
    <div class="hero-actions">
      <c:choose>
        <c:when test="${not empty sessionScope.staffId}">
          <a
            class="button primary"
            href="${pageContext.request.contextPath}/staff/dashboard"
            >Open staff dashboard</a
          >
        </c:when>
        <c:otherwise>
          <a
            class="button primary"
            href="${pageContext.request.contextPath}/login"
            >Staff sign in</a
          >
          <a
            class="button secondary"
            href="${pageContext.request.contextPath}/contact"
            >Contact the office</a
          >
        </c:otherwise>
      </c:choose>
    </div>
    <p class="small-note">
      Students do not apply through this system. Selection uses existing
      university records.
    </p>
  </div>
  <aside class="hero-card">
    <div class="card-icon" aria-hidden="true">✦</div>
    <p class="card-label">The workflow</p>
    <ol class="mini-steps">
      <li><span>01</span> Maintain result records</li>
      <li><span>02</span> Configure batch scholarship rules</li>
      <li><span>03</span> Rank eligible candidates</li>
      <li><span>04</span> Confirm awards and notify students</li>
    </ol>
  </aside>
</section>

<section class="section-block">
  <div class="section-heading">
    <span class="eyebrow">Built around the real process</span>
    <h2>Less list handling. Clearer communication.</h2>
    <p>
      A staff-focused workflow that keeps the selection decision in human hands.
    </p>
  </div>
  <div class="feature-grid">
    <article class="feature-card">
      <span class="feature-number">01</span>
      <h3>Batch-based selection</h3>
      <p>
        Apply each batch's scholarship slots and eligibility rule to imported
        result records.
      </p>
    </article>
    <article class="feature-card">
      <span class="feature-number">02</span>
      <h3>Staff review first</h3>
      <p>
        Review rankings, cutoff ties, and record exceptions before confirming
        recipients.
      </p>
    </article>
    <article class="feature-card">
      <span class="feature-number">03</span>
      <h3>Database-backed records</h3>
      <p>
        Manage student results, batch eligibility rules, and saved ranking runs
        in one place.
      </p>
    </article>
  </div>
</section>

<section class="callout">
  <div>
    <span class="eyebrow">For university scholarship staff</span>
    <h2>Keep each decision traceable.</h2>
    <p>
      Selection runs and ranked candidates are stored in the database for staff
      review.
    </p>
  </div>
  <div class="callout-actions">
    <a class="button light" href="${pageContext.request.contextPath}/contact"
      >Contact the scholarship office</a
    >
    <a class="button light" href="${pageContext.request.contextPath}/chatbot"
      >FAQ assistant</a
    >
  </div>
</section>
<%@ include file="fragments/foot.jspf" %>
