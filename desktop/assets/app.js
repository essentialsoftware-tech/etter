import { mountAvatar, DEFINITION } from "./avatar.js";

const token = new URLSearchParams(location.hash.slice(1)).get("token") ?? "";
const avatar = mountAvatar(document.querySelector("#assistant"), DEFINITION, {
  state: "idle",
  follow: false,
  label: "Etter, asistente local",
});
const form = document.querySelector("#composer");
const input = document.querySelector("#input");
const send = document.querySelector("#send");
const messages = document.querySelector("#messages");
const status = document.querySelector("#status");

async function api(path, options = {}) {
  const response = await fetch(path, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      "X-Etter-Token": token,
      ...options.headers,
    },
  });
  const body = await response.json();
  if (!response.ok) throw new Error(body.error ?? `Error HTTP ${response.status}`);
  return body;
}

function addMessage(text, role) {
  const article = document.createElement("article");
  article.className = `message ${role}-message`;
  const paragraph = document.createElement("p");
  paragraph.textContent = text;
  article.append(paragraph);
  messages.append(article);
  article.scrollIntoView({ block: "nearest" });
}

async function refreshStatus() {
  try {
    const body = await api("/api/status");
    status.textContent = body.tools.length
      ? `${body.tools.length} herramientas MCP listas`
      : "IA local lista; añade servidores MCP para integraciones";
  } catch (error) {
    status.textContent = error.message;
    avatar.setState("error");
  }
}

form.addEventListener("submit", async (event) => {
  event.preventDefault();
  const message = input.value.trim();
  if (!message) return;
  addMessage(message, "user");
  input.value = "";
  send.disabled = true;
  avatar.setState("thinking");
  status.textContent = "El modelo local está trabajando…";
  try {
    const body = await api("/api/chat", {
      method: "POST",
      body: JSON.stringify({ message }),
    });
    addMessage(body.answer || "Listo.", "assistant");
    avatar.setState("success");
    status.textContent = "Respuesta local completada";
  } catch (error) {
    addMessage(error.message, "assistant");
    avatar.setState("error");
    status.textContent = "No se pudo completar la tarea";
  } finally {
    send.disabled = false;
    input.focus();
    window.setTimeout(() => avatar.setState("idle"), 1200);
  }
});

document.querySelector("#clear").addEventListener("click", () => {
  messages.replaceChildren();
  addMessage("Conversación limpia. ¿En qué te ayudo?", "assistant");
  avatar.setState("idle");
});

refreshStatus();
