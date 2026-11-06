import { api, emptyHtml, fmtMoney, loadingHtml, pitchCard, renderFooter, renderNav, session, todayIso } from "./core.js";

renderNav("home");
renderFooter();

if (session.user) document.getElementById("hero-signup").classList.add("hidden");
document.getElementById("qs-date").value = todayIso();
document.getElementById("qs-date").min = todayIso();

document.getElementById("quick-search").addEventListener("submit", (e) => {
    e.preventDefault();
    const params = new URLSearchParams();
    new FormData(e.target).forEach((v, k) => { if (v) params.set(k, v); });
    location.href = `/pitches.html?${params}`;
});

const featured = document.getElementById("featured");
featured.innerHTML = loadingHtml("Loading pitches...");

Promise.all([api("/api/pitches"), api("/api/public/info")])
    .then(([pitches, info]) => {
        document.getElementById("stat-pitches").textContent = pitches.length;
        const min = pitches.reduce((m, p) => Math.min(m, Number(p.hourlyPrice)), Infinity);
        document.getElementById("stat-from").textContent = Number.isFinite(min) ? fmtMoney(min, info.policy.currency) : "–";
        document.getElementById("cancel-policy").textContent =
            `Free cancellation up to ${info.policy.cancellationDeadlineHours} hours before kick-off.`;
        featured.innerHTML = pitches.length
            ? pitches.slice(0, 3).map((p) => pitchCard(p)).join("")
            : emptyHtml("No pitches yet", "Please check back soon.");
    })
    .catch((err) => { featured.innerHTML = `<div class="alert error">${err.message}</div>`; });
