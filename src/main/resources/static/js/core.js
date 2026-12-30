// Shared helpers for the customer and admin portals (ES module).

const TOKEN_KEY = "fpms.token";
const USER_KEY = "fpms.user";

export const LABELS = {
    FIVE_A_SIDE: "5-a-side", SEVEN_A_SIDE: "7-a-side", ELEVEN_A_SIDE: "11-a-side",
    ARTIFICIAL_TURF: "Artificial turf", NATURAL_GRASS: "Natural grass", HYBRID_GRASS: "Hybrid grass", INDOOR_COURT: "Indoor court",
    FLOODLIGHTS: "Floodlights", CHANGING_ROOMS: "Changing rooms", SHOWERS: "Showers", PARKING: "Parking", CAFE: "Café",
    WIFI: "Wi-Fi", EQUIPMENT_RENTAL: "Equipment rental", SPECTATOR_SEATING: "Spectator seating", FIRST_AID: "First aid",
    PENDING: "Pending", CONFIRMED: "Confirmed", CANCELLED: "Cancelled", COMPLETED: "Completed", REJECTED: "Rejected",
    UNPAID: "Unpaid", PAID: "Paid", REFUNDED: "Refunded", PENDING_VERIFICATION: "Pending verification",
    CASH_AT_FACILITY: "Cash at facility", MANUAL_TRANSFER: "Manual transfer",
    WEEKEND: "Weekend", PEAK_HOUR: "Peak hour", PROMOTION: "Promotion",
    MAINTENANCE: "Maintenance", BLOCKED: "Blocked", HOLIDAY: "Holiday",
    CUSTOMER: "Customer", EMPLOYEE: "Employee", ADMIN: "Administrator",
    MONDAY: "Monday", TUESDAY: "Tuesday", WEDNESDAY: "Wednesday", THURSDAY: "Thursday", FRIDAY: "Friday", SATURDAY: "Saturday", SUNDAY: "Sunday",
};

export const FACILITY_ICONS = {
    FLOODLIGHTS: "💡", CHANGING_ROOMS: "🚪", SHOWERS: "🚿", PARKING: "🅿️", CAFE: "☕", WIFI: "📶",
    EQUIPMENT_RENTAL: "⚽", SPECTATOR_SEATING: "🏟️", FIRST_AID: "⛑️",
};

export const label = (v) => (v == null ? "" : LABELS[v] || String(v).replaceAll("_", " ").toLowerCase().replace(/^\w/, (c) => c.toUpperCase()));

export function esc(value) {
    if (value === null || value === undefined) return "";
    return String(value)
        .replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;").replaceAll("'", "&#39;");
}

// ------------------------------------------------------------------ session

export const session = {
    get token() { return localStorage.getItem(TOKEN_KEY); },
    get user() {
        try { return JSON.parse(localStorage.getItem(USER_KEY) || "null"); } catch { return null; }
    },
    set(token, user) {
        localStorage.setItem(TOKEN_KEY, token);
        localStorage.setItem(USER_KEY, JSON.stringify(user));
    },
    updateUser(user) { localStorage.setItem(USER_KEY, JSON.stringify(user)); },
    clear() { localStorage.removeItem(TOKEN_KEY); localStorage.removeItem(USER_KEY); },
    isStaff() { const u = this.user; return !!u && (u.role === "ADMIN" || u.role === "EMPLOYEE"); },
    can(permission) {
        const u = this.user;
        if (!u) return false;
        if (u.role === "ADMIN") return true;
        return u.role === "EMPLOYEE" && (u.permissions || []).includes(permission);
    },
};

export class ApiError extends Error {
    constructor(status, body) {
        super((body && body.message) || `Request failed (${status})`);
        this.status = status;
        this.code = body && body.code;
        this.fieldErrors = (body && body.fieldErrors) || {};
    }
}

export async function api(path, { method = "GET", body, form, raw = false } = {}) {
    const headers = {};
    const token = session.token;
    if (token) headers.Authorization = `Bearer ${token}`;
    let payload;
    if (form) {
        payload = form;
    } else if (body !== undefined) {
        headers["Content-Type"] = "application/json";
        payload = JSON.stringify(body);
    }
    let res;
    try {
        res = await fetch(path, { method, headers, body: payload });
    } catch {
        throw new ApiError(0, { message: "Cannot reach the server. Please check your connection." });
    }
    if (res.status === 401 && token && !path.startsWith("/api/auth/login")) {
        session.clear();
        const back = encodeURIComponent(location.pathname + location.search);
        location.href = `/login.html?expired=1&next=${back}`;
        throw new ApiError(401, { message: "Your session has expired. Please log in again." });
    }
    if (raw) {
        if (!res.ok) throw new ApiError(res.status, await safeJson(res));
        return res;
    }
    if (res.status === 204) return null;
    const data = await safeJson(res);
    if (!res.ok) throw new ApiError(res.status, data);
    return data;
}

async function safeJson(res) {
    try { return await res.json(); } catch { return null; }
}

export async function logout() {
    try { await api("/api/auth/logout", { method: "POST" }); } catch { /* token may already be invalid */ }
    session.clear();
    location.href = "/index.html";
}

/** Redirects to login unless the current user has one of the given roles. */
export function requireRole(...roles) {
    const u = session.user;
    if (!u || !session.token) {
        location.href = `/login.html?next=${encodeURIComponent(location.pathname + location.search)}`;
        return null;
    }
    if (roles.length && !roles.includes(u.role)) {
        location.href = u.role === "CUSTOMER" ? "/account.html" : "/admin/index.html";
        return null;
    }
    return u;
}

// ------------------------------------------------------------------ formatting

const DAY = new Intl.DateTimeFormat("en-GB", { weekday: "short", day: "numeric", month: "short", year: "numeric" });
const DAY_SHORT = new Intl.DateTimeFormat("en-GB", { day: "numeric", month: "short" });

export function parseLocal(value) {
    if (!value) return null;
    if (value instanceof Date) return value;
    const [d, t = "00:00"] = String(value).split("T");
    const [y, m, day] = d.split("-").map(Number);
    const [hh, mm] = t.split(":").map(Number);
    return new Date(y, m - 1, day, hh || 0, mm || 0);
}
export const fmtDate = (v) => (v ? DAY.format(parseLocal(v)) : "");
export const fmtDateShort = (v) => (v ? DAY_SHORT.format(parseLocal(v)) : "");
export const fmtTime = (v) => {
    if (!v) return "";
    const s = String(v);
    return s.includes("T") ? s.split("T")[1].slice(0, 5) : s.slice(0, 5);
};
export const fmtDateTime = (v) => (v ? `${fmtDate(v)} · ${fmtTime(v)}` : "");
export const fmtMoney = (amount, currency = "JOD") =>
    amount == null ? "" : `${Number(amount).toFixed(2)} ${currency}`;
export const fmtDuration = (min) => {
    const h = Math.floor(min / 60), m = min % 60;
    return h && m ? `${h}h ${m}m` : h ? `${h}h` : `${m}m`;
};
export const isoDate = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
export const todayIso = () => isoDate(new Date());
export const addDays = (iso, n) => { const d = parseLocal(iso); d.setDate(d.getDate() + n); return isoDate(d); };

export const badge = (status) => `<span class="badge ${esc(status)}">${esc(label(status))}</span>`;
export const loadingHtml = (text = "Loading...") => `<div class="loading"><span class="spinner"></span><span>${esc(text)}</span></div>`;
export const emptyHtml = (title, text = "", icon = "⚽") =>
    `<div class="empty"><div class="icon">${icon}</div><h3>${esc(title)}</h3><p>${esc(text)}</p></div>`;

export function param(name) {
    return new URLSearchParams(location.search).get(name);
}

// ------------------------------------------------------------------ feedback

function toastHost() {
    let host = document.querySelector(".toast-host");
    if (!host) {
        host = document.createElement("div");
        host.className = "toast-host";
        host.setAttribute("role", "status");
        host.setAttribute("aria-live", "polite");
        document.body.appendChild(host);
    }
    return host;
}

export function toast(message, type = "success", ms = 4200) {
    const el = document.createElement("div");
    el.className = `toast ${type}`;
    el.textContent = message;
    toastHost().appendChild(el);
    setTimeout(() => el.remove(), ms);
}

export function toastError(err) {
    toast(err instanceof Error ? err.message : String(err), "error", 6000);
}

/**
 * Opens a modal. `content` is trusted HTML built by the caller (values must be escaped).
 * Resolves with the form values (object) on confirm, or null when dismissed.
 */
export function modal({ title, content, confirmText = "Confirm", cancelText = "Cancel", danger = false, wide = false, onConfirm }) {
    return new Promise((resolve) => {
        const backdrop = document.createElement("div");
        backdrop.className = "modal-backdrop";
        backdrop.innerHTML = `
            <div class="modal ${wide ? "wide" : ""}" role="dialog" aria-modal="true" aria-label="${esc(title)}">
              <header><h3>${esc(title)}</h3><button class="close" data-dismiss aria-label="Close">×</button></header>
              <form novalidate>
                <div class="content">${content}<div class="alert error hidden" data-error></div></div>
                <footer>
                  ${cancelText ? `<button type="button" class="btn btn-outline" data-dismiss>${esc(cancelText)}</button>` : ""}
                  ${confirmText ? `<button type="submit" class="btn ${danger ? "btn-danger" : "btn-primary"}">${esc(confirmText)}</button>` : ""}
                </footer>
              </form>
            </div>`;
        const close = (value) => { backdrop.remove(); document.removeEventListener("keydown", onKey); resolve(value); };
        const onKey = (e) => { if (e.key === "Escape") close(null); };
        document.addEventListener("keydown", onKey);
        backdrop.addEventListener("click", (e) => {
            if (e.target === backdrop || e.target.closest("[data-dismiss]")) close(null);
        });
        const form = backdrop.querySelector("form");
        form.addEventListener("submit", async (e) => {
            e.preventDefault();
            const values = formValues(form);
            const submit = form.querySelector('button[type="submit"]');
            const errorBox = form.querySelector("[data-error]");
            if (!onConfirm) { close(values); return; }
            try {
                setLoading(submit, true);
                errorBox.classList.add("hidden");
                const result = await onConfirm(values, form);
                close(result === undefined ? values : result);
            } catch (err) {
                setLoading(submit, false);
                errorBox.textContent = err.message;
                errorBox.classList.remove("hidden");
                showFieldErrors(form, err.fieldErrors || {});
            }
        });
        document.body.appendChild(backdrop);
        const first = backdrop.querySelector("input, select, textarea, button[type=submit]");
        if (first) first.focus();
    });
}

export function confirmDialog(title, message, { confirmText = "Confirm", danger = false } = {}) {
    return modal({ title, content: `<p>${esc(message)}</p>`, confirmText, danger }).then((v) => v !== null);
}

export function formValues(form) {
    const values = {};
    for (const el of form.elements) {
        if (!el.name || el.disabled) continue;
        if (el.type === "checkbox") {
            if (el.hasAttribute("data-group")) {
                values[el.name] = values[el.name] || [];
                if (el.checked) values[el.name].push(el.value);
            } else {
                values[el.name] = el.checked;
            }
        } else if (el.type === "radio") {
            if (el.checked) values[el.name] = el.value;
        } else {
            values[el.name] = el.value.trim() === "" ? null : el.value.trim();
        }
    }
    return values;
}

export function showFieldErrors(form, errors) {
    form.querySelectorAll(".input-invalid").forEach((el) => el.classList.remove("input-invalid"));
    form.querySelectorAll("[data-error-for]").forEach((el) => (el.textContent = ""));
    Object.entries(errors || {}).forEach(([field, msg]) => {
        const input = form.querySelector(`[name="${CSS.escape(field)}"]`);
        if (input) input.classList.add("input-invalid");
        const slot = form.querySelector(`[data-error-for="${CSS.escape(field)}"]`);
        if (slot) slot.textContent = msg;
    });
}

export function setLoading(button, loading) {
    if (!button) return;
    if (loading) {
        button.dataset.label = button.innerHTML;
        button.disabled = true;
        button.innerHTML = `<span class="spinner"></span> Please wait`;
    } else {
        button.disabled = false;
        if (button.dataset.label) button.innerHTML = button.dataset.label;
    }
}

// ------------------------------------------------------------------ layout

export function renderNav(active = "") {
    const nav = document.getElementById("site-nav");
    if (!nav) return;
    const u = session.user;
    const link = (href, text, key) => `<a href="${href}" class="${active === key ? "active" : ""}">${text}</a>`;
    let right;
    if (!u) {
        right = `${link("/login.html", "Log in", "login")}<a href="/register.html" class="btn btn-gold btn-sm">Sign up</a>`;
    } else if (u.role === "CUSTOMER") {
        right = `${link("/account.html#bookings", "My bookings", "bookings")}
                 <a href="/account.html#notifications" class="nav-bell" aria-label="Notifications">🔔<span class="count hidden" id="nav-unread"></span></a>
                 ${link("/account.html#profile", esc(u.fullName.split(" ")[0]), "account")}
                 <a href="#" data-logout>Log out</a>`;
    } else {
        right = `<a href="/admin/index.html" class="btn btn-gold btn-sm">Admin portal</a><a href="#" data-logout>Log out</a>`;
    }
    nav.innerHTML = `
      <div class="container">
        <a class="brand" href="/index.html"><span class="brand-mark">⚽</span> Golden Goal</a>
        <button class="nav-toggle" aria-label="Menu">☰</button>
        <div class="nav-links">
          ${link("/index.html", "Home", "home")}
          ${link("/pitches.html", "Pitches", "pitches")}
          ${right}
        </div>
      </div>`;
    nav.querySelector(".nav-toggle").addEventListener("click", () => nav.querySelector(".nav-links").classList.toggle("open"));
    nav.querySelectorAll("[data-logout]").forEach((a) => a.addEventListener("click", (e) => { e.preventDefault(); logout(); }));
    if (u && u.role === "CUSTOMER") refreshUnread();
}

export async function refreshUnread() {
    const el = document.getElementById("nav-unread");
    if (!el) return;
    try {
        const { count } = await api("/api/notifications/unread-count");
        el.textContent = count;
        el.classList.toggle("hidden", count === 0);
    } catch { /* the unread badge is optional */ }
}

export function renderFooter() {
    const f = document.getElementById("site-footer");
    if (!f) return;
    f.innerHTML = `
      <div class="container">
        <div class="grid">
          <div>
            <a class="brand" href="/index.html"><span class="brand-mark">⚽</span> Golden Goal Sports Park</a>
            <p style="margin-top:1rem;max-width:380px">Premium football pitches for every game. Book online in seconds, pay at the facility.</p>
          </div>
          <div><h4>Explore</h4><p><a href="/pitches.html">Browse pitches</a><br><a href="/register.html">Create account</a><br><a href="/account.html">My bookings</a></p></div>
          <div><h4>Contact</h4><p id="footer-contact">Al-Jubeiha, Amman<br>+962 6 555 0101</p></div>
        </div>
        <div class="bottom small">© ${new Date().getFullYear()} Golden Goal Sports Park · Football Pitch Management System</div>
      </div>`;
}

export function pitchCard(p, { date } = {}) {
    const facilities = [...(p.facilities || [])].slice(0, 3).map((f) => `<span class="chip">${FACILITY_ICONS[f] || ""} ${esc(label(f))}</span>`).join("");
    let avail = "";
    if (p.availableForRequest === true) avail = `<span class="badge AVAILABLE avail-tag">✓ Available</span>`;
    else if (p.availableForRequest === false) avail = `<span class="badge CANCELLED avail-tag">Unavailable</span>`;
    else if (p.availableSlots != null) avail = p.availableSlots > 0
        ? `<span class="badge AVAILABLE avail-tag">${p.availableSlots} free slots</span>`
        : `<span class="badge CANCELLED avail-tag">Fully booked</span>`;
    const href = `/pitch.html?id=${encodeURIComponent(p.id)}${date ? `&date=${encodeURIComponent(date)}` : ""}`;
    return `
      <article class="pitch-card">
        <a class="media" href="${href}">
          <img src="${esc(p.coverImage)}" alt="${esc(p.name)}" loading="lazy">
          <span class="price-tag">${esc(fmtMoney(p.hourlyPrice))}/h</span>
          ${avail}
        </a>
        <div class="body">
          <h3><a href="${href}" style="color:inherit">${esc(p.name)}</a></h3>
          <div class="muted small">📍 ${esc(p.location)}</div>
          <div class="pitch-meta">
            <span class="chip green">${esc(p.sizeLabel)}</span>
            <span class="chip">${esc(label(p.surface))}</span>
            <span class="chip">🕒 ${esc(fmtTime(p.openTime))}–${esc(fmtTime(p.closeTime))}</span>
          </div>
          <p class="muted small" style="margin:0">${esc(p.shortDescription)}</p>
          <div class="pitch-meta">${facilities}</div>
          <div class="footer">
            <span class="muted small">Up to ${esc(p.capacity)} players</span>
            <a class="btn btn-primary btn-sm" href="${href}">View &amp; book</a>
          </div>
        </div>
      </article>`;
}
