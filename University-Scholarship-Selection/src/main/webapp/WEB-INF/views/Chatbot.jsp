<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="FAQ assistant | University Scholarship Office"/>
<%@ include file="fragments/head.jspf" %>

<section class="page-heading">
  <span class="eyebrow">Fixed-answer support</span>
  <h1>Scholarship FAQ assistant</h1>
  <p>Ask a common question about this portal. Answers come from a fixed FAQ list, not a generative AI service.</p>
</section>

<section class="chatbot-layout">
  <div class="form-card chat-container">
    <div id="chat-window" class="chat-window" aria-live="polite" aria-label="Conversation">
      <div class="chat-msg bot">Hello! Ask about applications, selection, staff accounts, notifications, or contacting the office.</div>
    </div>

    <div class="quick-prompts" aria-label="Suggested questions">
      <button type="button" class="chip" data-q="How do students apply?">How do students apply?</button>
      <button type="button" class="chip" data-q="How are candidates selected?">Selection criteria</button>
      <button type="button" class="chip" data-q="Are award emails active?">Award notifications</button>
      <button type="button" class="chip" data-q="How can I contact support?">Contact support</button>
    </div>

    <form id="chat-form" class="chat-input-bar" method="post"
          action="${pageContext.request.contextPath}/faq-chat">
      <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
      <input
        type="text"
        id="chat-input"
        name="question"
        placeholder="Type a question..."
        maxlength="250"
        autocomplete="off"
        aria-label="Your question"
        required
      />
      <button class="button primary" type="submit">Send</button>
    </form>

    <div class="notice info chat-help">
      Need help with a specific case? <a href="${pageContext.request.contextPath}/contact">Contact the scholarship office</a>.
    </div>
  </div>
</section>

<script src="${pageContext.request.contextPath}/assets/js/chatbot.js" defer></script>

<%@ include file="fragments/foot.jspf" %>
