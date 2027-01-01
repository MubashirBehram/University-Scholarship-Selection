<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="My account | University Scholarship Office"/>
<%@ include file="../fragments/head.jspf" %>
<c:set var="accountUrl" value="${pageContext.request.contextPath}/staff/account"/>
<section class="dashboard-heading">
  <div>
    <h1>My account</h1>
    <p>Update your sign-in details. Every change needs your current password.</p>
  </div>
  <a class="button secondary" href="${pageContext.request.contextPath}/staff/dashboard">Back to dashboard</a>
</section>

<c:if test="${not empty flashMessage}">
  <div class="notice ${flashType}" role="${flashType == 'error' ? 'alert' : 'status'}"><c:out value="${flashMessage}"/></div>
</c:if>

<section class="management-grid">
  <article class="form-card">
    <h2>Account details</h2>
    <form method="post" action="${accountUrl}">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <input type="hidden" name="action" value="profile">
      <label for="fullName">Full name</label>
      <input id="fullName" name="fullName" type="text" autocomplete="name" minlength="12" maxlength="120"
             value="<c:out value='${fullNameValue}'/>" aria-describedby="fullName-help" required>
      <p class="field-help" id="fullName-help">At least 12 characters. Letters and spaces only.</p>
      <label for="username">Username</label>
      <input id="username" name="username" type="text" autocomplete="username" autocapitalize="none" minlength="4" maxlength="30"
             value="<c:out value='${usernameValue}'/>" aria-describedby="username-help" required>
      <p class="field-help" id="username-help">4-30 characters, with both letters and numbers.</p>
      <label for="email">Work email</label>
      <input id="email" name="email" type="email" autocomplete="email" minlength="12" maxlength="254"
             value="<c:out value='${emailValue}'/>" required>
      <label for="profilePassword">Current password</label>
      <input id="profilePassword" name="currentPassword" type="password" autocomplete="current-password" maxlength="128" required>
      <button class="button primary" type="submit">Save details</button>
    </form>
  </article>

  <article class="form-card">
    <h2>Change password</h2>
    <form method="post" action="${accountUrl}">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <input type="hidden" name="action" value="password">
      <label for="oldPassword">Current password</label>
      <input id="oldPassword" name="currentPassword" type="password" autocomplete="current-password" maxlength="128" required>
      <label for="newPassword">New password</label>
      <input id="newPassword" name="newPassword" type="password" autocomplete="new-password" minlength="12" maxlength="128"
             aria-describedby="newPassword-help" required>
      <p class="field-help" id="newPassword-help">12-128 characters with uppercase and lowercase letters, a number, and a symbol.</p>
      <label for="confirmPassword">Confirm new password</label>
      <input id="confirmPassword" name="confirmPassword" type="password" autocomplete="new-password" minlength="12" maxlength="128" required>
      <button class="button primary" type="submit">Change password</button>
    </form>
  </article>
</section>

<details class="confirm-delete">
  <summary>Delete my account</summary>
  <form method="post" action="${accountUrl}">
    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
    <input type="hidden" name="action" value="delete">
    <p>This cannot be undone. Accounts that created selection runs are kept for the record.</p>
    <label for="deletePassword">Current password</label>
    <input id="deletePassword" name="currentPassword" type="password" autocomplete="current-password" maxlength="128" required>
    <button class="button danger-button" type="submit">Delete permanently</button>
  </form>
</details>
<%@ include file="../fragments/foot.jspf" %>
