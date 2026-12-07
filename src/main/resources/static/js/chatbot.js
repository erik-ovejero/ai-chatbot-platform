
const chatToggle = document.getElementById("chat-toggle");
const chatWindow = document.getElementById("chat-window");
const chatClose = document.getElementById("chat-close");
const openDemo = document.getElementById("open-demo");

const chatForm = document.getElementById("chat-form");
const chatInput = document.getElementById("chat-input");
const chatSend = document.getElementById("chat-send");
const chatMessages = document.getElementById("chat-messages");

const chatModel = document.getElementById("chat-model");
const chatBusiness = document.getElementById("chat-business");
const businessName = document.getElementById("chat-business-name");
const businessStatus = document.getElementById("chat-business-status");
const businesses = new Map();
const requestedBusiness = new URLSearchParams(window.location.search).get("business");
let currentBusiness = null;
let loadingBusinesses = false;
const modelHint = document.getElementById("chat-model-hint");

let modelsLoaded = false;
let loadingModels = false;
let sessionId = null;
let isLoading = false;

async function loadModels() {
    if (modelsLoaded || loadingModels) return;
    loadingModels = true;

    try {
        const response = await fetch("/api/chat/models");
        if (!response.ok) throw new Error("Could not load models");
        const models = await response.json();
        for (const model of models) {
            chatModel.add(new Option(model, model));
        }
        modelsLoaded = true;
        modelHint.textContent = "Si falla el modelo preferido, se prueba otro.";
    } catch {
        modelHint.textContent = "No se pudo cargar la lista. Podés usar el modo automático.";
    } finally {
        loadingModels = false;
    }
}

function selectBusiness(id) {
    const business = businesses.get(id);
    if (!business || business === currentBusiness) return;

    currentBusiness = business;
    sessionId = null;
    chatBusiness.value = id;
    businessName.textContent = business.name;
    chatInput.value = "";
    chatMessages.replaceChildren();
    addMessage(business.welcome, "assistant");
    setLoading(false);
    chatInput.focus();
}

async function loadBusinesses() {
    if (businesses.size || loadingBusinesses) return;
    loadingBusinesses = true;
    businessStatus.hidden = false;
    businessStatus.textContent = "Cargando negocios…";

    try {
        const response = await fetch("/api/chat/businesses");
        if (!response.ok) throw new Error("Could not load businesses");
        const profiles = await response.json();
        if (!profiles.length) throw new Error("No businesses configured");

        for (const profile of profiles) {
            businesses.set(profile.id, profile);
            chatBusiness.add(new Option(profile.name + " · " + profile.industry, profile.id));
        }

        selectBusiness(businesses.has(requestedBusiness) ? requestedBusiness : profiles[0].id);
        businessStatus.hidden = true;
    } catch {
        businessStatus.textContent = "No se pudieron cargar los negocios. Cerrá y volvé a abrir el chat para reintentar.";
    } finally {
        loadingBusinesses = false;
    }
}

chatBusiness.addEventListener("change", () => selectBusiness(chatBusiness.value));

function openChat() {
    void loadBusinesses();
    void loadModels();
    chatWindow.hidden = false;
    chatToggle.setAttribute("aria-expanded", "true");
    chatInput.focus();
}

function closeChat() {
    chatWindow.hidden = true;
    chatToggle.setAttribute("aria-expanded", "false");
    chatToggle.focus();
}

chatToggle.addEventListener("click", () => {
    if (chatWindow.hidden) {
        openChat();
    } else {
        closeChat();
    }
});

chatClose.addEventListener("click", closeChat);
openDemo.addEventListener("click", openChat);

function addMessage(text, role) {
    const message = document.createElement("div");

    message.classList.add("message", role);
    message.textContent = text;

    chatMessages.appendChild(message);
    scrollToBottom();

    return message;
}

function scrollToBottom() {
    chatMessages.scrollTop = chatMessages.scrollHeight;
}

function setLoading(loading) {
    isLoading = loading;
    chatInput.disabled = loading || !currentBusiness;
    chatSend.disabled = loading || !currentBusiness;
    chatBusiness.disabled = loading || !currentBusiness;
    chatModel.disabled = loading;
}

async function sendMessage(message) {
    addMessage(message, "user");
    setLoading(true);

    const typing = addMessage(
        "AI Assistant is typing...",
        "assistant"
    );
    typing.classList.add("typing");

    try {
        const response = await fetch("/api/chat", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                message: message,
                sessionId: sessionId,
                model: chatModel.value,
                businessId: currentBusiness.id
            })
        });

        const data = await response.json();
        if (!response.ok) {
            throw new Error(data.message || "No se pudo enviar el mensaje.");
        }

        if (typeof data.reply !== "string" ||
            typeof data.sessionId !== "string") {
            throw new Error("Invalid server response");
        }

        sessionId = data.sessionId;
        typing.remove();

        const reply = addMessage(data.reply, "assistant");
        if (data.model) {
            const model = document.createElement("small");
            model.classList.add("message-model");
            model.textContent = data.model;
            reply.appendChild(model);
            scrollToBottom();
        }

    } catch (error) {
        typing.remove();
        chatInput.value = message;
        const detail = error instanceof SyntaxError || error instanceof TypeError
            ? "No se pudo conectar con el chat. Probá de nuevo."
            : error.message;
        addMessage(detail, "assistant");
    } finally {
        setLoading(false);
        chatInput.focus();
    }
}

chatForm.addEventListener("submit", async (event) => {
    event.preventDefault();

    if (isLoading || !currentBusiness) return;

    const message = chatInput.value.trim();

    if (!message) return;

    chatInput.value = "";

    await sendMessage(message);
});
