import { api, formValues, param, renderNav, session, setLoading, showFieldErrors } from "./core.js";

renderNav(document.body.dataset.page);

function destination(user) {
    const next = param("next");
    // Only allow same-site relative redirects.
    if (next && next.startsWith("/") && !next.startsWith("//")) {
        if (next.startsWith("/admin") && user.role === "CUSTOMER") return "/account.html";
        return next;
    }
    return user.role === "CUSTOMER" ? "/account.html" : "/admin/index.html";
}

if (session.user && session.token) {
    location.replace(destination(session.user));
}

const loginForm = document.getElementById("login-form");
if (loginForm) {
    if (param("expired")) {
        const info = document.getElementById("login-info");
        info.textContent = "Your session has expired. Please log in again.";
        info.classList.remove("hidden");
    }
    document.querySelectorAll("[data-demo]").forEach((b) => b.addEventListener("click", () => {
        const [email, password] = b.dataset.demo.split("|");
        loginForm.email.value = email;
        loginForm.password.value = password;
    }));
    loginForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        const values = formValues(loginForm);
        const errors = {};
        if (!values.email) errors.email = "Email is required";
        if (!values.password) errors.password = "Password is required";
        showFieldErrors(loginForm, errors);
        if (Object.keys(errors).length) return;
        const btn = loginForm.querySelector("button[type=submit]");
        const box = document.getElementById("login-error");
        box.classList.add("hidden");
        setLoading(btn, true);
        try {
            const res = await api("/api/auth/login", { method: "POST", body: { email: values.email, password: loginForm.password.value } });
            session.set(res.token, res.user);
            location.href = destination(res.user);
        } catch (err) {
            setLoading(btn, false);
            box.textContent = err.message;
            box.classList.remove("hidden");
        }
    });
}

const registerForm = document.getElementById("register-form");
if (registerForm) {
    registerForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        const v = formValues(registerForm);
        const errors = {};
        if (!v.fullName) errors.fullName = "Full name is required";
        if (!v.email) errors.email = "Email is required";
        if (!v.phone) errors.phone = "Phone number is required";
        if (!registerForm.password.value) errors.password = "Password is required";
        if (registerForm.password.value !== registerForm.confirmPassword.value) errors.confirmPassword = "Password confirmation does not match";
        showFieldErrors(registerForm, errors);
        if (Object.keys(errors).length) return;
        const btn = registerForm.querySelector("button[type=submit]");
        const box = document.getElementById("register-error");
        box.classList.add("hidden");
        setLoading(btn, true);
        try {
            const res = await api("/api/auth/register", {
                method: "POST",
                body: { fullName: v.fullName, email: v.email, phone: v.phone, password: registerForm.password.value, confirmPassword: registerForm.confirmPassword.value },
            });
            session.set(res.token, res.user);
            location.href = destination(res.user);
        } catch (err) {
            setLoading(btn, false);
            box.textContent = err.message;
            box.classList.remove("hidden");
            showFieldErrors(registerForm, err.fieldErrors);
        }
    });
}
