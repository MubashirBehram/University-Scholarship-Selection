(function () {
  const chatWindow = document.getElementById("chat-window");
  const chatForm = document.getElementById("chat-form");
  const chatInput = document.getElementById("chat-input");
  const csrfInput = chatForm.querySelector("input[name='_csrf']");
  const chips = document.querySelectorAll(".chip");
  const sendButton = chatForm.querySelector("button[type='submit']");
  let waitingForAnswer = false;

  // Adds one message bubble (either "user" or "bot") to the chat box.
  function addMessage(text, sender) {
    const msgDiv = document.createElement("div");
    msgDiv.className = "chat-msg " + sender;
    msgDiv.textContent = text;
    chatWindow.appendChild(msgDiv);
    chatWindow.scrollTop = chatWindow.scrollHeight;
  }

  function setBusy(busy) {
    waitingForAnswer = busy;
    sendButton.disabled = busy;
    chatInput.disabled = busy;
    chips.forEach(function (chip) {
      chip.disabled = busy;
    });
  }

  // Sends the question to FaqChatServlet (/faq-chat), which talks to FaqSocketServer.
  async function sendQuery(text) {
    const clean = text.trim();
    if (!clean || waitingForAnswer) {
      return;
    }

    addMessage(clean, "user");
    setBusy(true);

    try {
      const formData = new URLSearchParams({
        question: clean,
        _csrf: csrfInput ? csrfInput.value : ""
      });
      const response = await fetch(chatForm.action, {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8" },
        body: formData
      });
      if (!response.ok) {
        throw new Error("FAQ service returned HTTP " + response.status);
      }
      addMessage(await response.text(), "bot");
    } catch (error) {
      addMessage("The FAQ service is temporarily unavailable. Please use the Contact Us page.", "bot");
    } finally {
      setBusy(false);
      chatInput.focus();
    }
  }

  chatForm.addEventListener("submit", function (event) {
    event.preventDefault();
    sendQuery(chatInput.value);
    chatInput.value = "";
  });

  chips.forEach(function (chip) {
    chip.addEventListener("click", function () {
      sendQuery(chip.getAttribute("data-q"));
    });
  });
})();
