// Admin dashboard, scholarship CRUD and analytics.
const list = $("#list");
const NUMBERS = ["amount", "minYear", "maxYear", "minClass12Pct", "minClass12Year", "maxFamilyIncome"];
const FLAGS = ["requiresIndianCitizen", "requiresRegularFulltime", "criteriaComplete"];
const label = (key) => key.replace(/_/g, " ");

function table(rows) {
  if (!rows.length) return '<p class="muted">No rows.</p>';
  const keys = Object.keys(rows[0]);
  return `<div class="table-wrap"><table><tr>${keys.map((k) => `<th>${esc(label(k))}</th>`).join("")}</tr>` +
    rows.map((r) => `<tr>${keys.map((k) => `<td>${esc(r[k] ?? "—")}</td>`).join("")}</tr>`).join("") + "</table></div>";
}

/** Simple CSS bar chart for results shaped as (name, number). */
function bars(rows) {
  if (!rows.length) return "";
  const [name, value] = Object.keys(rows[0]);
  const max = Math.max(1, ...rows.map((r) => Number(r[value])));
  return rows.map((r) => `<div class="bar"><span>${esc(r[name])}</span><span><i style="width:${(Number(r[value]) / max) * 100}%"></i></span><b>${esc(r[value])}</b></div>`).join("");
}

function statCards(reports) {
  const totals = reports.find((r) => r.key === "totals").rows[0];
  return [["Registered students", totals.students], ["Scholarships", totals.scholarships], ["Saved scholarships", totals.saved]]
    .map(([text, n]) => `<div class="card"><div class="stat">${esc(n)}</div>${text}</div>`).join("");
}

function setUpManage() {
  const form = $("#form");
  const fields = form.elements;
  let items = [];
  populateStates($("#domicileState"), "Any state");
  $("#courses").innerHTML = COURSES.filter((c) => c !== "Other")
    .map((c) => `<label class="inline"><input type="checkbox" name="course" value="${esc(c)}"> ${esc(c)}</label>`).join("");

  const clear = () => {
    form.reset();
    fields.namedItem("id").value = "";
    $("#courses").querySelectorAll("[data-extra]").forEach((el) => el.remove());
    $("#formTitle").textContent = "Add scholarship";
    showFieldErrors();
  };

  const refresh = () => load(list, async () => {
    items = await api("/api/admin/scholarships");
    list.innerHTML = items.length ? "<table><tr><th>ID</th><th>Name</th><th>Provider</th><th>Amount</th><th>Deadline</th><th>Actions</th></tr>" +
      items.map((s) => `<tr><td>${s.id}</td><td>${esc(s.name)}</td><td>${esc(s.provider)}</td><td>${money(s.amount)}</td><td>${niceDate(s.deadline)}</td>
        <td><button class="ghost" data-edit="${s.id}">Edit</button> <button class="danger" data-delete="${s.id}">Delete</button></td></tr>`).join("") + "</table>"
      : "<p>No scholarships yet.</p>";
  });

  list.addEventListener("click", async (event) => {
    const { edit, delete: remove } = event.target.dataset;
    const item = items.find((s) => String(s.id) === (edit || remove));
    if (!item) return;
    if (edit) {
      clear();
      Object.entries(item).forEach(([key, value]) => {
        const field = fields.namedItem(key);
        if (!field || key === "courses") return;
        if (field.type === "checkbox") field.checked = value;
        else field.value = value ?? "";
      });
      // Keep any course that was added outside this form.
      item.courses.filter((c) => !COURSES.includes(c)).forEach((c) => $("#courses").insertAdjacentHTML("beforeend",
        `<label class="inline" data-extra><input type="checkbox" name="course" value="${esc(c)}"> ${esc(c)}</label>`));
      $("#courses").querySelectorAll("input").forEach((box) => { box.checked = item.courses.includes(box.value); });
      $("#formTitle").textContent = "Edit scholarship #" + item.id;
      form.scrollIntoView();
    } else if (confirm(`Delete "${item.name}"? Saved entries for it are removed too.`)) {
      try {
        await api("/api/admin/scholarships/" + item.id, "DELETE");
        showMessage("Deleted", "ok");
        clear();
        refresh();
      } catch (e) { showMessage(e.message); }
    }
  });

  $("#cancel").onclick = clear;
  onSubmit(form, async () => {
    const formData = new FormData(form);
    const data = Object.fromEntries(formData);
    const id = data.id;
    delete data.id;
    delete data.course;
    Object.keys(data).forEach((k) => { if (data[k] === "") data[k] = null; });
    NUMBERS.forEach((k) => { if (data[k] != null) data[k] = Number(data[k]); });
    FLAGS.forEach((k) => { data[k] = fields.namedItem(k).checked; });
    data.courses = formData.getAll("course");
    await api("/api/admin/scholarships" + (id ? "/" + id : ""), id ? "PUT" : "POST", data);
    clear();
    showMessage(id ? "Scholarship updated" : "Scholarship added", "ok");
    refresh();
  });
  refresh();
}

(async () => {
  await requireRole("ADMIN");
  if (page === "manage-scholarships") setUpManage();
  if (page === "admin-dashboard") {
    load($("#stats"), async () => { $("#stats").innerHTML = statCards(await api("/api/admin/analytics")); });
    load($("#students"), async () => { $("#students").innerHTML = table(await api("/api/admin/students")); });
    load($("#audit"), async () => {
      const logs = await api("/api/admin/audit-logs");
      const toggle = $("#audit-toggle");
      let showAll = false;
      const render = () => {
        const slice = showAll ? logs : logs.slice(0, 8);
        const rows = slice.map((r) => ({
          activity: `${r.action} (${r.table_name})`,
          user: r.actor_user_id ?? "System",
          record: r.record_id ?? "—",
          when: r.changed_at ? String(r.changed_at).replace("T", " ").slice(0, 19) : "—"
        }));
        $("#audit").innerHTML = table(rows);
        toggle.hidden = logs.length <= 8;
        toggle.textContent = showAll ? "Show latest 8" : `View all (${logs.length})`;
      };
      toggle.onclick = () => { showAll = !showAll; render(); };
      render();
    });
  }
  if (page === "analytics") load(list, async () => {
    const reports = await api("/api/admin/analytics");
    const charted = ["by_provider", "by_level", "most_saved", "save_counts"];
    list.innerHTML = statCards(reports) + reports.filter((r) => r.key !== "totals").map((r) =>
      `<article class="card"><h3>${esc(r.title)}</h3><div class="muted">${esc(r.concepts)}</div>
       ${charted.includes(r.key) ? bars(r.rows) : ""}${table(r.rows)}</article>`).join("");
  });
})();
