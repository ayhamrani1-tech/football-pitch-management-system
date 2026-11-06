import {
    FACILITY_ICONS, addDays, api, esc, fmtDate, fmtDuration, fmtMoney, fmtTime, label, modal, param,
    renderFooter, renderNav, session, setLoading, toastError, todayIso,
} from "./core.js";

renderNav("pitches");
renderFooter();

const pitchId = param("id");
const state = { pitch: null, policy: null, slots: [], start: null, duration: null, quote: null };
const el = (id) => document.getElementById(id);

if (!pitchId) {
    el("detail-head").innerHTML = `<div class="alert error">No pitch selected. <a href="/pitches.html">Browse pitches</a></div>`;
} else {
    init();
}

async function init() {
    try {
        const pitch = await api(`/api/pitches/${encodeURIComponent(pitchId)}`);
        state.pitch = pitch;
        state.policy = pitch.policy;
        renderDetails(pitch);
        const dateInput = el("b-date");
        dateInput.min = todayIso();
        dateInput.max = addDays(todayIso(), pitch.policy.maxAdvanceDays);
        const requested = param("date");
        dateInput.value = requested && requested >= dateInput.min ? requested : todayIso();
        dateInput.addEventListener("change", loadSlots);
        el("b-duration").addEventListener("change", () => { state.duration = Number(el("b-duration").value); highlight(); loadQuote(); });
        el("b-confirm").addEventListener("click", confirmBooking);
        el("detail-body").classList.remove("hidden");
        loadSlots();
    } catch (err) {
        el("detail-head").innerHTML = `<h1>Pitch not available</h1><p>${esc(err.message)}</p><a class="btn btn-gold" href="/pitches.html">Browse pitches</a>`;
    }
}

function renderDetails(p) {
    document.title = `${p.name} · Golden Goal`;
    const images = p.images.length ? p.images : [{ url: "/images/pitch-placeholder.svg", caption: p.name }];
    el("detail-head").innerHTML = `
      <div class="row between" style="margin-bottom:1.25rem">
        <div>
          <a href="/pitches.html" style="color:#a7c7b4" class="small">← All pitches</a>
          <h1 style="margin:.4rem 0 .3rem">${esc(p.name)}</h1>
          <div style="color:#cfe6d8">📍 ${esc(p.location)}</div>
        </div>
        <div style="text-align:right"><div style="font-family:var(--font-display);font-size:2rem;font-weight:800;color:var(--gold-500)">${esc(fmtMoney(p.hourlyPrice, p.policy.currency))}</div><div style="color:#a7c7b4" class="small">per hour (standard rate)</div></div>
      </div>
      <div class="gallery">
        <div class="main"><img id="g-main" src="${esc(images[0].url)}" alt="${esc(images[0].caption || p.name)}"></div>
        <div class="thumbs">${images.map((img, i) => `
          <button type="button" data-img="${esc(img.url)}" data-caption="${esc(img.caption || p.name)}" class="${i === 0 ? "active" : ""}" aria-label="Show image ${i + 1}">
            <img src="${esc(img.url)}" alt="${esc(img.caption || p.name)}" loading="lazy"></button>`).join("")}
        </div>
      </div>`;
    el("detail-head").querySelectorAll("[data-img]").forEach((b) => b.addEventListener("click", () => {
        el("g-main").src = b.dataset.img;
        el("g-main").alt = b.dataset.caption;
        el("detail-head").querySelectorAll("[data-img]").forEach((x) => x.classList.toggle("active", x === b));
    }));

    el("p-description").textContent = p.description;
    el("p-chips").innerHTML = [
        `<span class="chip green">${esc(p.sizeLabel)}</span>`,
        `<span class="chip">${esc(label(p.surface))}</span>`,
        `<span class="chip">👥 Up to ${esc(p.capacity)} players</span>`,
        `<span class="chip">🕒 ${esc(fmtTime(p.openTime))}–${esc(fmtTime(p.closeTime))}</span>`,
    ].join("");
    el("p-facilities").innerHTML = p.facilities.length
        ? p.facilities.map((f) => `<li>${FACILITY_ICONS[f] || "✔"} ${esc(label(f))}</li>`).join("")
        : `<li class="muted">No extra facilities listed</li>`;
    el("p-price").textContent = fmtMoney(p.hourlyPrice, p.policy.currency);
    el("p-rules").innerHTML = p.pricingRules.length ? `<div class="table-wrap"><table><thead><tr><th>Rule</th><th>When</th><th>Change</th></tr></thead><tbody>
        ${p.pricingRules.map((r) => `<tr><td>${esc(r.name)}<div class="muted small">${esc(label(r.type))}</div></td>
          <td class="small">${esc(ruleWhen(r))}</td>
          <td><strong style="color:${Number(r.percentChange) < 0 ? "var(--green-600)" : "var(--amber-600)"}">${Number(r.percentChange) > 0 ? "+" : ""}${esc(Number(r.percentChange))}%</strong></td></tr>`).join("")}
        </tbody></table></div>` : `<p class="muted">No special pricing rules currently apply.</p>`;
    el("p-schedule").innerHTML = p.weeklySchedule.map((d) => `<tr><td>${esc(label(d.day))}</td>
        <td>${d.open ? `${esc(fmtTime(d.openTime))} – ${esc(fmtTime(d.closeTime))}` : `<span class="badge CANCELLED">Closed</span>`}</td></tr>`).join("");
    const pol = p.policy;
    el("p-policy").innerHTML = [
        `Bookings start on the hour or half hour, in steps of ${pol.slotIntervalMinutes} minutes.`,
        `Minimum duration ${fmtDuration(pol.minDurationMinutes)}, maximum ${fmtDuration(pol.maxDurationMinutes)}.`,
        `Book up to ${pol.maxAdvanceDays} days in advance, and at least ${pol.minLeadMinutes} minutes before kick-off.`,
        pol.autoConfirm ? "Bookings are confirmed instantly." : "New bookings are reviewed and confirmed by our staff - you will be notified.",
        `Free cancellation up to ${pol.cancellationDeadlineHours} hours before the start time. Later cancellations must be arranged with the facility.`,
        "Payment is made at the facility (cash) or by bank transfer verified by our staff. No online card payments are taken.",
    ].map((t) => `<li style="margin-bottom:.35rem">${esc(t)}</li>`).join("");
}

function ruleWhen(r) {
    const parts = [];
    if (r.days && r.days.length) parts.push(r.days.map((d) => label(d).slice(0, 3)).join(", "));
    if (r.startTime) parts.push(`${fmtTime(r.startTime)}–${fmtTime(r.endTime)}`);
    if (r.validFrom || r.validTo) parts.push(`${r.validFrom ? fmtDate(r.validFrom) : "…"} to ${r.validTo ? fmtDate(r.validTo) : "…"}`);
    return parts.join(" · ") || "Always";
}

async function loadSlots() {
    state.start = null; state.duration = null; state.quote = null;
    resetSelection();
    const date = el("b-date").value;
    const box = el("slots");
    if (!date) { box.innerHTML = ""; return; }
    box.innerHTML = `<div class="loading"><span class="spinner"></span></div>`;
    try {
        const av = await api(`/api/pitches/${encodeURIComponent(pitchId)}/availability?date=${date}`);
        state.slots = av.slots;
        if (!av.open) {
            box.innerHTML = `<div class="alert warn">${esc(av.message || "Closed on this day")}</div>`;
            el("slot-summary").textContent = "";
            return;
        }
        const free = av.slots.filter((s) => s.status === "AVAILABLE").length;
        el("slot-summary").textContent = `${free} of ${av.slots.length} free`;
        box.innerHTML = `<div class="slot-grid">${av.slots.map((s, i) => `
            <button type="button" class="slot ${s.status}" data-index="${i}" ${s.status !== "AVAILABLE" ? "disabled" : ""}
              title="${esc(s.reason || label(s.status))}">${esc(fmtTime(s.start))}<small>${esc(Number(s.hourlyRate).toFixed(0))}/h</small></button>`).join("")}</div>
            ${av.message ? `<div class="alert info" style="margin-top:.75rem">${esc(av.message)}</div>` : ""}`;
        box.querySelectorAll(".slot").forEach((b) => b.addEventListener("click", () => selectStart(Number(b.dataset.index))));
    } catch (err) {
        box.innerHTML = `<div class="alert error">${esc(err.message)}</div>`;
    }
}

function resetSelection() {
    const sel = el("b-duration");
    sel.innerHTML = `<option>Select a start time first</option>`;
    sel.disabled = true;
    el("quote").classList.add("hidden");
    el("b-confirm").disabled = true;
    el("b-error").classList.add("hidden");
}

function selectStart(index) {
    const pol = state.policy;
    const step = pol.slotIntervalMinutes;
    state.start = index;
    // Durations are allowed while every covered slot is free.
    const options = [];
    for (let d = pol.minDurationMinutes; d <= pol.maxDurationMinutes; d += step) {
        const needed = d / step;
        const covered = state.slots.slice(index, index + needed);
        if (covered.length < needed || covered.some((s) => s.status !== "AVAILABLE")) break;
        options.push(d);
    }
    const sel = el("b-duration");
    if (!options.length) {
        sel.innerHTML = `<option>Not enough free time after this slot</option>`;
        sel.disabled = true;
        state.duration = null;
        el("quote").classList.add("hidden");
        el("b-confirm").disabled = true;
    } else {
        sel.innerHTML = options.map((d) => `<option value="${d}">${fmtDuration(d)}</option>`).join("");
        sel.disabled = false;
        state.duration = options[0];
        loadQuote();
    }
    highlight();
}

function highlight() {
    const step = state.policy.slotIntervalMinutes;
    const span = state.duration ? state.duration / step : 1;
    document.querySelectorAll(".slot").forEach((b) => {
        const i = Number(b.dataset.index);
        b.classList.toggle("selected", i === state.start);
        b.classList.toggle("in-range", state.start != null && i > state.start && i < state.start + span);
    });
}

async function loadQuote() {
    const box = el("quote");
    const confirmBtn = el("b-confirm");
    if (state.start == null || !state.duration) return;
    const slot = state.slots[state.start];
    box.classList.remove("hidden");
    box.innerHTML = `<div class="loading" style="padding:1rem"><span class="spinner"></span></div>`;
    try {
        const q = await api(`/api/pitches/${encodeURIComponent(pitchId)}/quote?date=${el("b-date").value}&startTime=${fmtTime(slot.start)}&duration=${state.duration}`);
        state.quote = q;
        const cur = q.currency;
        box.innerHTML = `
          <div class="line"><span>${esc(fmtDate(q.start))}</span><span>${esc(fmtTime(q.start))} – ${esc(fmtTime(q.end))}</span></div>
          <div class="line"><span>Base (${esc(fmtDuration(q.durationMinutes))} × ${esc(fmtMoney(q.baseHourlyPrice, cur))}/h)</span><span>${esc(fmtMoney(q.baseAmount, cur))}</span></div>
          ${Number(q.adjustmentAmount) !== 0 ? `<div class="line"><span>Adjustments${q.appliedRules.length ? ` (${esc(q.appliedRules.join(", "))})` : ""}</span><span>${Number(q.adjustmentAmount) > 0 ? "+" : ""}${esc(fmtMoney(q.adjustmentAmount, cur))}</span></div>` : ""}
          <div class="line" style="border-top:1px solid var(--slate-200);margin-top:.4rem;padding-top:.6rem;align-items:center"><span>Total to pay at facility</span><span class="total">${esc(fmtMoney(q.totalPrice, cur))}</span></div>
          ${q.available ? "" : `<div class="alert error" style="margin:.6rem 0 0">${esc(q.message)}</div>`}`;
        confirmBtn.disabled = !q.available;
    } catch (err) {
        box.innerHTML = `<div class="alert error" style="margin:0">${esc(err.message)}</div>`;
        confirmBtn.disabled = true;
    }
}

async function confirmBooking() {
    const user = session.user;
    if (!user) {
        location.href = `/login.html?next=${encodeURIComponent(`/pitch.html?id=${pitchId}&date=${el("b-date").value}`)}`;
        return;
    }
    if (user.role !== "CUSTOMER") {
        toastError(new Error("Staff accounts cannot make customer reservations. Log in with a customer account."));
        return;
    }
    const q = state.quote;
    if (!q) return;
    const notes = el("b-notes").value.trim();
    const ok = await modal({
        title: "Confirm your reservation",
        confirmText: "Confirm & book",
        content: `
          <div class="price-box">
            <div class="line"><span>Pitch</span><strong>${esc(state.pitch.name)}</strong></div>
            <div class="line"><span>Date</span><strong>${esc(fmtDate(q.start))}</strong></div>
            <div class="line"><span>Time</span><strong>${esc(fmtTime(q.start))} – ${esc(fmtTime(q.end))} (${esc(fmtDuration(q.durationMinutes))})</strong></div>
            <div class="line"><span>Total</span><strong class="total">${esc(fmtMoney(q.totalPrice, q.currency))}</strong></div>
          </div>
          <p class="muted small" style="margin-top:1rem">Free cancellation until ${esc(state.policy.cancellationDeadlineHours)} hours before kick-off. Payment is taken at the facility.</p>`,
    });
    if (!ok) return;
    const btn = el("b-confirm");
    const errBox = el("b-error");
    errBox.classList.add("hidden");
    setLoading(btn, true);
    try {
        const booking = await api("/api/bookings", {
            method: "POST",
            body: { pitchId: Number(pitchId), date: el("b-date").value, startTime: fmtTime(state.slots[state.start].start), durationMinutes: state.duration, notes: notes || null },
        });
        location.href = `/booking.html?ref=${encodeURIComponent(booking.reference)}&new=1`;
    } catch (err) {
        setLoading(btn, false);
        errBox.textContent = err.message;
        errBox.classList.remove("hidden");
        if (err.status === 409) loadSlots();
    }
}
