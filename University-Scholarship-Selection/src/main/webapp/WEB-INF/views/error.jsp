<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Shown by Tomcat for every error listed in web.xml. The technical details go to the Tomcat log only. --%>
<c:set var="pageTitle" value="Page unavailable | University Scholarship Office"/>
<c:set var="csrfToken" value="${sessionScope.csrfToken}" scope="request"/>
<c:set var="errorCode" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<%@ include file="fragments/head.jspf" %>
<section class="page-heading">
  <c:choose>
    <c:when test="${errorCode == 400}">
      <h1>That link is not complete</h1>
      <p>Go back to the previous page and open the record again.</p>
    </c:when>
    <c:when test="${errorCode == 403}">
      <h1>Your form has expired</h1>
      <p>Nothing was saved. Go back, reload the page, and send the form again.</p>
    </c:when>
    <c:when test="${errorCode == 404}">
      <h1>We could not find that page</h1>
      <p>The address may be wrong, or the record may have been deleted.</p>
    </c:when>
    <c:when test="${errorCode == 405}">
      <h1>That action is not available here</h1>
      <p>Go back to the previous page and try again from there.</p>
    </c:when>
    <c:otherwise>
      <h1>This page did not load</h1>
      <p>The system could not complete your request. Wait a minute, then try again. If it keeps happening, contact the scholarship office.</p>
    </c:otherwise>
  </c:choose>
  <div class="hero-actions">
    <c:choose>
      <c:when test="${not empty sessionScope.staffId}">
        <a class="button primary" href="${pageContext.request.contextPath}/staff/dashboard">Open the dashboard</a>
      </c:when>
      <c:otherwise>
        <a class="button primary" href="${pageContext.request.contextPath}/">Go to the home page</a>
      </c:otherwise>
    </c:choose>
  </div>
</section>
<%@ include file="fragments/foot.jspf" %>
