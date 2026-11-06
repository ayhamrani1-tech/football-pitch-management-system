import {
    FACILITY_ICONS, addDays, api, badge, confirmDialog, emptyHtml, esc, fmtDate, fmtDateShort, fmtDateTime,
    fmtDuration, fmtMoney, fmtTime, isoDate, label, loadingHtml, logout, modal, parseLocal, requireRole, session,
    toast, toastError, todayIso,
} from "/js/core.js";

const user = requireRole("ADMIN", "EMPLOYEE");
const view = document.getElementById("view");
const isAdmin = user && user.role === "ADMIN";
const can = (p) => session.can(p);
let meta = null;
let pitchCache = null;

const SECTIONS = [
    { id: "dashboard", title: "Dashboard", icon: "📊", sub: "Live overview of your facility", show: () => can("VIEW_BOOKINGS"), render: renderDashboard },
    { id: "bookings", title: "Bookings", icon: "📅", sub: "Search, confirm, reject, cancel and complete reservations", show: () => can("VIEW_BOOKINGS"), render: renderBookings },
    { id: "schedule", title: "Schedule", icon: "🗓️", sub: "Daily, weekly and monthly calendar", show: () => can("VIEW_SCHEDULE"), render: renderSchedule },
    { id: "availability", title: "Hours & closures", icon: "⏱️", sub: "Working days, holidays, maintenance and blocked time", show: () => can("VIEW_SCHEDULE"), render: renderAvailability },
    { id: "payments", title: "Payments", icon: "💵", sub: "Confirm cash and manual transfer payments", show: () => can("CONFIRM_PAYMENTS"), render: renderPayments },
    { id: "pitches", title: "Pitches", icon: "🏟️", sub: "Add, edit and manage pitches", show: () => true, render: renderPitches },
    { id: "customers", title: "Customers", icon: "👥", sub: "Registered customers and their activity", show: () => can("VIEW_CUSTOMERS"), render: renderCustomers },
    { id: "employees", title: "Employees", icon: "🧑‍💼", sub: "Staff accounts, roles and permissions", show: () => isAdmin, render: renderEmployees },
    { id: "pricing", title: "Pricing", icon: "🏷️", sub: "Weekend, peak-hour and promotional pricing rules", show: () => isAdmin, render: renderPricing },
    { id: "reports", title: "Reports", icon: "📈", sub: "Bookings, revenue, utilisation and customer activity", show: () => can("VIEW_REPORTS"), render: renderReports },
    { id: "settings", title: "Settings", icon: "⚙️", sub: "Booking policies, announcements and audit log", show: () => isAdmin, render: renderSettings },
];

if (user) boot();

async function boot() {
    try {
        const me = await api("/api/auth/me");
        session.updateUser(me);
        meta = await api("/api/public/info");
    } catch (err) {
        view.innerHTML = `<div class="alert error">${esc(err.message)}</div>`;
        return;
    }
    const u = session.user;
    document.getElementById("side-user").innerHTML = `<strong>${esc(u.fullName)}</strong>${esc(label(u.role))}${u.jobTitle ? ` · ${esc(u.jobTitle)}` : ""}`;
    document.getElementById("logout").addEventListener("click", logout);
    document.getElementById("side-toggle").addEventListener("click", () => document.getElementById("sidebar").classList.toggle("open"));
    document.getElementById("side-nav").innerHTML = SECTIONS.filter((s) => s.show())
        .map((s) => `<a href="#${s.id}" data-nav="${s.id}"><span class="ico">${s.icon}</span>${esc(s.title)}${s.id === "bookings" ? `<span class="pill hidden" id="pending-pill"></span>` : ""}</a>`).join("");
    window.addEventListener("hashchange", route);
    route();
}

function route() {
    const visible = SECTIONS.filter((s) => s.show());
    const id = (location.hash || "").slice(1).split("?")[0];
    const section = visible.find((s) => s.id === id) || visible[0];
    if (!section) { view.innerHTML = emptyHtml("No sections available", "Your account has no permissions assigned."); return; }
    document.querySelectorAll("[data-nav]").forEach((a) => a.classList.toggle("active", a.dataset.nav === section.id));
    document.getElementById("page-title").textContent = section.title;
    document.getElementById("page-sub").textContent = section.sub;
    document.getElementById("page-actions").innerHTML = "";
    document.getElementById("sidebar").classList.remove("open");
    view.innerHTML = loadingHtml();
    Promise.resolve(section.render()).catch((err) => { view.innerHTML = `<div class="alert error">${esc(err.message)}</div>`; });
}

function actions(html) {
    const host = document.getElementById("page-actions");
    host.innerHTML = html;
    return host;
}

async function pitches(force = false) {
    if (!pitchCache || force) pitchCache = await api("/api/admin/pitches");
    return pitchCache;
}

const cur = () => (meta ? meta.policy.currency : "JOD");
const pitchOptions = (list, selected, allLabel = "All pitches") =>
    `<option value="">${esc(allLabel)}</option>` + list.map((p) => `<option value="${p.id}" ${String(selected) === String(p.id) ? "selected" : ""}>${esc(p.name)}</option>`).join("");
const statusOptions = (values, selected, allLabel) =>
    `<option value="">${esc(allLabel)}</option>` + values.map((v) => `<option value="${v}" ${selected === v ? "selected" : ""}>${esc(label(v))}</option>`).join("");

// ====================================================================== dashboard

async function renderDashboard() {
    actions(`<a class="btn btn-primary btn-sm" href="#bookings">Manage bookings</a>`);
    const d = await api("/api/admin/dashboard");
    const pill = document.getElementById("pending-pill");
    if (pill) { pill.textContent = d.pendingBookings; pill.classList.toggle("hidden", !d.pendingBookings); }
    const stat = (l, v, s, icon, cls = "") => `<div class="stat ${cls}"><span class="icon">${icon}</span><div class="label">${esc(l)}</div><div class="value">${esc(v)}</div><div class="sub">${esc(s)}</div></div>`;
    view.innerHTML = `
      <div class="grid grid-4">
        ${stat("Revenue (paid)", fmtMoney(d.revenue, d.currency), "Confirmed payments, excl. refunds", "💰", "accent")}
        ${stat("Total reservations", d.totalBookings, `${d.pendingBookings} awaiting confirmation`, "📅")}
        ${stat("Today's reservations", d.todaysBookings, fmtDate(todayIso()), "⚽")}
        ${stat("Upcoming", d.upcomingBookings, "Pending + confirmed, not yet started", "⏭️")}
        ${stat("Pending", d.pendingBookings, "Awaiting staff confirmation", "⏳")}
        ${stat("Confirmed", d.confirmedBookings, "Accepted by staff", "✅")}
        ${stat("Completed", d.completedBookings, "Played", "🏁")}
        ${stat("Cancelled / rejected", d.cancelledBookings + d.rejectedBookings, `${d.cancelledBookings} cancelled, ${d.rejectedBookings} rejected`, "↩️")}
        ${stat("Payments to verify", d.paymentsAwaitingVerification, "Manual transfers reported by customers", "🧾")}
        ${stat("Customers", d.totalCustomers, "Registered accounts", "👥")}
        ${stat("Pitches", d.totalPitches, `${d.activePitches} active, ${d.totalPitches - d.activePitches} deactivated`, "🏟️")}
      </div>
      <div class="grid grid-2" style="margin-top:1.5rem">
        <div class="card"><div class="card-title">Today's schedule</div>${bookingTable(d.todaysSchedule, { compact: true, empty: "No reservations today" })}</div>
        <div class="card"><div class="card-title">Latest reservations</div>${bookingTable(d.recentBookings, { compact: true, empty: "No reservations yet" })}</div>
      </div>`;
    bindBookingActions(view, renderDashboard);
}

function bookingTable(list, { compact = false, empty = "No bookings found" } = {}) {
    if (!list.length) return emptyHtml(empty, "", "📭");
    return `<div class="table-wrap"><table><thead><tr>
        <th>Reference</th>${compact ? "" : "<th>Customer</th>"}<th>Pitch</th><th>When</th>${compact ? "" : "<th>Price</th><th>Payment</th>"}<th>Status</th><th></th></tr></thead><tbody>
      ${list.map((b) => `<tr>
        <td><a href="#" class="ref" data-view-booking="${b.id}">${esc(b.reference)}</a>${compact ? `<div class="muted small">${esc(b.customerName)}</div>` : ""}</td>
        ${compact ? "" : `<td>${esc(b.customerName)}<div class="muted small">${esc(b.customerPhone)}</div></td>`}
        <td>${esc(b.pitchName)}</td>
        <td>${esc(fmtDateShort(b.startTime))} <span class="muted">${esc(fmtTime(b.startTime))}–${esc(fmtTime(b.endTime))}</span></td>
        ${compact ? "" : `<td>${esc(fmtMoney(b.totalPrice, cur()))}</td><td>${b.payment ? badge(b.payment.status) : ""}</td>`}
        <td>${badge(b.status)}</td>
        <td><div class="actions">${bookingButtons(b, compact)}</div></td></tr>`).join("")}
      </tbody></table></div>`;
}

function bookingButtons(b, compact) {
    if (!can("MANAGE_BOOKINGS")) return "";
    const btns = [];
    if (b.status === "PENDING") {
        btns.push(`<button class="btn btn-primary btn-sm" data-act="confirm" data-id="${b.id}">Confirm</button>`);
        btns.push(`<button class="btn btn-outline btn-sm" data-act="reject" data-id="${b.id}">Reject</button>`);
    }
    if (b.status === "CONFIRMED" && parseLocal(b.startTime) <= new Date()) {
        btns.push(`<button class="btn btn-primary btn-sm" data-act="complete" data-id="${b.id}">Complete</button>`);
    }
    if (!compact && ["PENDING", "CONFIRMED"].includes(b.status)) {
        btns.push(`<button class="btn btn-outline btn-sm" data-act="reschedule" data-id="${b.id}">Reschedule</button>`);
        btns.push(`<button class="btn btn-outline btn-sm" data-act="cancel" data-id="${b.id}">Cancel</button>`);
    }
    return btns.join("");
}

function bindBookingActions(root, refresh) {
    root.querySelectorAll("[data-view-booking]").forEach((a) => a.addEventListener("click", (e) => { e.preventDefault(); showBooking(a.dataset.viewBooking, refresh); }));
    root.querySelectorAll("[data-act]").forEach((b) => b.addEventListener("click", () => bookingAction(b.dataset.act, b.dataset.id, refresh)));
}

async function bookingAction(act, id, refresh) {
    try {
        if (act === "confirm") {
            if (!(await confirmDialog("Confirm booking", "The customer will be notified that the booking is confirmed."))) return;
            await api(`/api/admin/bookings/${id}/confirm`, { method: "POST" });
            toast("Booking confirmed");
        } else if (act === "complete") {
            if (!(await confirmDialog("Mark as completed", "Mark this session as played/completed?"))) return;
            await api(`/api/admin/bookings/${id}/complete`, { method: "POST" });
            toast("Booking marked as completed");
        } else if (act === "reject" || act === "cancel") {
            const verb = act === "reject" ? "Reject" : "Cancel";
            const r = await modal({
                title: `${verb} booking`, confirmText: `${verb} booking`, danger: true,
                content: `<div class="field"><label for="reason">Reason (sent to the customer)</label><textarea id="reason" name="reason" maxlength="500" required></textarea></div>`,
                onConfirm: (v) => api(`/api/admin/bookings/${id}/${act}`, { method: "POST", body: { reason: v.reason } }),
            });
            if (!r) return;
            toast(`Booking ${act === "reject" ? "rejected" : "cancelled"}`);
        } else if (act === "reschedule") {
            const b = await api(`/api/admin/bookings/${id}`);
            const r = await modal({
                title: `Reschedule ${b.reference}`, confirmText: "Save new time",
                content: `<p class="muted small">Current: ${esc(fmtDateTime(b.startTime))} (${esc(fmtDuration(b.durationMinutes))}). Availability and price are re-checked on the server.</p>
                  <div class="grid grid-3">
                    <div class="field"><label>Date</label><input type="date" name="date" value="${esc(b.startTime.slice(0, 10))}" required></div>
                    <div class="field"><label>Start</label><input type="time" name="startTime" step="1800" value="${esc(fmtTime(b.startTime))}" required></div>
                    <div class="field"><label>Duration (min)</label><select name="durationMinutes">${[60, 90, 120, 150, 180].map((m) => `<option ${m === b.durationMinutes ? "selected" : ""}>${m}</option>`).join("")}</select></div>
                  </div>`,
                onConfirm: (v) => api(`/api/admin/bookings/${id}/reschedule`, { method: "POST", body: { date: v.date, startTime: v.startTime, durationMinutes: Number(v.durationMinutes) } }),
            });
            if (!r) return;
            toast("Booking rescheduled - customer notified");
        }
        refresh();
    } catch (err) { toastError(err); }
}

async function showBooking(id, refresh) {
    try {
        const b = await api(`/api/admin/bookings/${id}`);
        const p = b.payment;
        await modal({
            title: `Booking ${b.reference}`, confirmText: "", cancelText: "Close", wide: true,
            content: `
              <div class="grid grid-2">
                <dl class="kv">
                  <dt>Status</dt><dd>${badge(b.status)}</dd>
                  <dt>Pitch</dt><dd>${esc(b.pitchName)}</dd>
                  <dt>Date</dt><dd>${esc(fmtDate(b.startTime))}</dd>
                  <dt>Time</dt><dd>${esc(fmtTime(b.startTime))}–${esc(fmtTime(b.endTime))} (${esc(fmtDuration(b.durationMinutes))})</dd>
                  <dt>Total</dt><dd><strong>${esc(fmtMoney(b.totalPrice, cur()))}</strong></dd>
                  <dt>Created</dt><dd>${esc(fmtDateTime(b.createdAt))}</dd>
                  ${b.notes ? `<dt>Customer notes</dt><dd>${esc(b.notes)}</dd>` : ""}
                  ${b.statusReason ? `<dt>Status reason</dt><dd>${esc(b.statusReason)}</dd>` : ""}
                </dl>
                <dl class="kv">
                  <dt>Customer</dt><dd>${esc(b.customerName)}</dd>
                  <dt>Email</dt><dd>${esc(b.customerEmail)}</dd>
                  <dt>Phone</dt><dd>${esc(b.customerPhone)}</dd>
                  <dt>Payment</dt><dd>${p ? badge(p.status) : "—"}</dd>
                  ${p ? `<dt>Method</dt><dd>${esc(label(p.method))}</dd>` : ""}
                  ${p && p.paidAt ? `<dt>Paid on</dt><dd>${esc(fmtDateTime(p.paidAt))}${p.confirmedBy ? ` by ${esc(p.confirmedBy)}` : ""}</dd>` : ""}
                  ${p && p.note ? `<dt>Payment note</dt><dd>${esc(p.note)}</dd>` : ""}
                </dl>
              </div>
              <div class="actions" style="margin-top:1.25rem;display:flex;gap:.5rem;flex-wrap:wrap" id="modal-actions">${bookingButtons(b, false)}</div>`,
        });
    } catch (err) { toastError(err); }
}

// Booking action buttons inside the detail modal are bound via delegation.
document.addEventListener("click", (e) => {
    const btn = e.target.closest("#modal-actions [data-act]");
    if (!btn) return;
    const backdrop = btn.closest(".modal-backdrop");
    if (backdrop) backdrop.remove();
    bookingAction(btn.dataset.act, btn.dataset.id, route);
});

// ====================================================================== bookings

const bookingFilters = { q: "", from: "", to: "", pitchId: "", status: "", page: 0 };

async function renderBookings() {
    const list = await pitches();
    view.innerHTML = `
      <form class="card toolbar" id="bk-filter">
        <div style="flex:2"><label>Search</label><input name="q" placeholder="Reference, customer name, email or phone" value="${esc(bookingFilters.q)}"></div>
        <div><label>From</label><input type="date" name="from" value="${esc(bookingFilters.from)}"></div>
        <div><label>To</label><input type="date" name="to" value="${esc(bookingFilters.to)}"></div>
        <div><label>Pitch</label><select name="pitchId">${pitchOptions(list, bookingFilters.pitchId)}</select></div>
        <div><label>Status</label><select name="status">${statusOptions(["PENDING", "CONFIRMED", "COMPLETED", "CANCELLED", "REJECTED"], bookingFilters.status, "All statuses")}</select></div>
        <div style="min-width:auto"><button class="btn btn-primary" type="submit">Filter</button> <button class="btn btn-outline" type="button" id="bk-today">Today</button> <button class="btn btn-outline" type="button" id="bk-reset">Reset</button></div>
      </form>
      <div class="card" style="padding:0" id="bk-results">${loadingHtml()}</div>`;
    const form = document.getElementById("bk-filter");
    form.addEventListener("submit", (e) => {
        e.preventDefault();
        Object.assign(bookingFilters, Object.fromEntries(new FormData(form)), { page: 0 });
        loadBookings();
    });
    document.getElementById("bk-today").addEventListener("click", () => {
        Object.assign(bookingFilters, { from: todayIso(), to: todayIso(), page: 0 });
        renderBookings();
    });
    document.getElementById("bk-reset").addEventListener("click", () => {
        Object.assign(bookingFilters, { q: "", from: "", to: "", pitchId: "", status: "", page: 0 });
        renderBookings();
    });
    loadBookings();
}

async function loadBookings() {
    const box = document.getElementById("bk-results");
    box.innerHTML = loadingHtml();
    const params = new URLSearchParams();
    Object.entries(bookingFilters).forEach(([k, v]) => { if (v !== "" && v != null) params.set(k, v); });
    params.set("size", "15");
    try {
        const page = await api(`/api/admin/bookings?${params}`);
        box.innerHTML = bookingTable(page.items) + `
          <div class="pager"><span class="muted small">${page.totalItems} booking(s) · page ${page.totalPages ? page.page + 1 : 0} of ${page.totalPages}</span>
            <button class="btn btn-outline btn-sm" id="pg-prev" ${page.page <= 0 ? "disabled" : ""}>← Prev</button>
            <button class="btn btn-outline btn-sm" id="pg-next" ${page.page + 1 >= page.totalPages ? "disabled" : ""}>Next →</button></div>`;
        document.getElementById("pg-prev").addEventListener("click", () => { bookingFilters.page--; loadBookings(); });
        document.getElementById("pg-next").addEventListener("click", () => { bookingFilters.page++; loadBookings(); });
        bindBookingActions(box, loadBookings);
    } catch (err) {
        box.innerHTML = `<div class="alert error" style="margin:1rem">${esc(err.message)}</div>`;
    }
}

// ====================================================================== schedule (calendar)

const cal = { mode: "week", date: todayIso(), pitchId: "" };

async function renderSchedule() {
    const list = await pitches();
    const range = calendarRange();
    view.innerHTML = `
      <div class="cal-head">
        <h2 id="cal-title"></h2>
        <button class="btn btn-outline btn-sm" id="cal-prev">←</button>
        <button class="btn btn-outline btn-sm" id="cal-today">Today</button>
        <button class="btn btn-outline btn-sm" id="cal-next">→</button>
        <div class="seg" style="margin-left:auto">${["day", "week", "month"].map((m) => `<button data-mode="${m}" class="${cal.mode === m ? "active" : ""}">${m[0].toUpperCase() + m.slice(1)}</button>`).join("")}</div>
        <select id="cal-pitch" style="width:auto">${pitchOptions(list, cal.pitchId)}</select>
      </div>
      <div id="cal-body">${loadingHtml()}</div>
      <div class="legend" style="margin-top:1rem"><span><i style="background:var(--amber-100)"></i>Pending</span><span><i style="background:var(--green-100)"></i>Confirmed</span><span><i style="background:var(--blue-100)"></i>Completed</span><span><i style="background:var(--red-100)"></i>Cancelled / rejected</span><span><i style="background:#fef3c7"></i>Maintenance / blocked</span></div>`;
    document.getElementById("cal-title").textContent = range.title;
    document.querySelectorAll("[data-mode]").forEach((b) => b.addEventListener("click", () => { cal.mode = b.dataset.mode; renderSchedule(); }));
    const step = { day: 1, week: 7, month: 0 }[cal.mode];
    const shift = (dir) => {
        if (cal.mode === "month") { const d = parseLocal(cal.date); d.setMonth(d.getMonth() + dir, 1); cal.date = isoDate(d); }
        else cal.date = addDays(cal.date, dir * step);
        renderSchedule();
    };
    document.getElementById("cal-prev").addEventListener("click", () => shift(-1));
    document.getElementById("cal-next").addEventListener("click", () => shift(1));
    document.getElementById("cal-today").addEventListener("click", () => { cal.date = todayIso(); renderSchedule(); });
    document.getElementById("cal-pitch").addEventListener("change", (e) => { cal.pitchId = e.target.value; renderSchedule(); });

    const events = await api(`/api/admin/schedule?from=${range.from}&to=${range.to}${cal.pitchId ? `&pitchId=${cal.pitchId}` : ""}`);
    const body = document.getElementById("cal-body");
    if (cal.mode === "day") body.innerHTML = dayTimeline(events, list);
    else if (cal.mode === "week") body.innerHTML = weekGrid(events, range.from);
    else body.innerHTML = monthGrid(events, range);
    body.querySelectorAll("[data-booking]").forEach((x) => x.addEventListener("click", () => showBooking(x.dataset.booking, renderSchedule)));
    body.querySelectorAll("[data-day]").forEach((x) => x.addEventListener("click", (e) => {
        if (e.target.closest("[data-booking]")) return;
        cal.mode = "day"; cal.date = x.dataset.day; renderSchedule();
    }));
}

function calendarRange() {
    const d = parseLocal(cal.date);
    if (cal.mode === "day") return { from: cal.date, to: cal.date, title: fmtDate(cal.date) };
    if (cal.mode === "week") {
        const monday = new Date(d); monday.setDate(d.getDate() - ((d.getDay() + 6) % 7));
        const from = isoDate(monday), to = addDays(from, 6);
        return { from, to, title: `${fmtDateShort(from)} – ${fmtDate(to)}` };
    }
    const first = new Date(d.getFullYear(), d.getMonth(), 1);
    const gridStart = new Date(first); gridStart.setDate(first.getDate() - ((first.getDay() + 6) % 7));
    const from = isoDate(gridStart), to = addDays(from, 41);
    return { from, to, month: d.getMonth(), title: first.toLocaleDateString("en-GB", { month: "long", year: "numeric" }) };
}

function evChip(e) {
    const text = `${fmtTime(e.start)} ${e.kind === "BOOKING" ? e.title : `${label(e.status)}: ${e.title}`} · ${e.pitchName}`;
    return `<span class="ev ${esc(e.status)}" ${e.kind === "BOOKING" ? `data-booking="${e.id}"` : ""} title="${esc(text)}">${esc(text)}</span>`;
}

function dayTimeline(events, list) {
    const open = 8, close = 23, span = close - open;
    const rows = (cal.pitchId ? list.filter((p) => String(p.id) === String(cal.pitchId)) : list.filter((p) => p.active));
    const pos = (iso) => { const t = parseLocal(iso); return ((t.getHours() + t.getMinutes() / 60) - open) / span * 100; };
    const hours = Array.from({ length: span }, (_, i) => `<span>${String(open + i).padStart(2, "0")}:00</span>`).join("");
    return `<div class="timeline">
      <div class="tl-row" style="min-height:auto"><div class="tl-name">Pitch</div><div class="tl-track"><div class="tl-hours" style="grid-template-columns:repeat(${span},1fr)">${hours}</div></div></div>
      ${rows.map((p) => `<div class="tl-row"><div class="tl-name">${esc(p.name)}</div><div class="tl-track">
        ${events.filter((e) => e.pitchId === p.id || (e.kind === "BLOCK" && e.pitchId == null)).map((e) => {
            const left = Math.max(0, pos(e.start)), right = Math.min(100, pos(e.end));
            return `<div class="tl-ev ev ${esc(e.status)}" style="left:${left}%;width:${Math.max(1, right - left)}%" ${e.kind === "BOOKING" ? `data-booking="${e.id}"` : ""} title="${esc(e.title)}">${esc(fmtTime(e.start))}–${esc(fmtTime(e.end))} ${esc(e.title)}</div>`;
        }).join("")}</div></div>`).join("")}
    </div>`;
}

function weekGrid(events, from) {
    const days = Array.from({ length: 7 }, (_, i) => addDays(from, i));
    return `<div class="week-grid">${days.map((d) => {
        const evs = events.filter((e) => e.start.slice(0, 10) === d);
        return `<div class="week-day ${d === todayIso() ? "today" : ""}" data-day="${d}"><h4>${esc(fmtDate(d))}</h4>
          ${evs.length ? evs.map(evChip).join("") : `<div class="muted small">No events</div>`}</div>`;
    }).join("")}</div>`;
}

function monthGrid(events, range) {
    const days = Array.from({ length: 42 }, (_, i) => addDays(range.from, i));
    const dows = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"].map((d) => `<div class="dow">${d}</div>`).join("");
    return `<div class="month-grid">${dows}${days.map((d) => {
        const evs = events.filter((e) => e.start.slice(0, 10) === d);
        const other = parseLocal(d).getMonth() !== range.month;
        return `<div class="cell ${other ? "other" : ""} ${d === todayIso() ? "today" : ""}" data-day="${d}">
          <span class="num">${parseLocal(d).getDate()}</span>
          ${evs.slice(0, 3).map(evChip).join("")}${evs.length > 3 ? `<span class="muted">+${evs.length - 3} more</span>` : ""}</div>`;
    }).join("")}</div>`;
}

// ====================================================================== working hours & closures

async function renderAvailability() {
    const manage = can("MANAGE_SCHEDULE");
    if (manage) actions(`<button class="btn btn-primary btn-sm" id="add-block">+ Block time / maintenance</button>`);
    const [hours, blocks, list] = await Promise.all([
        api("/api/admin/working-hours"),
        api(`/api/admin/blocked-times?from=${addDays(todayIso(), -7)}&to=${addDays(todayIso(), 90)}`),
        pitches(),
    ]);
    view.innerHTML = `
      <div class="grid split-wide" style="align-items:start">
        <form class="card" id="wh-form">
          <div class="card-title">Facility working days &amp; hours</div>
          <p class="muted small">Bookings are only accepted inside these hours (intersected with each pitch's own hours). Uncheck a day to close the facility on that weekday.</p>
          <div class="table-wrap"><table><thead><tr><th>Day</th><th>Open</th><th>Opens</th><th>Closes</th></tr></thead><tbody>
          ${hours.map((h) => `<tr data-dow="${h.day}"><td><strong>${esc(label(h.day))}</strong></td>
            <td><input type="checkbox" name="open-${h.day}" ${h.open ? "checked" : ""} ${manage ? "" : "disabled"}></td>
            <td><input type="time" step="1800" name="openTime-${h.day}" value="${esc(fmtTime(h.openTime))}" ${manage ? "" : "disabled"}></td>
            <td><input type="time" step="1800" name="closeTime-${h.day}" value="${esc(fmtTime(h.closeTime))}" ${manage ? "" : "disabled"}></td></tr>`).join("")}
          </tbody></table></div>
          <div class="alert error hidden" id="wh-error" style="margin-top:1rem"></div>
          ${manage ? `<div class="form-actions"><button class="btn btn-primary" type="submit">Save working hours</button></div>` : ""}
        </form>
        <div class="card">
          <div class="card-title">Upcoming closures, holidays &amp; maintenance</div>
          ${blocks.length ? `<div class="table-wrap"><table><thead><tr><th>Type</th><th>Pitch</th><th>Period</th><th>Reason</th><th></th></tr></thead><tbody>
            ${blocks.map((b) => `<tr><td>${badge(b.type)}</td><td>${esc(b.pitchName)}</td>
              <td class="small">${esc(fmtDateTime(b.start))}<br>→ ${esc(fmtDateTime(b.end))}</td><td class="small">${esc(b.reason)}</td>
              <td>${manage ? `<button class="btn btn-outline btn-sm" data-del-block="${b.id}">Remove</button>` : ""}</td></tr>`).join("")}
          </tbody></table></div>` : emptyHtml("No closures scheduled", "All pitches follow the regular working hours.", "✅")}
        </div>
      </div>`;
    if (!manage) return;
    document.getElementById("wh-form").addEventListener("submit", async (e) => {
        e.preventDefault();
        const f = e.target;
        const body = hours.map((h) => ({
            day: h.day, open: f[`open-${h.day}`].checked, openTime: f[`openTime-${h.day}`].value, closeTime: f[`closeTime-${h.day}`].value,
        }));
        const errBox = document.getElementById("wh-error");
        errBox.classList.add("hidden");
        try {
            await api("/api/admin/working-hours", { method: "PUT", body });
            toast("Working hours saved");
        } catch (err) {
            errBox.textContent = Object.entries(err.fieldErrors).map(([k, v]) => `${label(k)}: ${v}`).join(" · ") || err.message;
            errBox.classList.remove("hidden");
        }
    });
    view.querySelectorAll("[data-del-block]").forEach((b) => b.addEventListener("click", async () => {
        if (!(await confirmDialog("Remove blocked period", "The pitch will become bookable again during this period.", { danger: true, confirmText: "Remove" }))) return;
        try { await api(`/api/admin/blocked-times/${b.dataset.delBlock}`, { method: "DELETE" }); toast("Blocked period removed"); renderAvailability(); }
        catch (err) { toastError(err); }
    }));
    document.getElementById("add-block").addEventListener("click", () => blockDialog(list));
}

async function blockDialog(list, cancelConflicting = false, preset = null) {
    const v0 = preset || { type: "MAINTENANCE", pitchId: "", start: `${addDays(todayIso(), 1)}T09:00`, end: `${addDays(todayIso(), 1)}T12:00`, reason: "" };
    const result = await modal({
        title: cancelConflicting ? "Cancel conflicting bookings?" : "Block time / schedule maintenance",
        confirmText: cancelConflicting ? "Block & cancel bookings" : "Create block",
        danger: cancelConflicting,
        content: `
          ${cancelConflicting ? `<div class="alert warn">${esc(preset.conflictMessage)} Confirming will cancel them and notify the customers.</div>` : ""}
          <div class="grid grid-2">
            <div class="field"><label>Type</label><select name="type">${["MAINTENANCE", "BLOCKED", "HOLIDAY"].map((t) => `<option value="${t}" ${v0.type === t ? "selected" : ""}>${label(t)}</option>`).join("")}</select></div>
            <div class="field"><label>Pitch</label><select name="pitchId">${pitchOptions(list, v0.pitchId, "Whole facility (all pitches)")}</select><div class="hint">Holidays always apply to the whole facility.</div></div>
            <div class="field"><label>Start</label><input type="datetime-local" name="start" step="1800" value="${esc(v0.start)}" required></div>
            <div class="field"><label>End</label><input type="datetime-local" name="end" step="1800" value="${esc(v0.end)}" required></div>
          </div>
          <div class="field"><label>Reason</label><input name="reason" maxlength="300" value="${esc(v0.reason)}" placeholder="e.g. Turf repair" required></div>`,
        onConfirm: async (v) => {
            try {
                return await api("/api/admin/blocked-times", {
                    method: "POST",
                    body: { type: v.type, pitchId: v.pitchId ? Number(v.pitchId) : null, start: v.start, end: v.end, reason: v.reason, cancelConflicting },
                });
            } catch (err) {
                if (err.code === "BLOCK_CONFLICTS_WITH_BOOKINGS") return { conflict: true, values: v, message: err.message };
                throw err;
            }
        },
    });
    if (!result) return;
    if (result.conflict) {
        blockDialog(list, true, { ...result.values, conflictMessage: result.message });
        return;
    }
    toast(result.cancelledBookings && result.cancelledBookings.length
        ? `Blocked. ${result.cancelledBookings.length} booking(s) cancelled and customers notified.` : "Blocked period created");
    renderAvailability();
}

// ====================================================================== payments

let paymentStatus = "PENDING_VERIFICATION";

async function renderPayments() {
    view.innerHTML = `
      <div class="toolbar"><div><label>Payment status</label><select id="pay-status">${statusOptions(["UNPAID", "PENDING_VERIFICATION", "PAID", "REFUNDED"], paymentStatus, "All payments")}</select></div></div>
      <div class="card" style="padding:0" id="pay-list">${loadingHtml()}</div>
      <p class="muted small" style="margin-top:1rem">No online payment gateway is connected. A payment is only marked as paid after a staff member confirms that cash was received at the facility or a manual bank transfer was verified.</p>`;
    document.getElementById("pay-status").addEventListener("change", (e) => { paymentStatus = e.target.value; renderPayments(); });
    const list = await api(`/api/admin/payments${paymentStatus ? `?status=${paymentStatus}` : ""}`);
    const box = document.getElementById("pay-list");
    box.innerHTML = list.length ? `<div class="table-wrap"><table><thead><tr><th>Booking</th><th>Customer</th><th>Pitch / date</th><th>Amount</th><th>Method</th><th>Status</th><th>Details</th><th></th></tr></thead><tbody>
      ${list.map((p) => `<tr>
        <td class="ref">${esc(p.bookingReference)}<div>${badge(p.bookingStatus)}</div></td>
        <td>${esc(p.customerName)}</td>
        <td>${esc(p.pitchName)}<div class="muted small">${esc(fmtDateTime(p.bookingStart))}</div></td>
        <td><strong>${esc(fmtMoney(p.amount, cur()))}</strong></td>
        <td>${esc(label(p.method))}</td>
        <td>${badge(p.status)}</td>
        <td class="small">${p.paidAt ? `Paid ${esc(fmtDateTime(p.paidAt))}${p.confirmedBy ? `<br>by ${esc(p.confirmedBy)}` : ""}` : ""}${p.note ? `<div class="muted">${esc(p.note)}</div>` : ""}</td>
        <td><div class="actions">
          ${["UNPAID", "PENDING_VERIFICATION"].includes(p.status) && !["CANCELLED", "REJECTED"].includes(p.bookingStatus) ? `<button class="btn btn-primary btn-sm" data-pay="${p.id}" data-method="${p.method}">Confirm payment</button>` : ""}
          ${p.status === "PAID" && ["CANCELLED", "REJECTED"].includes(p.bookingStatus) ? `<button class="btn btn-outline btn-sm" data-refund="${p.id}">Record refund</button>` : ""}
        </div></td></tr>`).join("")}
      </tbody></table></div>` : emptyHtml("No payments in this status", "", "💵");
    box.querySelectorAll("[data-pay]").forEach((b) => b.addEventListener("click", async () => {
        const r = await modal({
            title: "Confirm payment received", confirmText: "Mark as paid",
            content: `<div class="field"><label>Payment method</label><select name="method">
                <option value="CASH_AT_FACILITY" ${b.dataset.method === "CASH_AT_FACILITY" ? "selected" : ""}>Cash at facility</option>
                <option value="MANUAL_TRANSFER" ${b.dataset.method === "MANUAL_TRANSFER" ? "selected" : ""}>Manual transfer (verified)</option></select></div>
              <div class="field"><label>Note (optional)</label><input name="note" maxlength="300" placeholder="Receipt number, transfer reference..."></div>`,
            onConfirm: (v) => api(`/api/admin/payments/${b.dataset.pay}/confirm`, { method: "POST", body: { method: v.method, note: v.note } }),
        });
        if (r) { toast("Payment confirmed"); renderPayments(); }
    }));
    box.querySelectorAll("[data-refund]").forEach((b) => b.addEventListener("click", async () => {
        const r = await modal({
            title: "Record refund", confirmText: "Record refund", danger: true,
            content: `<div class="field"><label>Note</label><input name="reason" maxlength="300" value="Refunded in cash at facility"></div>`,
            onConfirm: (v) => api(`/api/admin/payments/${b.dataset.refund}/refund`, { method: "POST", body: { reason: v.reason } }),
        });
        if (r) { toast("Refund recorded"); renderPayments(); }
    }));
}

// ====================================================================== pitches

async function renderPitches() {
    if (isAdmin) actions(`<button class="btn btn-primary btn-sm" id="add-pitch">+ Add pitch</button>`);
    const list = await pitches(true);
    view.innerHTML = list.length ? `<div class="card" style="padding:0"><div class="table-wrap"><table><thead><tr><th></th><th>Pitch</th><th>Size / surface</th><th>Hours</th><th>Price / h</th><th>Status</th><th></th></tr></thead><tbody>
      ${list.map((p) => `<tr>
        <td><img class="thumb" src="${esc(p.coverImage)}" alt=""></td>
        <td><strong>${esc(p.name)}</strong><div class="muted small">${esc(p.location)}</div></td>
        <td>${esc(p.sizeLabel)}<div class="muted small">${esc(label(p.surface))} · ${esc(p.capacity)} players</div></td>
        <td>${esc(fmtTime(p.openTime))}–${esc(fmtTime(p.closeTime))}</td>
        <td>${esc(fmtMoney(p.hourlyPrice, cur()))}</td>
        <td>${badge(p.active ? "ACTIVE" : "INACTIVE")}</td>
        <td><div class="actions">${isAdmin ? `
          <button class="btn btn-outline btn-sm" data-edit="${p.id}">Edit</button>
          <button class="btn btn-outline btn-sm" data-images="${p.id}">Images</button>
          <button class="btn btn-outline btn-sm" data-toggle="${p.id}" data-active="${p.active}">${p.active ? "Deactivate" : "Activate"}</button>
          <button class="btn btn-outline btn-sm" data-delete="${p.id}" data-name="${esc(p.name)}">Delete</button>` : `<a class="btn btn-outline btn-sm" href="/pitch.html?id=${p.id}">View</a>`}
        </div></td></tr>`).join("")}
    </tbody></table></div></div>` : emptyHtml("No pitches yet", "Add your first pitch to start taking bookings.", "🏟️");
    if (!isAdmin) return;
    document.getElementById("add-pitch").addEventListener("click", () => pitchDialog());
    view.querySelectorAll("[data-edit]").forEach((b) => b.addEventListener("click", async () => pitchDialog(await api(`/api/admin/pitches/${b.dataset.edit}`))));
    view.querySelectorAll("[data-images]").forEach((b) => b.addEventListener("click", () => imagesDialog(b.dataset.images)));
    view.querySelectorAll("[data-toggle]").forEach((b) => b.addEventListener("click", async () => {
        const activate = b.dataset.active !== "true";
        if (!(await confirmDialog(activate ? "Activate pitch" : "Deactivate pitch",
            activate ? "Customers will be able to book this pitch again." : "Customers will no longer see or book this pitch. Existing bookings are kept.",
            { danger: !activate }))) return;
        try { await api(`/api/admin/pitches/${b.dataset.toggle}/status`, { method: "PATCH", body: { enabled: activate } }); toast(activate ? "Pitch activated" : "Pitch deactivated"); renderPitches(); }
        catch (err) { toastError(err); }
    }));
    view.querySelectorAll("[data-delete]").forEach((b) => b.addEventListener("click", async () => {
        if (!(await confirmDialog("Delete pitch", `Permanently delete "${b.dataset.name}"? This is only allowed when the pitch has no reservations.`, { danger: true, confirmText: "Delete" }))) return;
        try { await api(`/api/admin/pitches/${b.dataset.delete}`, { method: "DELETE" }); toast("Pitch deleted"); renderPitches(); }
        catch (err) { toastError(err); }
    }));
}

async function pitchDialog(p = null) {
    const facilities = meta.facilities;
    const r = await modal({
        title: p ? `Edit ${p.name}` : "Add a new pitch", confirmText: p ? "Save changes" : "Create pitch", wide: true,
        content: `
          <div class="grid grid-2">
            <div class="field"><label>Name</label><input name="name" maxlength="100" value="${esc(p ? p.name : "")}" required><div class="field-error" data-error-for="name"></div></div>
            <div class="field"><label>Location</label><input name="location" maxlength="200" value="${esc(p ? p.location : "")}" required><div class="field-error" data-error-for="location"></div></div>
            <div class="field"><label>Size</label><select name="size">${meta.sizes.map((s) => `<option value="${s.value}" ${p && p.size === s.value ? "selected" : ""}>${esc(s.label)} (min ${s.minPlayers} players)</option>`).join("")}</select><div class="field-error" data-error-for="size"></div></div>
            <div class="field"><label>Surface</label><select name="surface">${meta.surfaces.map((s) => `<option value="${s}" ${p && p.surface === s ? "selected" : ""}>${esc(label(s))}</option>`).join("")}</select></div>
            <div class="field"><label>Capacity (players)</label><input type="number" name="capacity" min="2" max="30" value="${esc(p ? p.capacity : 12)}"><div class="field-error" data-error-for="capacity"></div></div>
            <div class="field"><label>Hourly price (${esc(cur())})</label><input type="number" name="hourlyPrice" min="10" max="1000" step="0.01" value="${esc(p ? p.hourlyPrice : "30.00")}"><div class="field-error" data-error-for="hourlyPrice"></div></div>
            <div class="field"><label>Opening time</label><input type="time" step="1800" name="openTime" value="${esc(p ? fmtTime(p.openTime) : "08:00")}"><div class="field-error" data-error-for="openTime"></div></div>
            <div class="field"><label>Closing time</label><input type="time" step="1800" name="closeTime" value="${esc(p ? fmtTime(p.closeTime) : "23:00")}"><div class="field-error" data-error-for="closeTime"></div></div>
          </div>
          <div class="field"><label>Description</label><textarea name="description" maxlength="2000" required>${esc(p ? p.description : "")}</textarea><div class="field-error" data-error-for="description"></div></div>
          <div class="field"><label>Facilities</label><div class="checkbox-grid">${facilities.map((f) => `<label><input type="checkbox" name="facilities" data-group value="${f}" ${p && p.facilities.includes(f) ? "checked" : ""}> ${FACILITY_ICONS[f] || ""} ${esc(label(f))}</label>`).join("")}</div></div>
          <label style="display:flex;gap:.5rem;align-items:center"><input type="checkbox" name="active" ${!p || p.active ? "checked" : ""}> Active (bookable by customers)</label>`,
        onConfirm: (v) => {
            const body = { ...v, capacity: v.capacity ? Number(v.capacity) : null, hourlyPrice: v.hourlyPrice };
            return api(p ? `/api/admin/pitches/${p.id}` : "/api/admin/pitches", { method: p ? "PUT" : "POST", body });
        },
    });
    if (r) { toast(p ? "Pitch updated" : "Pitch created"); renderPitches(); }
}

async function imagesDialog(id) {
    const p = await api(`/api/admin/pitches/${id}`);
    const backdropPromise = modal({
        title: `Images · ${p.name}`, confirmText: "", cancelText: "Close", wide: true,
        content: `
          <div class="img-grid" id="img-grid">${p.images.map((img) => `<figure><img src="${esc(img.url)}" alt="${esc(img.caption || "")}"><button type="button" class="btn btn-danger btn-sm" data-del-img="${img.id}">✕</button></figure>`).join("") || `<p class="muted">No images yet.</p>`}</div>
          <div class="card" style="margin-top:1rem">
            <div class="field"><label>Upload image (JPEG, PNG or WEBP, max 5 MB)</label><input type="file" id="img-file" accept="image/jpeg,image/png,image/webp"></div>
            <div class="field"><label>Caption (optional)</label><input id="img-caption" maxlength="150"></div>
            <button type="button" class="btn btn-primary btn-sm" id="img-upload">Upload</button>
          </div>`,
    });
    const backdrops = document.querySelectorAll(".modal-backdrop");
    const root = backdrops[backdrops.length - 1];
    root.querySelector("#img-upload").addEventListener("click", async () => {
        const file = root.querySelector("#img-file").files[0];
        if (!file) { toastError(new Error("Choose an image file first")); return; }
        const form = new FormData();
        form.append("file", file);
        const caption = root.querySelector("#img-caption").value.trim();
        try {
            await api(`/api/admin/pitches/${id}/images${caption ? `?caption=${encodeURIComponent(caption)}` : ""}`, { method: "POST", form });
            toast("Image uploaded");
            root.remove();
            imagesDialog(id);
            renderPitches();
        } catch (err) { toastError(err); }
    });
    root.querySelectorAll("[data-del-img]").forEach((b) => b.addEventListener("click", async () => {
        try {
            await api(`/api/admin/pitches/${id}/images/${b.dataset.delImg}`, { method: "DELETE" });
            toast("Image removed");
            root.remove();
            imagesDialog(id);
            renderPitches();
        } catch (err) { toastError(err); }
    }));
    await backdropPromise;
}

// ====================================================================== customers

let customerQuery = "";

async function renderCustomers() {
    view.innerHTML = `
      <form class="toolbar" id="cust-search"><div style="flex:1;max-width:420px"><label>Search customers</label><input name="q" value="${esc(customerQuery)}" placeholder="Name, email or phone"></div><div style="min-width:auto"><button class="btn btn-primary">Search</button></div></form>
      <div class="card" style="padding:0" id="cust-list">${loadingHtml()}</div>`;
    document.getElementById("cust-search").addEventListener("submit", (e) => { e.preventDefault(); customerQuery = e.target.q.value.trim(); renderCustomers(); });
    const list = await api(`/api/admin/customers?q=${encodeURIComponent(customerQuery)}`);
    const box = document.getElementById("cust-list");
    box.innerHTML = list.length ? `<div class="table-wrap"><table><thead><tr><th>Customer</th><th>Phone</th><th>Registered</th><th>Bookings</th><th>Last booking</th><th>Status</th><th></th></tr></thead><tbody>
      ${list.map((c) => `<tr><td><strong>${esc(c.fullName)}</strong><div class="muted small">${esc(c.email)}</div></td><td>${esc(c.phone)}</td>
        <td>${esc(fmtDate(c.createdAt))}</td><td>${esc(c.totalBookings)}</td><td>${c.lastBooking ? esc(fmtDate(c.lastBooking)) : "—"}</td>
        <td>${badge(c.enabled ? "ACTIVE" : "INACTIVE")}</td>
        <td><div class="actions"><button class="btn btn-outline btn-sm" data-cust="${c.id}">View</button>
          ${isAdmin ? `<button class="btn btn-outline btn-sm" data-cust-toggle="${c.id}" data-enabled="${c.enabled}">${c.enabled ? "Deactivate" : "Activate"}</button>` : ""}</div></td></tr>`).join("")}
    </tbody></table></div>` : emptyHtml("No customers found", "", "👥");
    box.querySelectorAll("[data-cust]").forEach((b) => b.addEventListener("click", () => customerDialog(b.dataset.cust)));
    box.querySelectorAll("[data-cust-toggle]").forEach((b) => b.addEventListener("click", async () => {
        const enable = b.dataset.enabled !== "true";
        if (!(await confirmDialog(enable ? "Activate customer" : "Deactivate customer",
            enable ? "The customer will be able to log in and book again." : "The customer will be logged out and unable to log in or book.", { danger: !enable }))) return;
        try { await api(`/api/admin/customers/${b.dataset.custToggle}/status`, { method: "PATCH", body: { enabled: enable } }); toast(enable ? "Customer activated" : "Customer deactivated"); renderCustomers(); }
        catch (err) { toastError(err); }
    }));
}

async function customerDialog(id) {
    try {
        const c = await api(`/api/admin/customers/${id}`);
        await modal({
            title: c.user.fullName, confirmText: "", cancelText: "Close", wide: true,
            content: `
              <div class="grid grid-2">
                <dl class="kv"><dt>Email</dt><dd>${esc(c.user.email)}</dd><dt>Phone</dt><dd>${esc(c.user.phone)}</dd>
                  <dt>City</dt><dd>${esc(c.city || "—")}</dd><dt>Date of birth</dt><dd>${c.dateOfBirth ? esc(fmtDate(c.dateOfBirth)) : "—"}</dd>
                  <dt>Position</dt><dd>${esc(c.preferredPosition || "—")}</dd><dt>Member since</dt><dd>${esc(fmtDate(c.user.createdAt))}</dd>
                  <dt>Status</dt><dd>${badge(c.user.enabled ? "ACTIVE" : "INACTIVE")}</dd></dl>
                <div class="grid grid-2">
                  <div class="stat"><div class="label">Bookings</div><div class="value">${esc(c.totalBookings)}</div></div>
                  <div class="stat"><div class="label">Completed</div><div class="value">${esc(c.completedBookings)}</div></div>
                  <div class="stat"><div class="label">Cancelled</div><div class="value">${esc(c.cancelledBookings)}</div></div>
                  <div class="stat"><div class="label">Total paid</div><div class="value" style="font-size:1.3rem">${esc(fmtMoney(c.totalPaid, cur()))}</div></div>
                </div>
              </div>
              <h3 style="margin-top:1.5rem">Booking history</h3>
              ${c.bookings.length ? `<div class="table-wrap"><table><thead><tr><th>Reference</th><th>Pitch</th><th>When</th><th>Price</th><th>Status</th><th>Payment</th></tr></thead><tbody>
                ${c.bookings.map((b) => `<tr><td class="ref">${esc(b.reference)}</td><td>${esc(b.pitchName)}</td><td>${esc(fmtDateTime(b.startTime))}</td><td>${esc(fmtMoney(b.totalPrice, cur()))}</td><td>${badge(b.status)}</td><td>${b.payment ? badge(b.payment.status) : ""}</td></tr>`).join("")}
              </tbody></table></div>` : `<p class="muted">No bookings yet.</p>`}`,
        });
    } catch (err) { toastError(err); }
}

// ====================================================================== employees

const PERMISSIONS = ["VIEW_BOOKINGS", "MANAGE_BOOKINGS", "CONFIRM_PAYMENTS", "VIEW_SCHEDULE", "MANAGE_SCHEDULE", "VIEW_CUSTOMERS", "VIEW_REPORTS"];

async function renderEmployees() {
    actions(`<button class="btn btn-primary btn-sm" id="add-emp">+ Add employee</button>`);
    const list = await api("/api/admin/employees");
    view.innerHTML = `<div class="card" style="padding:0"><div class="table-wrap"><table><thead><tr><th>Name</th><th>Role</th><th>Permissions</th><th>Status</th><th></th></tr></thead><tbody>
      ${list.map((u) => `<tr><td><strong>${esc(u.fullName)}</strong><div class="muted small">${esc(u.email)} · ${esc(u.phone)}</div>${u.jobTitle ? `<div class="small">${esc(u.jobTitle)}</div>` : ""}</td>
        <td>${esc(label(u.role))}</td>
        <td class="small">${u.role === "ADMIN" ? "<em>All permissions</em>" : (u.permissions.length ? u.permissions.map((p) => `<span class="chip" style="margin:2px">${esc(label(p))}</span>`).join("") : "<span class='muted'>None</span>")}</td>
        <td>${badge(u.enabled ? "ACTIVE" : "INACTIVE")}</td>
        <td><div class="actions"><button class="btn btn-outline btn-sm" data-emp-edit="${u.id}">Edit</button>
          ${u.id !== session.user.id ? `<button class="btn btn-outline btn-sm" data-emp-toggle="${u.id}" data-enabled="${u.enabled}">${u.enabled ? "Deactivate" : "Activate"}</button>` : ""}</div></td></tr>`).join("")}
    </tbody></table></div></div>`;
    document.getElementById("add-emp").addEventListener("click", () => employeeDialog());
    view.querySelectorAll("[data-emp-edit]").forEach((b) => b.addEventListener("click", () => employeeDialog(list.find((u) => String(u.id) === b.dataset.empEdit))));
    view.querySelectorAll("[data-emp-toggle]").forEach((b) => b.addEventListener("click", async () => {
        const enable = b.dataset.enabled !== "true";
        if (!(await confirmDialog(enable ? "Activate account" : "Deactivate account", enable ? "The employee will be able to log in again." : "The employee will immediately lose access.", { danger: !enable }))) return;
        try { await api(`/api/admin/employees/${b.dataset.empToggle}/status`, { method: "PATCH", body: { enabled: enable } }); toast("Account updated"); renderEmployees(); }
        catch (err) { toastError(err); }
    }));
}

async function employeeDialog(u = null) {
    const r = await modal({
        title: u ? `Edit ${u.fullName}` : "Create employee account", confirmText: u ? "Save" : "Create account", wide: true,
        content: `
          <div class="grid grid-2">
            <div class="field"><label>Full name</label><input name="fullName" value="${esc(u ? u.fullName : "")}" maxlength="100"><div class="field-error" data-error-for="fullName"></div></div>
            <div class="field"><label>Email</label><input name="email" type="email" value="${esc(u ? u.email : "")}" ${u ? "disabled" : ""}><div class="field-error" data-error-for="email"></div></div>
            <div class="field"><label>Phone</label><input name="phone" value="${esc(u ? u.phone : "")}"><div class="field-error" data-error-for="phone"></div></div>
            <div class="field"><label>Job title</label><input name="jobTitle" value="${esc(u ? u.jobTitle || "" : "")}" maxlength="80"></div>
            <div class="field"><label>Role</label><select name="role"><option value="EMPLOYEE" ${u && u.role === "EMPLOYEE" ? "selected" : ""}>Employee</option><option value="ADMIN" ${u && u.role === "ADMIN" ? "selected" : ""}>Administrator</option></select><div class="field-error" data-error-for="role"></div></div>
            ${u ? "" : `<div class="field"><label>Initial password</label><input name="password" type="password" maxlength="64"><div class="field-error" data-error-for="password"></div></div>`}
          </div>
          <label>Permissions (employees only - administrators have every permission)</label>
          <div class="perm-grid">${PERMISSIONS.map((p) => `<label><input type="checkbox" name="permissions" data-group value="${p}" ${u && u.permissions.includes(p) ? "checked" : ""}> ${esc(label(p))}</label>`).join("")}</div>`,
        onConfirm: (v) => u
            ? api(`/api/admin/employees/${u.id}`, { method: "PUT", body: { fullName: v.fullName, phone: v.phone, role: v.role, jobTitle: v.jobTitle, permissions: v.permissions } })
            : api("/api/admin/employees", { method: "POST", body: v }),
    });
    if (r) { toast(u ? "Employee updated" : "Employee account created"); renderEmployees(); }
}

// ====================================================================== pricing

async function renderPricing() {
    actions(`<button class="btn btn-primary btn-sm" id="add-rule">+ Add pricing rule</button>`);
    const [rules, list] = await Promise.all([api("/api/admin/pricing-rules"), pitches()]);
    view.innerHTML = `
      <div class="card" style="padding:0">${rules.length ? `<div class="table-wrap"><table><thead><tr><th>Rule</th><th>Applies to</th><th>Days</th><th>Time</th><th>Valid</th><th>Change</th><th>Status</th><th></th></tr></thead><tbody>
        ${rules.map((r) => `<tr><td><strong>${esc(r.name)}</strong><div class="muted small">${esc(label(r.type))}</div></td><td>${esc(r.pitchName)}</td>
          <td class="small">${r.days.length ? r.days.map((d) => label(d).slice(0, 3)).join(", ") : "Every day"}</td>
          <td>${r.startTime ? `${esc(fmtTime(r.startTime))}–${esc(fmtTime(r.endTime))}` : "All day"}</td>
          <td class="small">${r.validFrom || r.validTo ? `${r.validFrom ? esc(fmtDate(r.validFrom)) : "…"}<br>→ ${r.validTo ? esc(fmtDate(r.validTo)) : "…"}` : "Always"}</td>
          <td><strong style="color:${Number(r.percentChange) < 0 ? "var(--green-600)" : "var(--amber-600)"}">${Number(r.percentChange) > 0 ? "+" : ""}${esc(Number(r.percentChange))}%</strong></td>
          <td>${badge(r.active ? "ACTIVE" : "INACTIVE")}</td>
          <td><div class="actions"><button class="btn btn-outline btn-sm" data-rule-edit="${r.id}">Edit</button><button class="btn btn-outline btn-sm" data-rule-del="${r.id}">Delete</button></div></td></tr>`).join("")}
      </tbody></table></div>` : emptyHtml("No pricing rules", "All bookings use the standard hourly price.", "🏷️")}</div>
      <div class="card" style="margin-top:1.5rem">
        <div class="card-title">Price preview</div>
        <p class="muted small">Check the exact price a customer will be quoted (uses the live pricing engine).</p>
        <form class="toolbar" id="preview" style="margin:0">
          <div><label>Pitch</label><select name="pitch">${list.filter((p) => p.active).map((p) => `<option value="${p.id}">${esc(p.name)}</option>`).join("")}</select></div>
          <div><label>Date</label><input type="date" name="date" value="${addDays(todayIso(), 1)}"></div>
          <div><label>Start</label><input type="time" name="start" step="1800" value="18:00"></div>
          <div><label>Duration</label><select name="duration">${[60, 90, 120, 150, 180].map((m) => `<option value="${m}">${fmtDuration(m)}</option>`).join("")}</select></div>
          <div style="min-width:auto"><button class="btn btn-primary">Calculate</button></div>
        </form>
        <div id="preview-result" style="margin-top:1rem"></div>
      </div>`;
    document.getElementById("add-rule").addEventListener("click", () => ruleDialog(null, list));
    view.querySelectorAll("[data-rule-edit]").forEach((b) => b.addEventListener("click", () => ruleDialog(rules.find((r) => String(r.id) === b.dataset.ruleEdit), list)));
    view.querySelectorAll("[data-rule-del]").forEach((b) => b.addEventListener("click", async () => {
        if (!(await confirmDialog("Delete pricing rule", "Future quotes will no longer include this rule. Existing bookings keep their price.", { danger: true, confirmText: "Delete" }))) return;
        try { await api(`/api/admin/pricing-rules/${b.dataset.ruleDel}`, { method: "DELETE" }); toast("Pricing rule deleted"); renderPricing(); }
        catch (err) { toastError(err); }
    }));
    document.getElementById("preview").addEventListener("submit", async (e) => {
        e.preventDefault();
        const f = e.target;
        const out = document.getElementById("preview-result");
        try {
            const q = await api(`/api/pitches/${f.pitch.value}/quote?date=${f.date.value}&startTime=${f.start.value}&duration=${f.duration.value}`);
            out.innerHTML = `<div class="price-box"><div class="line"><span>Base amount</span><span>${esc(fmtMoney(q.baseAmount, q.currency))}</span></div>
              <div class="line"><span>Adjustments ${q.appliedRules.length ? `(${esc(q.appliedRules.join(", "))})` : ""}</span><span>${esc(fmtMoney(q.adjustmentAmount, q.currency))}</span></div>
              <div class="line"><span>Final price</span><span class="total">${esc(fmtMoney(q.totalPrice, q.currency))}</span></div>
              <div class="muted small">${q.available ? "Slot is currently available" : esc(q.message)}</div></div>`;
        } catch (err) { out.innerHTML = `<div class="alert error">${esc(err.message)}</div>`; }
    });
}

async function ruleDialog(r, list) {
    const days = ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"];
    const result = await modal({
        title: r ? `Edit ${r.name}` : "New pricing rule", confirmText: r ? "Save" : "Create rule", wide: true,
        content: `
          <div class="grid grid-2">
            <div class="field"><label>Name</label><input name="name" maxlength="100" value="${esc(r ? r.name : "")}"><div class="field-error" data-error-for="name"></div></div>
            <div class="field"><label>Type</label><select name="type">${["WEEKEND", "PEAK_HOUR", "PROMOTION"].map((t) => `<option value="${t}" ${r && r.type === t ? "selected" : ""}>${label(t)}</option>`).join("")}</select></div>
            <div class="field"><label>Applies to</label><select name="pitchId">${pitchOptions(list, r ? r.pitchId : "")}</select></div>
            <div class="field"><label>Percentage change (-90 to 200)</label><input type="number" step="0.01" name="percentChange" value="${esc(r ? r.percentChange : "10")}"><div class="hint">Use a negative value for discounts.</div><div class="field-error" data-error-for="percentChange"></div></div>
            <div class="field"><label>From time (optional)</label><input type="time" step="1800" name="startTime" value="${esc(r && r.startTime ? fmtTime(r.startTime) : "")}"><div class="field-error" data-error-for="startTime"></div></div>
            <div class="field"><label>To time (optional)</label><input type="time" step="1800" name="endTime" value="${esc(r && r.endTime ? fmtTime(r.endTime) : "")}"><div class="field-error" data-error-for="endTime"></div></div>
            <div class="field"><label>Valid from (optional)</label><input type="date" name="validFrom" value="${esc(r && r.validFrom ? r.validFrom : "")}"></div>
            <div class="field"><label>Valid to (optional)</label><input type="date" name="validTo" value="${esc(r && r.validTo ? r.validTo : "")}"><div class="field-error" data-error-for="validTo"></div></div>
          </div>
          <label>Days (leave empty for every day)</label>
          <div class="checkbox-grid">${days.map((d) => `<label><input type="checkbox" name="days" data-group value="${d}" ${r && r.days.includes(d) ? "checked" : ""}> ${label(d)}</label>`).join("")}</div>
          <div class="field-error" data-error-for="days"></div>
          <label style="display:flex;gap:.5rem;align-items:center;margin-top:1rem"><input type="checkbox" name="active" ${!r || r.active ? "checked" : ""}> Active</label>`,
        onConfirm: (v) => {
            const body = { ...v, pitchId: v.pitchId ? Number(v.pitchId) : null, percentChange: v.percentChange };
            return api(r ? `/api/admin/pricing-rules/${r.id}` : "/api/admin/pricing-rules", { method: r ? "PUT" : "POST", body });
        },
    });
    if (result) { toast(r ? "Pricing rule updated" : "Pricing rule created"); renderPricing(); }
}

// ====================================================================== reports

const report = { from: addDays(todayIso(), -29), to: todayIso(), granularity: "DAILY" };

async function renderReports() {
    view.innerHTML = `
      <form class="card toolbar" id="rp-form">
        <div><label>From</label><input type="date" name="from" value="${report.from}"></div>
        <div><label>To</label><input type="date" name="to" value="${report.to}"></div>
        <div><label>Group by</label><select name="granularity">${["DAILY", "WEEKLY", "MONTHLY"].map((g) => `<option ${report.granularity === g ? "selected" : ""}>${g}</option>`).join("")}</select></div>
        <div style="min-width:auto" class="row"><button class="btn btn-primary">Generate</button>
          <button type="button" class="btn btn-outline" data-preset="7">Last 7 days</button><button type="button" class="btn btn-outline" data-preset="30">Last 30 days</button>
          <button type="button" class="btn btn-outline" id="rp-csv">Export CSV</button></div>
      </form>
      <div id="rp-body">${loadingHtml("Crunching numbers...")}</div>`;
    const form = document.getElementById("rp-form");
    form.addEventListener("submit", (e) => { e.preventDefault(); Object.assign(report, Object.fromEntries(new FormData(form))); renderReports(); });
    form.querySelectorAll("[data-preset]").forEach((b) => b.addEventListener("click", () => {
        Object.assign(report, { from: addDays(todayIso(), -(Number(b.dataset.preset) - 1)), to: todayIso() });
        renderReports();
    }));
    document.getElementById("rp-csv").addEventListener("click", async () => {
        try {
            const res = await api(`/api/admin/reports/export.csv?from=${report.from}&to=${report.to}`, { raw: true });
            const blob = await res.blob();
            const a = document.createElement("a");
            a.href = URL.createObjectURL(blob);
            a.download = `bookings-${report.from}-to-${report.to}.csv`;
            a.click();
            URL.revokeObjectURL(a.href);
        } catch (err) { toastError(err); }
    });
    const body = document.getElementById("rp-body");
    try {
        const r = await api(`/api/admin/reports?from=${report.from}&to=${report.to}&granularity=${report.granularity}`);
        const t = r.totals;
        const maxTotal = Math.max(1, ...r.trend.map((x) => x.total));
        const maxRev = Math.max(1, ...r.trend.map((x) => Number(x.revenue)));
        const stat = (l, v, s = "") => `<div class="stat"><div class="label">${esc(l)}</div><div class="value">${esc(v)}</div><div class="sub">${esc(s)}</div></div>`;
        body.innerHTML = `
          <div class="grid grid-4">
            ${stat("Bookings", t.totalBookings, `${t.effectiveBookings} effective`)}
            ${stat("Revenue (paid)", fmtMoney(t.revenue, r.currency), `${t.completed} completed`)}
            ${stat("Cancellation rate", `${t.cancellationRatePercent}%`, `${t.cancelled} cancelled · ${t.rejected} rejected`)}
            ${stat("Hours booked", t.bookedHours, `${t.activeCustomers} active · ${t.newCustomers} new customers`)}
          </div>
          <div class="card" style="margin-top:1.5rem"><div class="card-title">Bookings per ${esc(report.granularity.toLowerCase().replace("ly", "")).replace("dai", "day")} (green: effective · red: cancelled/rejected)</div>
            ${r.trend.length ? `<div class="bars">${r.trend.map((x) => {
                const eff = x.total - x.cancelled - x.rejected;
                return `<div class="bar-col" title="${esc(x.period)}: ${x.total} bookings"><span class="bar-val">${x.total || ""}</span>
                  <div class="bar-stack" style="height:${(x.total / maxTotal) * 170}px"><div class="bar" style="flex:${eff}"></div><div class="bar cancel" style="flex:${x.cancelled + x.rejected}"></div></div>
                  <span class="bar-label">${esc(report.granularity === "DAILY" ? fmtDateShort(x.period) : x.period.replace("Week of ", "Wk "))}</span></div>`;
            }).join("")}</div>` : emptyHtml("No data in range")}
          </div>
          <div class="card" style="margin-top:1.5rem"><div class="card-title">Revenue (paid) per period</div>
            <div class="bars">${r.trend.map((x) => `<div class="bar-col" title="${esc(x.period)}: ${esc(fmtMoney(x.revenue, r.currency))}"><span class="bar-val">${Number(x.revenue) ? Number(x.revenue).toFixed(0) : ""}</span>
              <div class="bar" style="height:${(Number(x.revenue) / maxRev) * 170}px;background:linear-gradient(180deg,var(--gold-500),#d99a00)"></div>
              <span class="bar-label">${esc(report.granularity === "DAILY" ? fmtDateShort(x.period) : x.period.replace("Week of ", "Wk "))}</span></div>`).join("")}</div>
          </div>
          <div class="grid grid-2" style="margin-top:1.5rem">
            <div class="card"><div class="card-title">Most booked pitches</div>
              <div class="table-wrap"><table><thead><tr><th>#</th><th>Pitch</th><th>Bookings</th><th>Hours</th><th>Revenue</th></tr></thead><tbody>
              ${r.topPitches.map((p, i) => `<tr><td>${i + 1}</td><td>${esc(p.pitchName)}</td><td>${esc(p.bookings)}</td><td>${esc(p.bookedHours)}</td><td>${esc(fmtMoney(p.revenue, r.currency))}</td></tr>`).join("")}
              </tbody></table></div></div>
            <div class="card"><div class="card-title">Pitch utilisation (booked ÷ open hours)</div>
              ${r.utilization.map((u) => `<div class="hbar"><span>${esc(u.pitchName)}</span><div class="track"><div class="fill" style="width:${u.utilizationPercent}%"></div></div><strong>${esc(u.utilizationPercent)}%</strong></div>`).join("")}
              <p class="muted small">Open hours combine facility working hours with each pitch's own hours over the selected range.</p></div>
          </div>
          <div class="card" style="margin-top:1.5rem"><div class="card-title">Customer activity (top 10)</div>
            ${r.customerActivity.length ? `<div class="table-wrap"><table><thead><tr><th>Customer</th><th>Bookings</th><th>Cancellations</th><th>Total paid</th><th>Last booking</th></tr></thead><tbody>
            ${r.customerActivity.map((c) => `<tr><td>${esc(c.customerName)}<div class="muted small">${esc(c.email)}</div></td><td>${esc(c.bookings)}</td><td>${esc(c.cancellations)}</td><td>${esc(fmtMoney(c.totalPaid, r.currency))}</td><td>${esc(fmtDateTime(c.lastBooking))}</td></tr>`).join("")}
            </tbody></table></div>` : emptyHtml("No customer activity in range")}</div>`;
    } catch (err) {
        body.innerHTML = `<div class="alert error">${esc(err.message)}</div>`;
    }
}

// ====================================================================== settings

async function renderSettings() {
    const [settings, audit] = await Promise.all([api("/api/admin/settings"), api("/api/admin/audit-logs")]);
    view.innerHTML = `
      <div class="grid split-wide" style="align-items:start">
        <form class="card" id="settings-form">
          <div class="card-title">System policies</div>
          ${settings.map((s) => `<div class="field"><label>${esc(s.description || s.key)} <span class="muted small">(${esc(s.key)})</span></label>
            ${s.key === "booking.auto-confirm"
                ? `<select name="${esc(s.key)}"><option value="false" ${s.value === "false" ? "selected" : ""}>No - staff confirm each booking</option><option value="true" ${s.value === "true" ? "selected" : ""}>Yes - confirm instantly</option></select>`
                : `<input name="${esc(s.key)}" value="${esc(s.value)}" ${s.editable ? "" : "disabled"}>`}
            <div class="field-error" data-error-for="${esc(s.key)}"></div></div>`).join("")}
          <div class="form-actions"><button class="btn btn-primary" type="submit">Save policies</button></div>
        </form>
        <div class="stack">
          <form class="card" id="announce-form">
            <div class="card-title">Send announcement</div>
            <p class="muted small">Delivered as an in-app notification to every active customer.</p>
            <div class="field"><label>Title</label><input name="title" maxlength="150"><div class="field-error" data-error-for="title"></div></div>
            <div class="field"><label>Message</label><textarea name="message" maxlength="1000"></textarea><div class="field-error" data-error-for="message"></div></div>
            <div class="form-actions"><button class="btn btn-gold" type="submit">Send to all customers</button></div>
          </form>
          <div class="card"><div class="card-title">Audit log (latest 200 actions)</div>
            <div class="table-wrap" style="max-height:480px;overflow:auto"><table><thead><tr><th>When</th><th>Who</th><th>Action</th><th>Details</th></tr></thead><tbody>
            ${audit.map((a) => `<tr><td class="small">${esc(fmtDateTime(a.createdAt))}</td><td class="small">${esc(a.actorEmail || "system")}</td><td class="small"><strong>${esc(a.action)}</strong><div class="muted">${esc(a.entityType)} ${esc(a.entityId || "")}</div></td><td class="small">${esc(a.details || "")}</td></tr>`).join("")}
            </tbody></table></div></div>
        </div>
      </div>`;
    const sf = document.getElementById("settings-form");
    sf.addEventListener("submit", async (e) => {
        e.preventDefault();
        const values = {};
        settings.filter((s) => s.editable).forEach((s) => {
            const v = sf.elements[s.key].value.trim();
            if (v !== s.value) values[s.key] = v;
        });
        if (!Object.keys(values).length) { toast("Nothing to save", "info"); return; }
        try {
            await api("/api/admin/settings", { method: "PUT", body: { values } });
            meta = await api("/api/public/info");
            toast("Policies saved");
            renderSettings();
        } catch (err) {
            Object.entries(err.fieldErrors).forEach(([k, v]) => { const slot = sf.querySelector(`[data-error-for="${CSS.escape(k)}"]`); if (slot) slot.textContent = v; });
            toastError(err);
        }
    });
    const af = document.getElementById("announce-form");
    af.addEventListener("submit", async (e) => {
        e.preventDefault();
        if (!(await confirmDialog("Send announcement", "Send this message to every active customer?"))) return;
        try {
            const res = await api("/api/admin/announcements", { method: "POST", body: { title: af.title.value, message: af.message.value } });
            toast(`Announcement sent to ${res.recipients} customer(s)`);
            af.reset();
        } catch (err) {
            Object.entries(err.fieldErrors).forEach(([k, v]) => { const slot = af.querySelector(`[data-error-for="${CSS.escape(k)}"]`); if (slot) slot.textContent = v; });
            toastError(err);
        }
    });
}
