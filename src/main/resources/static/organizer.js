let me;
// event titles by id, for the heading of the buyers table
let titles = {};

async function loadEvents() {
    const events = await api("GET", "/api/events");
    let rows = "";
    for (const e of events) {
        if (e.organizerId !== me.id) {
            continue;
        }
        titles[e.id] = e.title;
        let buttons = "<button class='light' onclick='showBuyers(" + e.id + ")'>Buyers</button> ";
        if (e.status === "ON_SALE") {
            buttons += "<button class='light' onclick='changePrices(" + e.id + ")'>Prices</button> "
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
    // the totals can change after a cancel, so the old buyers table is hidden until it is opened again
    document.getElementById("buyers-box").className = "hidden";
}

// who bought tickets for this event and how much they spent at all my events
async function showBuyers(id) {
    try {
        const buyers = await api("GET", "/api/events/" + id + "/buyers");
        let rows = "";
        for (const b of buyers) {
            rows += "<tr><td>" + esc(b.name) + "</td><td>" + esc(b.email) + "</td><td>" + money(b.spentOnEvent) + "</td>"
                + "<td>" + money(b.spentOnAllEvents) + "</td></tr>";
        }
        if (rows === "") {
            rows = "<tr><td colspan='4' class='hint'>Nobody has bought a ticket yet</td></tr>";
        }
        document.getElementById("buyers").innerHTML = rows;
        document.getElementById("buyers-title").textContent = "Buyers of " + titles[id];
        document.getElementById("buyers-box").className = "";
        document.getElementById("buyers-box").scrollIntoView();
    } catch (e) {
        showError(e.message);
    }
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
    // so a double click does not create the event twice
    const button = document.querySelector("#create-form button");
    button.disabled = true;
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
    button.disabled = false;
    await loadEvents();
});

async function start() {
    me = await checkRole("ORGANIZER");
    await loadEvents();
}

start();
