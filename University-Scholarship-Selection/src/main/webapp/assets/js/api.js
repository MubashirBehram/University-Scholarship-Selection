(function () {
  const form = document.getElementById("api-form");
  const example = document.getElementById("api-example");
  const method = document.getElementById("api-method");
  const path = document.getElementById("api-path");
  const body = document.getElementById("api-body");
  const status = document.getElementById("api-status");
  const output = document.getElementById("api-output");
  const sendButton = form.querySelector("button[type='submit']");

  // The ID of the batch added last, so the PUT and DELETE examples can point at it.
  let lastBatchId = "1";

  const examples = {
    list: function () { return ["GET", "batches", null]; },
    search: function () { return ["GET", "students?q=demo", null]; },
    create: function () {
      return ["POST", "batches", { batch_name: "BSIT-2027", program_name: "BS Information Technology" }];
    },
    update: function () {
      return ["PUT", "batches/" + lastBatchId, { batch_name: "BSIT-2027", program_name: "BS IT (Evening)" }];
    },
    delete: function () { return ["DELETE", "batches/" + lastBatchId, null]; }
  };

  function showBodyState() {
    body.disabled = method.value === "GET" || method.value === "DELETE";
  }

  example.addEventListener("change", function () {
    const values = examples[example.value]();
    method.value = values[0];
    path.value = values[1];
    body.value = values[2] ? JSON.stringify(values[2], null, 2) : "";
    showBodyState();
  });
  method.addEventListener("change", showBodyState);

  form.addEventListener("submit", async function (event) {
    event.preventDefault();
    const options = { method: method.value, headers: { "X-CSRF-Token": form.dataset.csrf } };
    if (!body.disabled) {
      options.headers["Content-Type"] = "application/json";
      options.body = body.value;
    }

    sendButton.disabled = true;
    status.textContent = "Sending...";
    output.textContent = "";
    try {
      const response = await fetch(form.dataset.base + path.value.trim().replace(/^\/+/, ""), options);
      const text = await response.text();
      status.textContent = "HTTP status " + response.status;
      output.textContent = text || "(empty response body)";
      if (response.status === 201 && path.value.trim() === "batches") {
        lastBatchId = JSON.parse(text).batch_id;
      }
    } catch (error) {
      status.textContent = "The request did not reach the server. Check your connection and try again.";
    } finally {
      sendButton.disabled = false;
    }
  });

  showBodyState();
})();
