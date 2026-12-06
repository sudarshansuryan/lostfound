/* ===== Shared helpers: layout (navbar/footer), API, login session, item cards, chatbot ===== */

const CATEGORIES = ["Phone", "Wallet", "Keys", "Bag", "Documents / ID", "Laptop / Electronics",
    "Jewellery", "Clothing", "Books", "Pet", "Other"];

/** Project team (shown on the home page, About page and in the footer). */
const TEAM = ["Sudarshan", "Gayatri Mahashetty", "Atulkrishna Kiran", "Bhoomika Panchal", "Bhavani Toran"];

function initials(name) {
    return name.split(" ").slice(0, 2).map(w => w[0]).join("").toUpperCase();
}

/** Team member cards (Bootstrap columns). Put inside <div class="row team-row ...">. */
function teamCardsHtml() {
    return TEAM.map((n, i) => `
      <div class="col-6 col-md-4 col-lg reveal" style="transition-delay:${i * 90}ms">
        <div class="team-card">
          <div class="team-avatar">${esc(initials(n))}</div>
          <h5 class="team-name">${esc(n)}</h5>
          <div class="team-role">Team Member</div>
        </div>
      </div>`).join("");
}

/** HTML escape: never put user text straight into innerHTML. */
function esc(value) {
    return String(value ?? "").replace(/[&<>"']/g, c => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"
    }[c]));
}

/**
 * Backend address.
 * - Opened from Spring Boot (localhost:8080) -> "" (same server)
 * - Opened from VS Code Live Server (localhost:5500 etc.) -> backend on port 8080
 */
const API_BASE = (location.port === "8080" || location.port === "" || location.protocol === "https:")
    ? "" : "http://" + location.hostname + ":8080";   // page on 127.0.0.1 -> API on 127.0.0.1 too

/** Full URL of an uploaded image (Live Server mode needs the backend host). */
function imgUrl(path) {
    return path ? API_BASE + path : "";
}

/* ---------- Login session (token kept in the browser's localStorage) ---------- */
function getToken() { try { return localStorage.getItem("lf_token"); } catch (_) { return null; } }
function getUser() { try { return JSON.parse(localStorage.getItem("lf_user") || "null"); } catch (_) { return null; } }
function setSession(token, user) {
    try { localStorage.setItem("lf_token", token); localStorage.setItem("lf_user", JSON.stringify(user)); } catch (_) { }
}
function clearSession() {
    try {
        localStorage.removeItem("lf_token"); localStorage.removeItem("lf_user");
        localStorage.removeItem("lf_report_draft");      // do not leave someone's draft behind
    } catch (_) { }
}
/** Where to go after login (only paths inside this site are allowed). */
function safeNext(next) { return next && next.startsWith("/") && !next.startsWith("//") ? next : "/"; }
/** Redirect to the login page when the user is not logged in. */
function requireLogin() {
    if (getToken()) return true;
    location.replace("/login.html?next=" + encodeURIComponent(location.pathname + location.search));
    return false;
}

async function api(path, options) {
    options = options || {};
    const headers = new Headers(options.headers || {});
    const token = getToken();
    if (token) headers.set("Authorization", "Bearer " + token);   // for FormData the browser sets Content-Type itself

    let res;
    try {
        res = await fetch(API_BASE + "/api" + path, { ...options, headers });
    } catch (e) {
        // fetch only fails like this when the server cannot be reached at all
        const base = API_BASE || location.origin;
        throw new Error("Cannot connect to the backend. Make sure Spring Boot is running " +
            "and that " + base + "/api/stats opens in your browser.");
    }
    let data = null;
    try { data = await res.json(); } catch (_) { /* empty body */ }
    if (res.status === 401 && token) clearSession();               // token expired or invalid
    if (!res.ok) throw new Error((data && data.error) || "Server error (" + res.status + ")");
    return data;
}

function formatDate(d) {
    if (!d) return "—";
    return new Date(d).toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric" });
}

/* ---------- Layout ---------- */
function renderLayout(active) {
    const link = (href, label, key) =>
        `<li class="nav-item"><a class="nav-link ${active === key ? "active" : ""}" href="${href}">${label}</a></li>`;

    const user = getUser();
    const authHtml = user
        ? `${link("/my-items.html", "My Reports", "mine")}
           <li class="nav-item"><span class="navbar-text ms-lg-3 me-2"><i class="bi bi-person-circle"></i> ${esc(user.name)}</span></li>
           <li class="nav-item"><a class="nav-link" href="#" id="logoutLink">Logout</a></li>`
        : `${link("/login.html", "Login", "login")}
           <li class="nav-item"><a class="btn btn-light btn-sm ms-lg-2 mt-1" href="/register.html">Register</a></li>`;

    document.getElementById("nav").innerHTML = `
    <nav class="navbar navbar-expand-lg navbar-dark sticky-top">
      <div class="container">
        <a class="navbar-brand" href="/"><i class="bi bi-search-heart"></i> Lost &amp; Found AI</a>
        <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#navMenu">
          <span class="navbar-toggler-icon"></span>
        </button>
        <div class="collapse navbar-collapse" id="navMenu">
          <ul class="navbar-nav ms-auto">
            ${link("/", "Home", "home")}
            ${link("/items.html", "Browse Items", "items")}
            ${link("/report.html?type=LOST", "Report Lost", "lost")}
            ${link("/report.html?type=FOUND", "Report Found", "found")}
            ${link("/about.html", "About", "about")}
            ${authHtml}
          </ul>
        </div>
      </div>
    </nav>`;

    document.getElementById("footer").innerHTML = `
    <footer class="site-footer text-center">
      <div class="container">
        <div class="footer-brand"><i class="bi bi-search-heart"></i> Lost &amp; Found AI</div>
        <div class="footer-eyebrow">A group project by</div>
        <div class="footer-names">${TEAM.map(n => `<span>${esc(n)}</span>`).join('<span class="dot">•</span>')}</div>
        <small class="footer-copy">© ${new Date().getFullYear()} Lost &amp; Found AI — reuniting people with what they lost 💙</small>
      </div>
    </footer>`;

    const logout = document.getElementById("logoutLink");
    if (logout) logout.onclick = async (e) => {
        e.preventDefault();
        try { await api("/auth/logout", { method: "POST" }); } catch (_) { /* token may already be invalid */ }
        clearSession();
        location.href = "/";
    };

    initChatbot();
}

/* ---------- Item card ---------- */
function itemCard(item, match) {
    const isLost = item.type === "LOST";
    const img = item.imagePath
        ? `<img class="thumb" src="${esc(imgUrl(item.imagePath))}" alt="${esc(item.title)}">`
        : `<div class="thumb-placeholder"><i class="bi bi-image"></i></div>`;
    const score = match
        ? `<span class="badge bg-primary score-pill ms-1">${match.score}% match</span>` : "";
    const resolved = item.status === "RESOLVED"
        ? `<span class="badge bg-secondary ms-1">Resolved</span>` : "";
    const reason = match && match.reason ? `<div class="small text-primary mt-1">${esc(match.reason)}</div>` : "";

    return `
    <div class="col-12 col-sm-6 col-lg-4">
      <a href="/item.html?id=${item.id}" class="text-decoration-none text-dark">
        <div class="card item-card position-relative">
          <span class="badge type-badge ${isLost ? "badge-lost" : "badge-found"}">${isLost ? "LOST" : "FOUND"}</span>
          ${img}
          <div class="card-body">
            <h6 class="card-title mb-1">${esc(item.title)} ${resolved}${score}</h6>
            <div class="small text-muted"><i class="bi bi-geo-alt"></i> ${esc(item.location || "Location not provided")}</div>
            <div class="small text-muted"><i class="bi bi-calendar-event"></i> ${formatDate(item.eventDate)}
              ${item.category ? " · " + esc(item.category) : ""}</div>
            ${reason}
          </div>
        </div>
      </a>
    </div>`;
}

/* ---------- Chatbot widget ---------- */
function initChatbot() {
    if (document.getElementById("chat-toggle")) return;
    const wrap = document.createElement("div");
    wrap.innerHTML = `
      <button id="chat-toggle" aria-label="Open chat"><i class="bi bi-chat-dots-fill"></i></button>
      <div id="chat-box">
        <div id="chat-head"><i class="bi bi-robot"></i> Lost &amp; Found Assistant</div>
        <div id="chat-msgs"></div>
        <form id="chat-form" class="d-flex border-top">
          <input id="chat-input" class="form-control border-0" placeholder="Ask me something..." autocomplete="off">
          <button class="btn btn-primary rounded-0"><i class="bi bi-send"></i></button>
        </form>
      </div>`;
    document.body.appendChild(wrap);

    const box = document.getElementById("chat-box");
    const msgs = document.getElementById("chat-msgs");
    const addMsg = (text, who) => {
        const div = document.createElement("div");
        div.className = "msg " + who;
        div.textContent = text;           // textContent => XSS safe
        msgs.appendChild(div);
        msgs.scrollTop = msgs.scrollHeight;
    };

    addMsg("Hi! 👋 I can help you with lost & found. Try typing 'find wallet', 'how many items', 'match', 'team' or 'login'.", "bot");

    document.getElementById("chat-toggle").onclick = () => box.classList.toggle("open");
    document.getElementById("chat-form").onsubmit = async (e) => {
        e.preventDefault();
        const input = document.getElementById("chat-input");
        const text = input.value.trim();
        if (!text) return;
        addMsg(text, "user");
        input.value = "";
        try {
            const data = await api("/chat", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ message: text })
            });
            addMsg(data.reply, "bot");
        } catch (err) {
            addMsg("I can't reach the server right now. Please try again in a moment.", "bot");
        }
    };
}
