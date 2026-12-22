// Home, listing and details pages.
const list = $("#list");

async function showList(query = "", limit) {
  await load(list, async () => {
    const user = await userPromise;
    let items = await api("/api/scholarships" + query);
    if (limit) items = items.slice(0, limit);
    list.innerHTML = items.length ? items.map((s) => card(s, user)).join("")
      : "<p>No scholarships match.</p>";
  });
}

if (page === "index") {
  api("/api/scholarships/stats").then((st) => {
    $("#home-stats").innerHTML = [
      ["Scholarships in database", st.totalScholarships ?? 0],
      ["Open / upcoming", st.openScholarships ?? 0],
      ["Verified providers", st.totalProviders ?? 0]
    ].map(([label, n]) => `<div class="card"><div class="stat">${esc(n)}</div>${label}</div>`).join("");
  }).catch(() => {});
  const homeForm = $("#home-search-form");
  if (homeForm) {
    homeForm.addEventListener("submit", (e) => {
      e.preventDefault();
      const q = ($("#home-search-input")?.value || "").trim();
      showList(q ? "?q=" + encodeURIComponent(q) : "");
      $("#list")?.scrollIntoView({ behavior: "smooth", block: "start" });
    });
  }
  showList("", 3);
}

if (page === "scholarships") {
  const filters = $("#filters");
  $("#course").insertAdjacentHTML("beforeend", COURSES.map((c) => `<option>${esc(c)}</option>`).join(""));
  let timer;
  const apply = () => {
    const params = new URLSearchParams(new FormData(filters));
    params.set("openOnly", filters.elements.openOnly.checked);
    showList("?" + params);
  };
  filters.addEventListener("input", () => { clearTimeout(timer); timer = setTimeout(apply, 300); });
  filters.addEventListener("submit", (e) => { e.preventDefault(); apply(); });
  showList();
}

if (page === "scholarship-details") {
  load(list, async () => {
    const user = await userPromise;
    const s = await api("/api/scholarships/" + encodeURIComponent(new URLSearchParams(location.search).get("id")));
    const source = s.sourceUrl ? `<a href="${safeUrl(s.sourceUrl)}" target="_blank" rel="noopener">Official source</a>` : "Unavailable";
    const yearRange = s.minYear || s.maxYear
      ? (s.minYear === s.maxYear ? `Year ${s.minYear}` : `Year ${s.minYear ?? "Any"} to ${s.maxYear ?? "Any"}`)
      : "Any";
    list.innerHTML = card(s, user, `
      <p>${esc(s.description)}</p>
      <table>
        <tr><th>Education level</th><td>${esc(s.educationLevel)}</td></tr>
        <tr><th>Year of study</th><td>${esc(yearRange)}</td></tr>
        <tr><th>Allowed courses</th><td>${esc(s.courses.join(", ") || "Any")}</td></tr>
        <tr><th>Minimum Class 12 %</th><td>${s.minClass12Pct != null ? esc(s.minClass12Pct) + "%" : "Not specified"}</td></tr>
        <tr><th>Earliest Class 12 year</th><td>${s.minClass12Year ?? "Not specified"}</td></tr>
        <tr><th>Family income limit</th><td>${s.maxFamilyIncome != null ? money(s.maxFamilyIncome) : "Not specified"}</td></tr>
        <tr><th>Gender / State</th><td>${esc(s.gender || "Any")} · ${esc(s.domicileState || "Any state")}</td></tr>
        <tr><th>Indian citizen / Full-time</th><td>${s.requiresIndianCitizen ? "Indian citizen required" : "Not specified"} · ${s.requiresRegularFulltime ? "Regular full-time required" : "Not specified"}</td></tr>
      </table>
      <p><strong>Other criteria:</strong> ${esc(s.otherCriteria || "None recorded")}</p>
      <p class="muted">${source} · Checked on ${niceDate(s.verifiedOn)}. Always confirm details with the provider.</p>
      <p><a class="btn ghost" href="${safeUrl(s.applicationUrl)}" target="_blank" rel="noopener">Official application page</a></p>`);
  });
}
