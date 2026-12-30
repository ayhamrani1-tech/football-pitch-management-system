import {
    api, badge, emptyHtml, esc, fmtDate, fmtDateTime, fmtDuration, fmtMoney, fmtTime, loadingHtml, parseLocal,
    refreshUnread, renderFooter, renderNav, requireRole, session, setLoading, showFieldErrors, toast, toastError,
} from "./core.js";

renderNav("account");
renderFooter();

const user = requireRole("CUSTOMER");
const el = (id) => document.getElementById(id);
const MONTHS = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
let scope = "UPCOMING";

if (user) {
    el("greeting").textContent = `Hi, ${user.fullName.split(" ")[0]} 👋`;
    document.querySelectorAll("[data-tab]").forEach((b) => b.addEventListener("click", () => { location.hash = b.dataset.tab; }));
    document.querySelectorAll("[data-scope]").forEach((b) => b.addEventListener("click", () => { scope = b.dataset.scope; loadBookings(); }));
    window.addEventListener("hashchange", showTab);
    el("mark-all").addEventListener("click", markAll);
    el("profile-form").addEventListener("submit", saveProfile);
    el("password-form").addEventListener("submit", changePassword);
    showTab();
}

function showTab() {
    const tab = (location.hash || "#overview").slice(1);
    const valid = ["overview", "bookings", "notifications", "profile", "security"].includes(tab) ? tab : "overview";
    document.querySelectorAll("[data-tab]").forEach((b) => b.classList.toggle("active", b.dataset.tab === valid));
    document.querySelectorAll("[data-panel]").forEach((p) => p.classList.toggle("hidden", p.dataset.panel !== valid));
    ({ overview: loadOverview, bookings: loadBookings, notifications: loadNotifications, profile: loadProfile, security: () => {} })[valid]();
}

function bookingRow(b) {
    const d = parseLocal(b.startTime);
    return `
      <div class="booking-item">
        <div class="date-tile"><div class="d">${d.getDate()}</div><div class="m">${MONTHS[d.getMonth()]}</div></div>
        <div>
          <div class="row" style="gap:.6rem"><strong>${esc(b.pitchName)}</strong>${badge(b.status)}${b.payment ? badge(b.payment.status) : ""}</div>
          <div class="muted small">${esc(fmtDate(b.startTime))} · ${esc(fmtTime(b.startTime))}–${esc(fmtTime(b.endTime))} (${esc(fmtDuration(b.durationMinutes))})</div>
          <div class="small">Ref <span class="ref">${esc(b.reference)}</span> · ${esc(fmtMoney(b.totalPrice))}</div>
        </div>
        <div><a class="btn btn-outline btn-sm" href="/booking.html?ref=${encodeURIComponent(b.reference)}">Details</a></div>
      </div>`;
}

async function loadOverview() {
    el("ov-stats").innerHTML = loadingHtml();
    try {
        const [profile, upcoming, notifs] = await Promise.all([
            api("/api/profile"), api("/api/bookings/my?scope=UPCOMING"), api("/api/notifications"),
        ]);
        setUnread(profile.unreadNotifications);
        const next = upcoming[0];
        el("ov-stats").innerHTML = [
            ["Upcoming games", profile.upcomingBookings, "Pending or confirmed"],
            ["Total bookings", profile.totalBookings, "All time"],
            ["Unread notifications", profile.unreadNotifications, "In your inbox"],
            ["Next kick-off", next ? fmtTime(next.startTime) : "—", next ? fmtDate(next.startTime) : "Nothing scheduled"],
        ].map(([l, v, s]) => `<div class="stat"><div class="label">${esc(l)}</div><div class="value">${esc(v)}</div><div class="sub">${esc(s)}</div></div>`).join("");
        el("ov-upcoming").innerHTML = upcoming.length
            ? upcoming.slice(0, 3).map(bookingRow).join("")
            : emptyHtml("No upcoming games", "Find a pitch and book your next match.");
        el("ov-notifs").innerHTML = notifs.length ? notifs.slice(0, 4).map(notifRow).join("") : emptyHtml("No notifications yet", "", "🔔");
    } catch (err) {
        el("ov-stats").innerHTML = `<div class="alert error">${esc(err.message)}</div>`;
    }
}

async function loadBookings() {
    document.querySelectorAll("[data-scope]").forEach((b) => b.classList.toggle("active", b.dataset.scope === scope));
    const list = el("booking-list");
    list.innerHTML = loadingHtml("Loading bookings...");
    try {
        const bookings = await api(`/api/bookings/my?scope=${scope}`);
        const empty = {
            UPCOMING: ["No upcoming bookings", "Your next game is one click away."],
            PAST: ["No previous bookings", "Completed games will appear here."],
            CANCELLED: ["Nothing cancelled", "Cancelled and rejected bookings appear here."],
            ALL: ["No bookings yet", "Book your first pitch to get started."],
        }[scope];
        list.innerHTML = bookings.length ? bookings.map(bookingRow).join("") : emptyHtml(empty[0], empty[1], "📅");
    } catch (err) {
        list.innerHTML = `<div class="alert error" style="margin:1rem">${esc(err.message)}</div>`;
    }
}

function notifRow(n) {
    return `
      <div class="notif ${n.read ? "read" : "unread"}" data-id="${esc(n.id)}">
        <span class="dot"></span>
        <div style="flex:1">
          <div class="row between"><strong>${esc(n.title)}</strong><span class="muted small">${esc(fmtDateTime(n.createdAt))}</span></div>
          <div class="small">${esc(n.message)}</div>
          ${n.bookingReference ? `<a class="small" href="/booking.html?ref=${encodeURIComponent(n.bookingReference)}">View booking ${esc(n.bookingReference)}</a>` : ""}
        </div>
        ${n.read ? "" : `<button class="btn btn-outline btn-sm" data-read="${esc(n.id)}">Mark read</button>`}
      </div>`;
}

async function loadNotifications() {
    const list = el("notif-list");
    list.innerHTML = loadingHtml();
    try {
        const notifs = await api("/api/notifications");
        setUnread(notifs.filter((n) => !n.read).length);
        list.innerHTML = notifs.length ? notifs.map(notifRow).join("") : emptyHtml("No notifications yet", "We'll let you know when something changes.", "🔔");
        list.querySelectorAll("[data-read]").forEach((b) => b.addEventListener("click", async () => {
            try {
                await api(`/api/notifications/${b.dataset.read}/read`, { method: "POST" });
                loadNotifications();
                refreshUnread();
            } catch (err) { toastError(err); }
        }));
    } catch (err) {
        list.innerHTML = `<div class="alert error" style="margin:1rem">${esc(err.message)}</div>`;
    }
}

async function markAll() {
    try {
        const { updated } = await api("/api/notifications/read-all", { method: "POST" });
        toast(updated ? `${updated} notification(s) marked as read` : "Everything is already read", "info");
        loadNotifications();
        refreshUnread();
    } catch (err) { toastError(err); }
}

function setUnread(n) {
    el("tab-unread").textContent = n;
}

async function loadProfile() {
    const f = el("profile-form");
    f.inert = true;
    f.setAttribute("aria-busy", "true");
    try {
        const p = await api("/api/profile");
        f.fullName.value = p.user.fullName;
        el("pf-email").value = p.user.email;
        f.phone.value = p.user.phone;
        f.city.value = p.city || "";
        f.dateOfBirth.value = p.dateOfBirth || "";
        f.preferredPosition.value = p.preferredPosition || "";
        el("pf-member").textContent = `Member since ${fmtDate(p.user.createdAt)}`;
        f.inert = false;
    } catch (err) {
        toastError(err);
    } finally {
        f.removeAttribute("aria-busy");
    }
}

async function saveProfile(e) {
    e.preventDefault();
    const f = e.target;
    const btn = f.querySelector("button[type=submit]");
    showFieldErrors(f, {});
    setLoading(btn, true);
    try {
        const p = await api("/api/profile", {
            method: "PUT",
            body: { fullName: f.fullName.value, phone: f.phone.value, city: f.city.value, dateOfBirth: f.dateOfBirth.value || null, preferredPosition: f.preferredPosition.value },
        });
        session.updateUser(p.user);
        renderNav("account");
        toast("Profile updated");
    } catch (err) {
        showFieldErrors(f, err.fieldErrors);
        toastError(err);
    } finally {
        setLoading(btn, false);
    }
}

async function changePassword(e) {
    e.preventDefault();
    const f = e.target;
    const btn = f.querySelector("button[type=submit]");
    showFieldErrors(f, {});
    setLoading(btn, true);
    try {
        await api("/api/profile/password", {
            method: "PUT",
            body: { currentPassword: f.currentPassword.value, newPassword: f.newPassword.value, confirmPassword: f.confirmPassword.value },
        });
        f.reset();
        toast("Password changed successfully");
    } catch (err) {
        showFieldErrors(f, err.fieldErrors);
        toastError(err);
    } finally {
        setLoading(btn, false);
    }
}
