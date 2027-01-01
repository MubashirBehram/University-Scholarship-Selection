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

<c:if test="${not empty flashMessage}">
  <div class="notice ${flashType}" role="status"><c:out value="${flashMessage}"/></div>
</c:if>

<section class="dashboard-section">
  <div class="table-wrap">
    <table>
      <thead>
        <tr><th>From</th><th>Subject</th><th>Message</th><th>Received</th><th>Status</th><th>Actions</th></tr>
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
            <td>
              <c:choose>
                <c:when test="${msg.resolved}"><span class="status-pill success">Resolved</span></c:when>
                <c:otherwise><span class="status-pill pending">Open</span></c:otherwise>
              </c:choose>
            </td>
            <td class="row-actions">
              <form class="row-form" method="post" action="${pageContext.request.contextPath}/staff/messages">
                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="messageId" value="<c:out value='${msg.message_id}'/>">
                <input type="hidden" name="action" value="${msg.resolved ? 'reopen' : 'resolve'}">
                <button class="link-button" type="submit">${msg.resolved ? 'Reopen' : 'Mark resolved'}</button>
              </form>
              <details class="confirm-delete">
                <summary>Delete</summary>
                <form method="post" action="${pageContext.request.contextPath}/staff/messages">
                  <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                  <input type="hidden" name="messageId" value="<c:out value='${msg.message_id}'/>">
                  <input type="hidden" name="action" value="delete">
                  <p>Delete this message? This cannot be undone.</p>
                  <button class="button danger-button" type="submit">Delete permanently</button>
                </form>
              </details>
            </td>
          </tr>
        </c:forEach>
        <c:if test="${empty messages}">
          <tr><td colspan="6" class="empty-cell">No messages have been received yet.</td></tr>
        </c:if>
      </tbody>
    </table>
  </div>
</section>
<%@ include file="../fragments/foot.jspf" %>
