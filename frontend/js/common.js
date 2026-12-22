// Shared helpers used by every page.
const COURSES = ["B.E./B.Tech", "Integrated M.Tech (5-year)", "MBBS", "LLB", "B.Sc", "B.Com", "B.A", "BCA", "BBA", "Other"];
const INDIAN_STATES = [
  "Andhra Pradesh", "Arunachal Pradesh", "Assam", "Bihar", "Chhattisgarh", "Goa", "Gujarat",
  "Haryana", "Himachal Pradesh", "Jharkhand", "Karnataka", "Kerala", "Madhya Pradesh",
  "Maharashtra", "Manipur", "Meghalaya", "Mizoram", "Nagaland", "Odisha", "Punjab",
  "Rajasthan", "Sikkim", "Tamil Nadu", "Telangana", "Tripura", "Uttar Pradesh",
  "Uttarakhand", "West Bengal", "Andaman and Nicobar Islands", "Chandigarh",
  "Dadra and Nagar Haveli and Daman and Diu", "Delhi", "Jammu and Kashmir",
  "Ladakh", "Lakshadweep", "Puducherry"
];
function populateStates(select, emptyLabel = "Any state") {
  if (!select) return;
  select.innerHTML = `<option value="">${esc(emptyLabel)}</option>` +
    INDIAN_STATES.map((s) => `<option value="${esc(s)}">${esc(s)}</option>`).join("");
}
const page = document.body.dataset.page;
const $ = (selector) => document.querySelector(selector);

document.querySelectorAll('input[type="password"]').forEach((input) => {
  const wrap = document.createElement("div");
  wrap.className = "pw-wrap";
  input.parentNode.insertBefore(wrap, input);
  wrap.appendChild(input);
  const btn = document.createElement("button");
  btn.type = "button";
  btn.className = "pw-toggle";
  btn.textContent = "Show";
  btn.setAttribute("aria-label", "Show password");
  btn.onclick = () => {
    const show = input.type === "password";
    input.type = show ? "text" : "password";
    btn.textContent = show ? "Hide" : "Show";
    btn.setAttribute("aria-label", show ? "Hide password" : "Show password");
  };
  wrap.appendChild(btn);
});

// Always escape database text before putting it into HTML.
const esc = (value) => String(value ?? "").replace(/[&<>"']/g,
  (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
const money = (n) => n == null ? "Unavailable" : "₹" + Number(n).toLocaleString("en-IN");
const niceDate = (d) => d == null ? "Unavailable"
  : new Date(d + "T00:00:00").toLocaleDateString("en-IN", { day: "numeric", month: "short", year: "numeric" });
const safeUrl = (url) => /^https?:\/\//i.test(url || "") ? esc(url) : "#";

const csrfToken = () => (document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/) || [])[1];

async function api(path, method = "GET", body) {
  if (method !== "GET" && !csrfToken()) await fetch("/api/auth/me");
  const headers = {};
  if (body) headers["Content-Type"] = "application/json";
  if (method !== "GET") headers["X-XSRF-TOKEN"] = decodeURIComponent(csrfToken() || "");
  let response;
  try {
    response = await fetch(path, { method, headers, body: body ? JSON.stringify(body) : undefined });
  } catch (e) {
    throw new Error("Cannot reach the server. Is Spring Boot running?");
  }
  if (response.status === 204) return null;
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    const error = new Error(data.message || "Request failed (" + response.status + ")");
    error.fields = data.errors || {};
    throw error;
  }
  return data;
}

function showMessage(text, type = "error") {
  const box = $("#message");
  box.textContent = text;
  box.className = "notice " + type;
  box.hidden = !text;
  if (text) box.scrollIntoView({ block: "nearest" });
}

function showFieldErrors(fields = {}) {
  document.querySelectorAll("[data-error]").forEach((el) => { el.textContent = fields[el.dataset.error] || ""; });
}

/** Wraps a form submit with a disabled button and error display. */
function onSubmit(form, handler) {
  form.addEventListener("submit", async (event) => {
    event.preventDefault();
    const button = form.querySelector("button");
    button.disabled = true;
    showMessage("");
    showFieldErrors();
    try { await handler(); }
    catch (e) { showFieldErrors(e.fields); showMessage(e.message); }
    finally { button.disabled = false; }
  });
}

/** Runs a loader with loading and error states. */
async function load(target, work) {
  target.innerHTML = '<p class="muted">Loading…</p>';
  try { await work(); }
  catch (e) { target.innerHTML = ""; showMessage(e.message); }
}

const userPromise = api("/api/auth/me").catch(() => null);

/** Sends visitors without the right role to the login page. */
async function requireRole(role) {
  const user = await userPromise;
  if (!user || user.role !== role) {
    location.href = "login.html";
    return new Promise(() => {}); // stop here while the browser navigates
  }
  return user;
}

function deadlineBadge(s) {
  if (s.daysLeft == null) return '<span class="badge warn">Deadline unavailable</span>';
  if (s.daysLeft < 0) return '<span class="badge bad">Closed</span>';
  return `<span class="badge ${s.daysLeft <= 7 ? "warn" : "ok"}">${s.daysLeft === 0 ? "Closes today" : s.daysLeft + " days left"}</span>`;
}

function card(s, user, extra = "") {
  const save = user && user.role === "ADMIN" ? ""
    : `<button class="ghost" data-save="${s.id}" data-saved="${s.saved}">${s.saved ? "Remove saved" : "Save Scholarship"}</button>`;
  return `<article class="card">
    <h3>${esc(s.name)}</h3><div class="muted">${esc(s.provider)}</div>
    <p><strong>${money(s.amount)}</strong> <span class="muted">${esc(s.amountNote)}</span></p>
    <p class="muted">${esc(s.summary)}</p>
    <p>Deadline: <strong>${niceDate(s.deadline)}</strong> ${deadlineBadge(s)}</p>${extra}
    <div class="row"><a class="btn" href="scholarship-details.html?id=${s.id}">View Details</a>${save}</div>
  </article>`;
}

// One click handler for every Save / Remove button.
document.addEventListener("click", async (event) => {
  const button = event.target.closest("[data-save]");
  if (!button) return;
  const user = await userPromise;
  if (!user) { location.href = "login.html"; return; }
  const isSaved = button.dataset.saved === "true";
  button.disabled = true;
  try {
    await api("/api/saved/" + button.dataset.save, isSaved ? "DELETE" : "POST");
    button.dataset.saved = String(!isSaved);
    button.textContent = isSaved ? "Save Scholarship" : "Remove saved";
    if (page === "saved" && isSaved) location.reload();
  } catch (e) { showMessage(e.message); }
  finally { button.disabled = false; }
});

(async () => {
  const user = await userPromise;
  let links = [["scholarships", "Scholarships"]];
  if (!user) links.push(["eligibility", "Eligibility"], ["login", "Log in"], ["register", "Register"]);
  else if (user.role === "ADMIN") links.push(["admin-dashboard", "Admin"], ["manage-scholarships", "Manage"]);
  else links.push(["eligibility", "Eligibility"], ["saved", "Saved"], ["deadlines", "Deadlines"], ["profile", "Profile"], ["student-dashboard", "Dashboard"]);
  $("#nav").innerHTML = '<a class="brand" href="index.html">Scholarship Finder</a>'
    + '<button type="button" id="nav-back" title="Back" aria-label="Back">←</button>'
    + '<button type="button" id="nav-fwd" title="Forward" aria-label="Forward">→</button>'
    + links.map(([href, text]) => `<a href="${href}.html">${text}</a>`).join("")
    + (user ? '<button id="logout">Log out</button>' : "");
  $("#nav-back").onclick = () => history.back();
  $("#nav-fwd").onclick = () => history.forward();
  if (user) $("#logout").onclick = async () => {
    try { await api("/api/auth/logout", "POST"); location.href = "index.html"; }
    catch (e) { showMessage(e.message); }
  };
  if (!document.querySelector("footer")) {
    const footer = document.createElement("footer");
    footer.innerHTML = `<div class="footer-inner">
      <span><strong>Scholarship Finder</strong> · MySQL DBMS Project</span>
      <span><a href="index.html">Home</a><a href="scholarships.html">Scholarships</a><a href="eligibility.html">Eligibility</a><a href="login.html">Log in</a></span>
    </div>`;
    document.body.appendChild(footer);
  }
})();
