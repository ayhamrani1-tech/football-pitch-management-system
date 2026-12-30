import { api, emptyHtml, esc, loadingHtml, pitchCard, renderFooter, renderNav, todayIso } from "./core.js";

renderNav("pitches");
renderFooter();

const form = document.getElementById("filters");
const results = document.getElementById("results");
const count = document.getElementById("result-count");
const errorBox = document.getElementById("filter-error");
form.date.min = todayIso();

// Pre-fill from the query string (e.g. coming from the landing page search).
const initial = new URLSearchParams(location.search);
for (const [k, v] of initial) {
    const el = form.elements[k];
    if (!el) continue;
    if (el.type === "checkbox") el.checked = v === "true"; else el.value = v;
}

function currentParams() {
    const p = new URLSearchParams();
    for (const el of form.elements) {
        if (!el.name) continue;
        if (el.type === "checkbox") { if (el.checked) p.set(el.name, "true"); }
        else if (el.value) p.set(el.name, el.value);
    }
    return p;
}

async function load() {
    const params = currentParams();
    errorBox.classList.add("hidden");
    if (params.get("minPrice") && params.get("maxPrice") && Number(params.get("minPrice")) > Number(params.get("maxPrice"))) {
        errorBox.textContent = "Minimum price cannot exceed maximum price.";
        errorBox.classList.remove("hidden");
        return;
    }
    if (params.get("startTime") && !params.get("date")) {
        errorBox.textContent = "Choose a date when filtering by start time.";
        errorBox.classList.remove("hidden");
        return;
    }
    if (params.get("duration") && !params.get("startTime")) {
        errorBox.textContent = "Choose a start time when filtering by duration.";
        errorBox.classList.remove("hidden");
        return;
    }
    history.replaceState(null, "", `?${params}`);
    results.innerHTML = loadingHtml("Checking availability...");
    try {
        const pitches = await api(`/api/pitches?${params}`);
        count.textContent = `${pitches.length} pitch${pitches.length === 1 ? "" : "es"} found`;
        results.innerHTML = pitches.length
            ? pitches.map((p) => pitchCard(p, { date: params.get("date") })).join("")
            : emptyHtml("No pitches match your filters", "Try another date, time or a wider price range.", "🔍");
    } catch (err) {
        results.innerHTML = `<div class="alert error">${esc(err.message)}</div>`;
        count.textContent = "Pitches";
    }
}

form.addEventListener("submit", (e) => { e.preventDefault(); load(); });
document.getElementById("f-reset").addEventListener("click", () => { form.reset(); load(); });
load();
