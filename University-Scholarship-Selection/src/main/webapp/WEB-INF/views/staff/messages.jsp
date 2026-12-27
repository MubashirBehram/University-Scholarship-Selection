<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Contact messages | University Scholarship Office"/>
<%@ include file="../fragments/head.jspf" %>
<section class="dashboard-heading">
  <div>
    <span class="eyebrow">Inbox</span>
    <h1>Contact messages</h1>
    <p>Messages submitted through the public Contact Us page.</p>
  </div>
  <a class="button secondary" href="${pageContext.request.contextPath}/staff/dashboard">Back to dashboard</a>
</section>

<section class="dashboard-section">
  <div class="table-wrap">
    <table>
      <thead>
        <tr><th>From</th><th>Subject</th><th>Message</th><th>Received</th></tr>
      </thead>
      <tbody>
        <c:forEach var="msg" items="${messages}">
          <tr>
            <td>
              <strong><c:out value="${msg.sender_name}"/></strong>
              <span class="table-sub"><c:out value="${msg.sender_email}"/></span>
            </td>
            <td><c:out value="${msg.subject}"/></td>
            <td><c:out value="${msg.message_body}"/></td>
            <td><c:out value="${msg.created_at}"/></td>
          </tr>
        </c:forEach>
        <c:if test="${empty messages}">
          <tr><td colspan="4" class="empty-cell">No messages have been received yet.</td></tr>
        </c:if>
      </tbody>
    </table>
  </div>
</section>
<%@ include file="../fragments/foot.jspf" %>
