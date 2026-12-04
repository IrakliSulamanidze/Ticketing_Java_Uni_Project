async function loadEvents() {
    const events = await api("GET", "/api/events");
    let rows = "";
    for (const e of events) {
        if (e.status !== "ON_SALE") {
            continue;
        }
        rows += "<tr><td>" + esc(e.title) + "</td><td>" + esc(e.venue) + "</td><td>" + dateTime(e.startsAt) + "</td>"
            + "<td>" + money(e.seatPrice) + "</td><td>" + money(e.standingPrice) + "</td>"
            + "<td>" + e.seatsLeft + "</td><td>" + e.standingLeft + "</td></tr>";
    }
    document.getElementById("events").innerHTML = rows;
}

// after login every role goes to its own page
async function signIn(email, password) {
    saveLogin(email, password);
    try {
        const me = await api("GET", "/api/me");
        window.location.href = me.role.toLowerCase() + ".html";
    } catch (e) {
        sessionStorage.removeItem("auth");
        showError(e.message);
    }
}

document.getElementById("login-form").addEventListener("submit", function (event) {
    event.preventDefault();
    signIn(document.getElementById("login-email").value, document.getElementById("login-password").value);
});

document.getElementById("register-form").addEventListener("submit", async function (event) {
    event.preventDefault();
    const email = document.getElementById("reg-email").value;
    const password = document.getElementById("reg-password").value;
    try {
        await api("POST", "/api/register", {
            name: document.getElementById("reg-name").value,
            email: email,
            password: password
        });
        signIn(email, password);
    } catch (e) {
        showError(e.message);
    }
});

loadEvents();
