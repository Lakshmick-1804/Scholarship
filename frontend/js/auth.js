// Register, login, forgot password and reset password.
const form = $("#form");
const values = () => Object.fromEntries(new FormData(form));

if (page === "login") {
  api("/api/auth/providers").then((p) => { $("#google").hidden = !p.google; }).catch(() => {});
  if (location.search.includes("error=google")) showMessage("Google sign-in failed. Use a verified @gmail.com account.");
  if (location.search.includes("registered")) showMessage("Account created. Please log in.", "ok");
}

function clientChecks(data) {
  const errors = {};
  if (page === "register") {
    if (!data.fullName.trim()) errors.fullName = "Enter your full name";
    if (!/^[A-Za-z0-9._%+-]+@gmail\.com$/.test(data.email)) errors.email = "Email must end with @gmail.com";
  }
  if (page === "register" || page === "reset-password") {
    if (data.password.length < 8) errors.password = "Password must be at least 8 characters";
    if (data.password !== data.confirmPassword) errors.confirmPassword = "Passwords do not match";
  }
  if (Object.keys(errors).length) {
    const error = new Error("Please correct the highlighted fields");
    error.fields = errors;
    throw error;
  }
}

onSubmit(form, async () => {
  const data = values();
  clientChecks(data);
  if (page === "register") {
    await api("/api/auth/register", "POST", data);
    location.href = "login.html?registered";
  } else if (page === "login") {
    const user = await api("/api/auth/login", "POST", data);
    location.href = user.role === "ADMIN" ? "admin-dashboard.html" : "student-dashboard.html";
  } else if (page === "forgot-password") {
    const reply = await api("/api/auth/forgot-password", "POST", data);
    showMessage(reply.message, "ok");
  } else {
    const token = location.hash.slice(1) || new URLSearchParams(location.search).get("token") || "";
    const reply = await api("/api/auth/reset-password", "POST", { ...data, token });
    form.reset();
    showMessage(reply.message, "ok");
  }
});
