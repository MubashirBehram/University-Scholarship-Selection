<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Staff registration | University Scholarship Office"/>
<%@ include file="fragments/head.jspf" %>
<section class="auth-layout">
  <div class="auth-aside">
    <span class="eyebrow">Restricted registration</span>
    <h1>Create a staff account.</h1>
    <p>Only authorized scholarship-office staff can access student result records and selection tools.</p>
    <ul class="check-list">
      <li>A private invitation code is required</li>
      <li>Use a university work email (at least 12 characters)</li>
      <li>Use 12-128 characters with uppercase and lowercase letters, a number, and a symbol</li>
    </ul>
  </div>
  <div class="form-card">
    <h2>Staff registration</h2>
    <p class="muted">Invitation-only. Do not share the invitation code.</p>
    <c:if test="${not empty flashMessage}">
      <div class="notice ${flashType}" role="alert"><c:out value="${flashMessage}"/></div>
    </c:if>
    <form method="post" action="${pageContext.request.contextPath}/register" novalidate>
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">

      <label for="fullName">Full name</label>
      <input id="fullName" name="fullName" type="text" autocomplete="name" minlength="12" maxlength="120"
             value="<c:out value='${fullNameValue}'/>" aria-invalid="${not empty fullNameError}"
             <c:if test="${not empty fullNameError}">aria-describedby="fullName-error"</c:if> required>
      <c:if test="${not empty fullNameError}">
        <p class="field-error" id="fullName-error" role="alert"><c:out value="${fullNameError}"/></p>
      </c:if>

      <label for="username">Username</label>
      <input id="username" name="username" type="text" autocomplete="username" autocapitalize="none" minlength="4" maxlength="30"
             value="<c:out value='${usernameValue}'/>" aria-invalid="${not empty usernameError}"
             aria-describedby="username-help" required>
      <p class="field-help" id="username-help">4-30 characters, with both letters and numbers. Example: ayesha24</p>
      <c:if test="${not empty usernameError}">
        <p class="field-error" id="username-error" role="alert"><c:out value="${usernameError}"/></p>
      </c:if>

      <label for="email">Work email</label>
      <input id="email" name="email" type="email" autocomplete="email" minlength="12" maxlength="254"
             value="<c:out value='${emailValue}'/>" aria-invalid="${not empty emailError}"
             <c:if test="${not empty emailError}">aria-describedby="email-error"</c:if> required>
      <c:if test="${not empty emailError}">
        <p class="field-error" id="email-error" role="alert"><c:out value="${emailError}"/></p>
      </c:if>

      <div class="form-row">
        <div>
          <label for="password">Password</label>
          <input id="password" name="password" type="password" autocomplete="new-password" minlength="12" maxlength="128"
                 aria-invalid="${not empty passwordError}"
                 <c:if test="${not empty passwordError}">aria-describedby="password-error"</c:if> required>
          <c:if test="${not empty passwordError}">
            <p class="field-error" id="password-error" role="alert"><c:out value="${passwordError}"/></p>
          </c:if>
        </div>
        <div>
          <label for="confirmPassword">Confirm password</label>
          <input id="confirmPassword" name="confirmPassword" type="password" autocomplete="new-password" minlength="12" maxlength="128"
                 aria-invalid="${not empty confirmPasswordError}"
                 <c:if test="${not empty confirmPasswordError}">aria-describedby="confirmPassword-error"</c:if> required>
          <c:if test="${not empty confirmPasswordError}">
            <p class="field-error" id="confirmPassword-error" role="alert"><c:out value="${confirmPasswordError}"/></p>
          </c:if>
        </div>
      </div>

      <label for="inviteCode">Staff invitation code</label>
      <input id="inviteCode" name="inviteCode" type="password" autocomplete="off" maxlength="128"
             aria-invalid="${not empty inviteCodeError}"
             <c:if test="${not empty inviteCodeError}">aria-describedby="inviteCode-error"</c:if> required>
      <c:if test="${not empty inviteCodeError}">
        <p class="field-error" id="inviteCode-error" role="alert"><c:out value="${inviteCodeError}"/></p>
      </c:if>

      <button class="button primary full-width" type="submit">Create staff account</button>
    </form>
    <p class="form-footnote">Already registered? <a href="${pageContext.request.contextPath}/login">Sign in</a>.</p>
  </div>
</section>
<%@ include file="fragments/foot.jspf" %>
