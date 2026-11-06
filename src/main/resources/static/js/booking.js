import {
    api, badge, esc, fmtDate, fmtDateTime, fmtDuration, fmtMoney, fmtTime, label, loadingHtml, modal, param,
    refreshUnread, renderFooter, renderNav, requireRole, toast,
} from "./core.js";

renderNav("bookings");
renderFooter();

const user = requireRole("CUSTOMER");
const ref = param("ref");
const box = document.getElementById("booking");

if (user) load();

async function load() {
    if (!ref) {
        box.innerHTML = `<div class="alert error">No booking reference given.</div>`;
        return;
    }
    box.innerHTML = loadingHtml();
    try {
        render(await api(`/api/bookings/${encodeURIComponent(ref)}`));
    } catch (err) {
        box.innerHTML = `<div class="alert error">${esc(err.message)}</div>`;
    }
}

function render(b) {
    const isNew = param("new") === "1";
    document.getElementById("b-title").textContent = isNew ? "Reservation received!" : `Booking ${b.reference}`;
    document.getElementById("b-subtitle").textContent = isNew
        ? (b.status === "CONFIRMED" ? "Your pitch is confirmed. See you on the pitch!" : "Our staff will confirm your booking shortly - you'll get a notification.")
        : `${b.pitchName} · ${fmtDate(b.startTime)}`;
    const p = b.payment;
    box.innerHTML = `
      ${isNew ? `<div class="alert success">✅ Booking reference <strong class="ref">${esc(b.reference)}</strong> - keep it for check-in.</div>` : ""}
      <div class="grid grid-2">
        <div class="card">
          <div class="row between"><div class="card-title" style="margin:0">Reservation</div>${badge(b.status)}</div>
          <table style="margin-top:1rem"><tbody>
            <tr><th>Reference</th><td class="ref">${esc(b.reference)}</td></tr>
            <tr><th>Pitch</th><td><a href="/pitch.html?id=${esc(b.pitchId)}">${esc(b.pitchName)}</a><div class="muted small">${esc(b.pitchLocation)}</div></td></tr>
            <tr><th>Date</th><td>${esc(fmtDate(b.startTime))}</td></tr>
            <tr><th>Time</th><td>${esc(fmtTime(b.startTime))} – ${esc(fmtTime(b.endTime))} (${esc(fmtDuration(b.durationMinutes))})</td></tr>
            <tr><th>Total price</th><td><strong>${esc(fmtMoney(b.totalPrice))}</strong></td></tr>
            ${b.notes ? `<tr><th>Your notes</th><td>${esc(b.notes)}</td></tr>` : ""}
            ${b.statusReason ? `<tr><th>Status note</th><td>${esc(b.statusReason)}</td></tr>` : ""}
            <tr><th>Booked on</th><td>${esc(fmtDateTime(b.createdAt))}</td></tr>
          </tbody></table>
        </div>
        <div class="card">
          <div class="row between"><div class="card-title" style="margin:0">Payment</div>${p ? badge(p.status) : ""}</div>
          ${p ? `<table style="margin-top:1rem"><tbody>
            <tr><th>Amount</th><td>${esc(fmtMoney(p.amount))}</td></tr>
            <tr><th>Method</th><td>${esc(label(p.method))}</td></tr>
            ${p.paidAt ? `<tr><th>Paid on</th><td>${esc(fmtDateTime(p.paidAt))}</td></tr>` : ""}
            ${p.note ? `<tr><th>Note</th><td>${esc(p.note)}</td></tr>` : ""}
          </tbody></table>` : ""}
          <p class="muted small" style="margin-top:1rem">Pay in cash at the reception desk before kick-off, or transfer to our bank account and report the transfer reference below. Staff verify every payment - no online card payments are processed.</p>
          ${p && p.status === "UNPAID" && ["PENDING", "CONFIRMED"].includes(b.status)
              ? `<button class="btn btn-outline btn-sm" id="report-payment">I paid by bank transfer</button>` : ""}
        </div>
      </div>
      <div class="card" style="margin-top:1.25rem">
        <div class="card-title">Cancellation</div>
        ${b.cancellable
            ? `<p>You can cancel free of charge until <strong>${esc(fmtDateTime(b.cancellationDeadline))}</strong>.</p>
               <button class="btn btn-danger" id="cancel-booking">Cancel this booking</button>`
            : ["PENDING", "CONFIRMED"].includes(b.status)
                ? `<p class="muted">The online cancellation deadline (${esc(fmtDateTime(b.cancellationDeadline))}) has passed. Please contact the facility.</p>`
                : `<p class="muted">This booking is ${esc(label(b.status).toLowerCase())} and can no longer be cancelled.</p>`}
      </div>`;

    const cancelBtn = document.getElementById("cancel-booking");
    if (cancelBtn) cancelBtn.addEventListener("click", () => cancel(b));
    const payBtn = document.getElementById("report-payment");
    if (payBtn) payBtn.addEventListener("click", () => reportPayment(b));
}

async function cancel(b) {
    const result = await modal({
        title: "Cancel booking?",
        confirmText: "Yes, cancel booking",
        danger: true,
        content: `<p>You are about to cancel <strong class="ref">${esc(b.reference)}</strong> at ${esc(b.pitchName)} on ${esc(fmtDateTime(b.startTime))}.</p>
          <div class="field"><label for="reason">Reason (optional)</label><textarea id="reason" name="reason" maxlength="500"></textarea></div>`,
        onConfirm: (v) => api(`/api/bookings/${encodeURIComponent(b.reference)}/cancel`, { method: "POST", body: { reason: v.reason } }),
    });
    if (result) {
        toast("Booking cancelled");
        history.replaceState(null, "", `?ref=${encodeURIComponent(b.reference)}`);
        render(result);
        refreshUnread();
    }
}

async function reportPayment(b) {
    const result = await modal({
        title: "Report a bank transfer",
        confirmText: "Submit for verification",
        content: `<p class="muted">Enter the transfer reference from your bank. Staff will verify it and mark your booking as paid.</p>
          <div class="field"><label for="note">Transfer reference</label><input id="note" name="note" maxlength="300" required></div>`,
        onConfirm: (v) => api(`/api/bookings/${encodeURIComponent(b.reference)}/payment`, { method: "POST", body: { note: v.note } }),
    });
    if (result) {
        toast("Payment submitted for verification");
        load();
    }
}
