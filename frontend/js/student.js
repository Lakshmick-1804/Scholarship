// Eligibility, saved, deadlines and student dashboard.
const list = $("#list");

function deadlineTable(items) {
  if (!items.length) return "<p>Nothing to show yet.</p>";
  return `<table><tr><th>Scholarship</th><th>Deadline</th><th>Status</th><th>Saved</th><th>Apply</th></tr>` +
    items.map((s) => `<tr>
      <td><a href="scholarship-details.html?id=${s.id}">${esc(s.name)}</a></td>
      <td>${niceDate(s.deadline)}</td><td>${deadlineBadge(s)}</td><td>${s.saved ? "★ Saved" : "—"}</td>
      <td><a href="${safeUrl(s.applicationUrl)}" target="_blank" rel="noopener">Official page</a></td></tr>`).join("") + "</table>";
}

function setUpEligibility(user) {
  const form = $("#form");
  $("#course").innerHTML = '<option value="">Choose…</option>' + COURSES.map((c) => `<option>${esc(c)}</option>`).join("");
  populateStates($("#domicileState"), "Any / prefer not to say");
  api("/api/student/profile").then((p) => {
    if (!p) return;
    Object.entries(p).forEach(([k, v]) => {
      const el = form.elements.namedItem(k);
      if (!el) return;
      if (el.type === "checkbox") el.checked = Boolean(v);
      else el.value = v ?? "";
    });
  }).catch(() => {});
  onSubmit(form, async () => {
    const data = Object.fromEntries(new FormData(form));
    ["yearOfStudy", "class12Pct", "class12Year", "familyIncome"].forEach((k) => { data[k] = data[k] === "" ? null : Number(data[k]); });
    data.indianCitizen = form.elements.indianCitizen.checked;
    data.regularFulltime = form.elements.regularFulltime.checked;
    if ($("#saveProfile")?.checked) await api("/api/student/profile", "PUT", data);
    const results = await api("/api/eligibility/check", "POST", data);
    const groups = [["ELIGIBLE", "Eligible", "ok"], ["CHECK_MANUALLY", "Check manually", "warn"], ["NOT_ELIGIBLE", "Not eligible", "bad"]];
    list.innerHTML = groups.map(([key, title, tone]) => {
      const items = results.filter((r) => r.status === key);
      return `<h2>${title} (${items.length})</h2><div class="grid">` + items.map((r) =>
        card(r.scholarship, user, `<p><span class="badge ${tone}">${title}</span></p>`
          + (r.reasons.length ? `<ul>${r.reasons.map((x) => `<li>${esc(x)}</li>`).join("")}</ul>` : ""))).join("") + "</div>";
    }).join("");
  });
}

(async () => {
  const user = await requireRole("STUDENT");
  if (page === "eligibility") setUpEligibility(user);
  if (page === "profile") {
    $("#profileName").textContent = user.fullName;
    $("#profileEmail").textContent = user.email;
    const form = $("#form");
    $("#course").innerHTML = '<option value="">Choose…</option>' + COURSES.map((c) => `<option>${esc(c)}</option>`).join("");
    populateStates($("#domicileState"), "Any / prefer not to say");
    let hasExistingProfile = false;
    const submitBtn = form.querySelector("button");
    submitBtn.textContent = "Save Profile";
    api("/api/student/profile").then((p) => {
      if (!p) return;
      hasExistingProfile = true;
      submitBtn.textContent = "Update Profile";
      Object.entries(p).forEach(([k, v]) => {
        const el = form.elements.namedItem(k);
        if (!el) return;
        if (el.type === "checkbox") el.checked = Boolean(v);
        else el.value = v ?? "";
      });
    }).catch(() => {});
    onSubmit(form, async () => {
      const data = Object.fromEntries(new FormData(form));
      ["yearOfStudy", "class12Pct", "class12Year", "familyIncome"].forEach((k) => { data[k] = data[k] === "" ? null : Number(data[k]); });
      data.indianCitizen = form.elements.indianCitizen.checked;
      data.regularFulltime = form.elements.regularFulltime.checked;
      await api("/api/student/profile", "PUT", data);
      showMessage(hasExistingProfile ? "Profile updated successfully" : "Profile saved successfully", "ok");
      hasExistingProfile = true;
      submitBtn.textContent = "Update Profile";
    });
  }
  if (page === "saved") load(list, async () => {
    const items = await api("/api/saved");
    list.innerHTML = items.length ? items.map((s) => card(s, user,
      `<p><a href="${safeUrl(s.applicationUrl)}" target="_blank" rel="noopener">Official application page</a></p>`)).join("")
      : '<p>You have not saved anything yet. <a href="scholarships.html">Browse scholarships</a>.</p>';
  });
  if (page === "deadlines") load(list, async () => { list.innerHTML = deadlineTable(await api("/api/deadlines")); });
  if (page === "student-dashboard") load(list, async () => {
    const d = await api("/api/student/dashboard");
    $("#hello").textContent = "Hello, " + user.fullName;
    $("#stats").innerHTML = [
      ["Total scholarships", d.totalScholarships, "scholarships.html"],
      ["Saved", d.savedCount, "saved.html"],
      ["Matching your profile", d.hasProfile ? d.matchingCount : "Not set", d.hasProfile ? "eligibility.html" : "profile.html"],
      ["Closing within 30 days", d.closingSoon, "deadlines.html"],
      ["Reminders sent", d.remindersSent, "deadlines.html"],
      ["Scholarships received", d.awardsCount ?? 0, "#awards"],
      ["Total amount received", money(d.totalAmountReceived ?? 0), "#awards"]
    ].map(([label, n, href]) => `<a class="card" href="${href}" style="text-decoration:none;color:inherit"><div class="stat">${esc(n)}</div>${label}</a>`).join("");
    $("#awards").innerHTML = (d.receivedAwards && d.receivedAwards.length)
      ? `<table><tr><th>Scholarship</th><th>Amount Received</th><th>Date</th></tr>` +
        d.receivedAwards.map((a) => `<tr><td>${esc(a.scholarshipName)}</td><td>${money(a.amountReceived)}</td><td>${niceDate(a.receivedDate)}</td></tr>`).join("") + "</table>"
      : '<p class="muted" style="padding:12px">No scholarship awards recorded yet.</p>';
    list.innerHTML = deadlineTable(d.upcomingSaved);
  });
})();
