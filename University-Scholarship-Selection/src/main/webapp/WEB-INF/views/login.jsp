<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Staff sign in | University Scholarship Office"/>
<%@ include file="fragments/head.jspf" %>
<section class="auth-layout">
  <div class="auth-aside">
    <span class="eyebrow">Staff access</span>
    <h1>Welcome back.</h1>
    <p>Sign in to manage scholarship records and review batch-wise candidate rankings.</p>
    <ul class="check-list">
      <li>University staff accounts only</li>
      <li>Student and result records stay within the staff portal</li>
      <li>Candidate rankings are saved for review</li>
    </ul>
  </div>
  <div class="form-card">
    <h2>Staff sign in</h2>
    <p class="muted">Use your authorized scholarship-office account.</p>
    <c:if test="${not empty flashMessage}">
      <div class="notice ${flashType}" role="alert"><c:out value="${flashMessage}"/></div>
    </c:if>
    <form method="post" action="${pageContext.request.contextPath}/login" novalidate>
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <label for="login">Username or work email</label>
      <input id="login" name="login" type="text" autocomplete="username" autocapitalize="none" maxlength="254"
             value="<c:out value='${loginValue}'/>" aria-invalid="${not empty loginNameError}"
             <c:if test="${not empty loginNameError}">aria-describedby="login-error"</c:if> required>
      <c:if test="${not empty loginNameError}">
        <p class="field-error" id="login-error" role="alert"><c:out value="${loginNameError}"/></p>
      </c:if>
      <label for="password">Password</label>
      <input id="password" name="password" type="password" autocomplete="current-password" maxlength="128"
             aria-invalid="${not empty passwordError or not empty loginError}"
             <c:if test="${not empty passwordError or not empty loginError}">aria-describedby="password-error"</c:if> required>
      <c:if test="${not empty passwordError or not empty loginError}">
        <p class="field-error" id="password-error" role="alert">
          <c:out value="${passwordError}"/><c:out value="${loginError}"/>
        </p>
      </c:if>
      <button class="button primary full-width" type="submit">Sign in</button>
    </form>
    <p class="form-footnote">Need staff access? <a href="${pageContext.request.contextPath}/register">Register with an invitation code</a>.</p>
  </div>
</section>
<%@ include file="fragments/foot.jspf" %>
