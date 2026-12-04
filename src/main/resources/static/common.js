// shared by all pages: login, calling the api and showing errors

// we keep the login in the browser tab, so it is gone when the tab is closed
function saveLogin(email, password) {
    sessionStorage.setItem("auth", "Basic " + btoa(email + ":" + password));
}

function signOut() {
    sessionStorage.removeItem("auth");
    window.location.href = "index.html";
}

// calls our REST api and returns the json. if the api sends an error we throw it with its message
async function api(method, url, body) {
    const options = { method: method, headers: {} };
    const auth = sessionStorage.getItem("auth");
    if (auth) {
        options.headers["Authorization"] = auth;
    }
    if (body !== undefined) {
        options.headers["Content-Type"] = "application/json";
        options.body = JSON.stringify(body);
    }
    const response = await fetch(url, options);
    if (response.status === 401) {
        throw new Error("Wrong email or password");
    }
    if (!response.ok) {
        const error = await response.json();
        throw new Error(error.message);
    }
    if (response.status === 204) {
        return null;
    }
    return response.json();
}

// every page except index needs a login with the right role, otherwise we go back to the start
async function checkRole(role) {
    try {
        const me = await api("GET", "/api/me");
        if (me.role !== role) {
            signOut();
        }
        document.getElementById("who").textContent = me.name;
        return me;
    } catch (e) {
        signOut();
    }
}

function showError(message) {
    const box = document.getElementById("message");
    box.textContent = message;
    box.className = "message error";
}

function showInfo(message) {
    const box = document.getElementById("message");
    box.textContent = message;
    box.className = "message info";
}

function money(amount) {
    return Number(amount).toFixed(2) + " EUR";
}

// "2026-12-13T21:00:00" becomes "13/12/2026 21:00"
function dateTime(text) {
    const d = new Date(text);
    return d.toLocaleDateString("en-GB") + " " + time(text);
}

function time(text) {
    const d = new Date(text);
    return String(d.getHours()).padStart(2, "0") + ":" + String(d.getMinutes()).padStart(2, "0");
}

// titles come from users, so we never put them in the page as html
function esc(text) {
    const div = document.createElement("div");
    div.textContent = text;
    return div.innerHTML;
}
