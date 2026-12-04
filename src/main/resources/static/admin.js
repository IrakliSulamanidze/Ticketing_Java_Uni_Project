async function loadEvents() {
    const events = await api("GET", "/api/events");
    let rows = "";
    for (const e of events) {
        if (e.status !== "COMPLETED") {
            continue;
        }
        const s = await api("GET", "/api/admin/events/" + e.id + "/summary");
        let pay = "Paid";
        if (!s.paid) {
            pay = "<select id='type-" + e.id + "'><option value='COMMISSION'>Commission %</option>"
                + "<option value='FIXED_FEE'>Fixed fee EUR</option></select> "
                + "<input id='value-" + e.id + "' type='number' step='0.01' value='10' style='width:70px'> "
                + "<button onclick='pay(this, " + e.id + ")'>Pay</button>";
        }
        rows += "<tr><td>" + e.code + "</td><td>" + esc(e.title) + "</td><td>" + esc(e.organizer) + "</td>"
            + "<td>" + money(s.sales) + "</td><td>" + money(s.refunds) + "</td><td>" + money(s.paidOut) + "</td>"
            + "<td>" + money(s.balance) + "</td><td>" + pay + "</td></tr>";
    }
    if (rows === "") {
        rows = "<tr><td colspan='8' class='hint'>No completed events yet</td></tr>";
    }
    document.getElementById("events").innerHTML = rows;
}

async function pay(button, id) {
    // so a double click does not send two payouts
    button.disabled = true;
    try {
        const payout = await api("POST", "/api/admin/payouts", {
            eventId: id,
            type: document.getElementById("type-" + id).value,
            value: document.getElementById("value-" + id).value
        });
        showInfo("Paid " + money(payout.amount) + " for " + payout.event + " to " + payout.iban + " (" + payout.rule + ")");
    } catch (e) {
        showError(e.message);
    }
    await loadEvents();
    await loadAudit();
}

async function loadAudit() {
    const entries = await api("GET", "/api/admin/audit");
    let rows = "";
    for (const a of entries) {
        rows += "<tr><td>" + dateTime(a.createdAt) + "</td><td>" + esc(a.actor) + "</td><td>" + a.action + "</td>"
            + "<td>" + esc(a.details) + "</td></tr>";
    }
    document.getElementById("audit").innerHTML = rows;
}

async function start() {
    await checkRole("ADMIN");
    await loadEvents();
    await loadAudit();
}

start();
