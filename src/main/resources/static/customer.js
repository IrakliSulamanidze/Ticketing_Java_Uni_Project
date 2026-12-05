let selected = [];

async function loadEvents() {
    const events = await api("GET", "/api/events");
    let options = "";
    for (const e of events) {
        if (e.status === "ON_SALE") {
            options += "<option value='" + e.id + "'>" + esc(e.title) + ", " + dateTime(e.startsAt) + "</option>";
        }
    }
    document.getElementById("event-select").innerHTML = options;
    await loadSeats();
}

function eventId() {
    return document.getElementById("event-select").value;
}

async function loadSeats() {
    selected = [];
    const events = await api("GET", "/api/events");
    for (const e of events) {
        if (String(e.id) === eventId()) {
            document.getElementById("event-info").textContent = e.venue + ", seat " + money(e.seatPrice)
                + ", standing " + money(e.standingPrice) + ", " + e.standingLeft + " standing places left";
        }
    }

    const seats = await api("GET", "/api/events/" + eventId() + "/seats");
    let html = "";
    let row = "";
    for (const seat of seats) {
        if (seat.row !== row) {
            if (row !== "") {
                html += "</div>";
            }
            row = seat.row;
            html += "<div class='seat-row'><span class='row-name'>" + row + "</span>";
        }
        // the seats are only greyed out when the page loads, so a seat can still be taken by someone else in between
        let disabled = "";
        if (seat.status !== "AVAILABLE") {
            disabled = " disabled";
        }
        html += "<button class='seat " + seat.status + "' id='seat-" + seat.id + "' onclick='pickSeat(" + seat.id + ")'"
            + disabled + ">" + seat.number + "</button>";
    }
    html += "</div>";
    document.getElementById("seat-map").innerHTML = html;
}

function pickSeat(id) {
    const button = document.getElementById("seat-" + id);
    if (selected.includes(id)) {
        selected.splice(selected.indexOf(id), 1);
        button.classList.remove("selected");
    } else {
        selected.push(id);
        button.classList.add("selected");
    }
}

async function holdSeats() {
    if (selected.length === 0) {
        showError("Pick at least one seat first");
        return;
    }
    try {
        const holds = await api("POST", "/api/holds", { eventId: Number(eventId()), seatIds: selected });
        showInfo(holds.length + " seats held until " + time(holds[0].expiresAt));
    } catch (e) {
        showError(e.message);
    }
    await loadSeats();
    await loadHolds();
}

async function loadHolds() {
    const holds = await api("GET", "/api/holds");
    let rows = "";
    for (const h of holds) {
        if (String(h.eventId) !== eventId()) {
            continue;
        }
        rows += "<tr><td>" + h.seat + "</td><td>" + time(h.expiresAt) + "</td>"
            + "<td><button class='light' onclick='releaseHold(" + h.id + ")'>Release</button></td></tr>";
    }
    if (rows === "") {
        rows = "<tr><td colspan='3' class='hint'>No seats held for this event</td></tr>";
    }
    document.getElementById("holds").innerHTML = rows;
}

async function releaseHold(id) {
    try {
        await api("DELETE", "/api/holds/" + id);
        showInfo("Seat released");
    } catch (e) {
        showError(e.message);
    }
    await loadSeats();
    await loadHolds();
}

async function pay() {
    // so a double click does not buy the standing tickets twice
    const button = document.getElementById("pay-button");
    button.disabled = true;
    try {
        const order = await api("POST", "/api/orders", {
            eventId: Number(eventId()),
            standingCount: Number(document.getElementById("standing").value)
        });
        showInfo("Paid! Order " + order.code + ", " + order.tickets.length + " tickets, total " + money(order.total));
        document.getElementById("standing").value = 0;
    } catch (e) {
        showError(e.message);
    }
    button.disabled = false;
    await loadSeats();
    await loadHolds();
    await loadTickets();
}

async function loadTickets() {
    const orders = await api("GET", "/api/orders");
    let rows = "";
    for (const o of orders) {
        for (const t of o.tickets) {
            let button = "";
            // no cancel button once the event has started
            if (t.status === "VALID" && new Date(o.eventStartsAt) > new Date()) {
                button = "<button class='danger' onclick='cancelTicket(" + t.id + ")'>Cancel</button>";
            }
            rows += "<tr><td>" + o.code + "</td><td>" + esc(o.event) + "</td><td>" + dateTime(o.eventStartsAt) + "</td>"
                + "<td>" + t.code + "</td><td>" + t.place + "</td><td>" + money(t.price) + "</td>"
                + "<td>" + t.status + "</td><td>" + button + "</td></tr>";
        }
    }
    document.getElementById("tickets").innerHTML = rows;
}

async function cancelTicket(id) {
    if (!confirm("Cancel this ticket and get a refund?")) {
        return;
    }
    try {
        const ticket = await api("POST", "/api/tickets/" + id + "/cancel");
        showInfo("Ticket " + ticket.code + " cancelled, " + money(ticket.price) + " will be refunded");
    } catch (e) {
        showError(e.message);
    }
    await loadTickets();
    await loadSeats();
}

document.getElementById("event-select").addEventListener("change", async function () {
    await loadSeats();
    await loadHolds();
});
document.getElementById("hold-button").addEventListener("click", holdSeats);
document.getElementById("refresh-button").addEventListener("click", loadSeats);
document.getElementById("pay-button").addEventListener("click", pay);

async function start() {
    await checkRole("CUSTOMER");
    await loadEvents();
    await loadHolds();
    await loadTickets();
}

start();
