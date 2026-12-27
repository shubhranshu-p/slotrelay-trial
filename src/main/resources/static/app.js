// The whole frontend. It does three things again and again:
//   1. you click something, 2. we call the Spring Boot API, 3. we draw the answer on the page.
// Read it from top to bottom.

// ---------- Small helpers ----------

const byId = (id) => document.getElementById(id);

// The token is the proof that you logged in. sessionStorage remembers it for this browser tab only,
// so you can log in as two different people in two tabs.
let token = sessionStorage.getItem("token");

function showMessage(text, isError = false) {
    byId("message").textContent = text;
    byId("message").className = isError ? "error" : "";
}

// Every request to the backend goes through this one function.
async function callApi(method, path, body) {
    const headers = { "Content-Type": "application/json" };
    if (token) {
        headers["Authorization"] = "Bearer " + token; // SecurityConfig checks this
    }

    let response;
    try {
        response = await fetch("/api" + path, { method, headers, body: JSON.stringify(body) });
    } catch {
        throw new Error("Cannot reach the server. Is the app running?");
    }

    const text = await response.text(); // empty for some answers, for example after a cancellation
    const data = text ? JSON.parse(text) : null;
    if (response.ok) {
        return data;
    }
    if (response.status === 401 && token) {
        logOut(); // the token is too old
        throw new Error("Please log in again.");
    }
    // "detail" is the text from GlobalExceptionHandler, such as "This slot is already booked".
    throw new Error(data?.detail ?? "Something went wrong (" + response.status + ")");
}

// Runs an action, shows the result as a message, then draws the page again.
async function run(action, successText) {
    try {
        await action();
        showMessage(successText);
    } catch (error) {
        showMessage(error.message, true);
    }
    if (token) {
        await refresh();
    }
}

// ---------- Log in, register, log out ----------

async function logIn(event, path) {
    event.preventDefault(); // stop the browser from reloading the page
    const form = event.target;
    const values = Object.fromEntries(new FormData(form)); // { email: "...", password: "..." }
    try {
        const answer = await callApi("POST", path, values);
        token = answer.token;
        sessionStorage.setItem("token", token);
        sessionStorage.setItem("email", values.email);
        form.reset();
        showMessage("");
        await showScreen();
    } catch (error) {
        showMessage(error.message, true);
    }
}

function logOut() {
    token = null;
    sessionStorage.clear();
    refreshNumber++; // ignore answers that are still on their way
    lastDrawn = ""; // the next person gets a fresh drawing
    showMessage("");
    showScreen();
}

// The middle part of a JWT is readable by anyone. We use it only to decide whether to show the
// admin button. The real check is in SecurityConfig, on the server.
function isAdmin() {
    const middle = token.split(".")[1].replaceAll("-", "+").replaceAll("_", "/");
    return JSON.parse(atob(middle)).role === "ADMIN";
}

async function showScreen() {
    byId("login-screen").hidden = Boolean(token);
    byId("booking-screen").hidden = !token;
    byId("account").hidden = !token;
    if (!token) {
        return;
    }
    byId("who").textContent = sessionStorage.getItem("email");
    try {
        const courts = await callApi("GET", "/courts");
        byId("court").replaceChildren(...courts.map((court) => new Option(court.name, court.id)));
        await refresh();
    } catch (error) {
        showMessage(error.message, true);
    }
}

// ---------- Draw the booking screen ----------

let refreshNumber = 0;
let lastDrawn = "";

// Asks the backend for the newest data and draws it.
async function refresh() {
    const myNumber = ++refreshNumber;
    const court = byId("court").value;
    const day = byId("day").value;
    if (!court || !day) {
        return;
    }
    try {
        const [slots, bookings, waitlist] = await Promise.all([
            callApi("GET", `/courts/${court}/slots?date=${day}`),
            callApi("GET", "/bookings"),
            callApi("GET", "/waitlist"),
        ]);
        if (myNumber !== refreshNumber) {
            return; // a newer refresh has started, so this answer may be old
        }
        draw(slots, bookings, waitlist);
    } catch (error) {
        showMessage(error.message, true);
    }
}

const hasStarted = (item) => new Date(item.startTime) <= new Date();

function draw(slots, bookings, waitlist) {
    const myBookings = bookings.filter((b) => b.status === "CONFIRMED" && !hasStarted(b));
    const myWaitlist = waitlist.filter((w) => !hasStarted(w));

    // Nothing changed since last time? Then leave the page alone.
    const now = JSON.stringify([slots, slots.map(hasStarted), myBookings, myWaitlist]);
    if (now === lastDrawn) {
        return;
    }
    lastDrawn = now;

    byId("slots").replaceChildren(...slots.map((slot) => slotButton(slot, myBookings, myWaitlist)));
    byId("no-slots").hidden = slots.length > 0;
    byId("add-slots").hidden = slots.length > 0 || !isAdmin();

    drawList("bookings", "You have no bookings yet.", myBookings.map((booking) =>
        listItem(whenAndWhere(booking), "Cancel", () => cancelBooking(booking))));

    drawList("waitlist", "You are not waiting for any slot.", myWaitlist.map((entry) =>
        listItem(`${whenAndWhere(entry)}, number ${entry.position} in line`, "Leave", () => leaveWaitlist(entry))));
}

// One slot is one button. What it says and does depends on the slot's state.
function slotButton(slot, myBookings, myWaitlist) {
    const waiting = myWaitlist.find((w) => w.slotId === slot.id);

    if (hasStarted(slot)) {
        return makeSlot(slot, "past", "Over");
    }
    if (myBookings.some((b) => b.slotId === slot.id)) {
        return makeSlot(slot, "mine", "Yours");
    }
    if (waiting) {
        return makeSlot(slot, "waiting", `Number ${waiting.position} in line`);
    }
    if (slot.status === "AVAILABLE") {
        return makeSlot(slot, "free", "Book", () => bookSlot(slot));
    }
    return makeSlot(slot, "taken", "Join waitlist", () => joinWaitlist(slot));
}

function makeSlot(slot, className, text, onClick) {
    const button = document.createElement("button");
    const time = document.createElement("strong");
    time.textContent = slot.startTime.slice(11, 16); // "2026-12-28T07:00:00" -> "07:00"
    button.className = className;
    button.append(time, text);
    button.disabled = !onClick;
    button.onclick = onClick;
    return button;
}

function listItem(text, buttonText, onClick) {
    const item = document.createElement("li");
    const label = document.createElement("span");
    const button = document.createElement("button");
    label.textContent = text; // textContent never runs HTML, so nobody can sneak a script in
    button.textContent = buttonText;
    button.onclick = onClick;
    item.append(label, button);
    return item;
}

function drawList(id, emptyText, items) {
    byId(id).replaceChildren(...(items.length > 0 ? items : [emptyText]));
}

function whenAndWhere(item) {
    const when = new Date(item.startTime).toLocaleString("en-GB",
        { weekday: "short", day: "numeric", month: "short", hour: "2-digit", minute: "2-digit" });
    return `${item.court}, ${when}`;
}

// ---------- What the buttons do ----------

function bookSlot(slot) {
    run(() => callApi("POST", "/bookings", { slotId: slot.id }), "Booked. The court is yours.");
}

function cancelBooking(booking) {
    if (confirm("Cancel this booking? If someone is waiting, they get the slot at once.")) {
        run(() => callApi("DELETE", "/bookings/" + booking.id), "Booking cancelled.");
    }
}

function joinWaitlist(slot) {
    run(() => callApi("POST", "/waitlist", { slotId: slot.id }),
        "You are on the waitlist. If the slot opens up, it becomes yours automatically.");
}

function leaveWaitlist(entry) {
    run(() => callApi("DELETE", "/waitlist/" + entry.id), "You left the waitlist.");
}

function addSlots() {
    run(() => callApi("POST", `/courts/${byId("court").value}/slots`, { date: byId("day").value }), "Slots added.");
}

function showRegister(show) {
    byId("register-form").hidden = !show;
    byId("login-form").hidden = show;
    showMessage("");
}

// ---------- Start ----------

byId("login-form").onsubmit = (event) => logIn(event, "/auth/login");
byId("register-form").onsubmit = (event) => logIn(event, "/auth/register");
byId("show-register").onclick = () => showRegister(true);
byId("show-login").onclick = () => showRegister(false);
byId("logout").onclick = logOut;
byId("add-slots").onclick = addSlots;
byId("court").onchange = refresh;
byId("day").onchange = refresh;

// Start with tomorrow. "sv-SE" writes a date as 2026-12-28, which is what the date box needs.
const tomorrow = new Date();
tomorrow.setDate(tomorrow.getDate() + 1);
byId("day").value = tomorrow.toLocaleDateString("sv-SE");
byId("day").min = new Date().toLocaleDateString("sv-SE");

// Look for changes every 5 seconds, so a waitlisted person sees it when the slot becomes theirs.
setInterval(() => {
    if (token && !document.hidden) {
        refresh();
    }
}, 5000);

showScreen();
