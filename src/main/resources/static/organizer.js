let me;

async function loadEvents() {
    const events = await api("GET", "/api/events");
    let rows = "";
    for (const e of events) {
        if (e.organizerId !== me.id) {
            continue;
        }
        let buttons = "";
        if (e.status === "ON_SALE") {
            buttons = "<button class='light' onclick='changePrices(" + e.id + ")'>Prices</button> "
                + "<button class='light' onclick='completeEvent(" + e.id + ")'>Complete</button> "
                + "<button class='danger' onclick='cancelEvent(" + e.id + ")'>Cancel</button>";
        }
        rows += "<tr><td>" + e.code + "</td><td>" + esc(e.title) + "</td><td>" + dateTime(e.startsAt) + "</td>"
            + "<td>" + e.status + "</td><td>" + e.ticketsSold + "</td><td>" + e.seatsLeft + "</td>"
            + "<td>" + e.standingLeft + "</td><td>" + money(e.seatPrice) + "</td><td>" + money(e.standingPrice) + "</td>"
            + "<td class='actions'>" + buttons + "</td></tr>";
    }
    if (rows === "") {
        rows = "<tr><td colspan='10' class='hint'>You have no events yet</td></tr>";
    }
    document.getElementById("events").innerHTML = rows;
}

async function changePrices(id) {
    const seatPrice = prompt("New seat price in EUR");
    if (seatPrice === null) {
        return;
    }
    const standingPrice = prompt("New standing price in EUR");
    if (standingPrice === null) {
        return;
    }
    try {
        await api("PUT", "/api/events/" + id + "/prices", { seatPrice: seatPrice, standingPrice: standingPrice });
        showInfo("Prices changed");
    } catch (e) {
        showError(e.message);
    }
    await loadEvents();
}

async function completeEvent(id) {
    try {
        const event = await api("POST", "/api/events/" + id + "/complete");
        showInfo(event.code + " is completed, the admin can pay you now");
    } catch (e) {
        showError(e.message);
    }
    await loadEvents();
}

async function cancelEvent(id) {
    if (!confirm("Cancel this event? Every ticket will be refunded.")) {
        return;
    }
    try {
        const event = await api("POST", "/api/events/" + id + "/cancel");
        showInfo(event.code + " is cancelled and the tickets are refunded");
    } catch (e) {
        showError(e.message);
    }
    await loadEvents();
}

document.getElementById("create-form").addEventListener("submit", async function (event) {
    event.preventDefault();
    try {
        const created = await api("POST", "/api/events", {
            title: document.getElementById("title").value,
            venue: document.getElementById("venue").value,
            startsAt: document.getElementById("startsAt").value,
            seatPrice: document.getElementById("seatPrice").value,
            standingPrice: document.getElementById("standingPrice").value,
            standingCapacity: Number(document.getElementById("standingCapacity").value),
            rows: Number(document.getElementById("rows").value),
            seatsPerRow: Number(document.getElementById("seatsPerRow").value)
        });
        showInfo(created.code + " created with " + created.seatsLeft + " seats");
        document.getElementById("create-form").reset();
    } catch (e) {
        showError(e.message);
    }
    await loadEvents();
});

async function start() {
    me = await checkRole("ORGANIZER");
    await loadEvents();
}

start();
