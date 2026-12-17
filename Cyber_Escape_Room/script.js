let score = 0;
let roomsCompleted = 0;
let hintsUsed = 0;
let time = 300;
let timer = null;
let hintUsed = false;

// Check user authentication when page loads
document.addEventListener("DOMContentLoaded", async () => {
    try {
        const response = await fetch("currentUser");
        if (response.status === 401) {
            window.location.href = "login.html";
            return;
        }
        const data = await response.json();
        if (data.loggedIn) {
            const badge = document.getElementById("navUsername");
            if (badge) badge.innerText = data.username;
        } else {
            window.location.href = "login.html";
        }
    } catch (e) {
        console.error("Session verification error:", e);
    }
});

async function startGame() {
    try {
        const response = await fetch("startGame", {
            method: "POST"
        });

        if (response.status === 401) {
            window.location.href = "login.html";
            return;
        }

        const data = await response.json();
        if (!response.ok || !data.success) {
            alert(data.error || "Failed to start mission session.");
            return;
        }

        // Reset game state
        score = 0;
        roomsCompleted = 0;
        hintsUsed = 0;
        time = data.timeLimit || 300;
        hintUsed = false;

        document.getElementById("score").innerText = "0";
        document.getElementById("currentRoom").innerText = "1";
        document.getElementById("hintsUsed").innerText = "0";
        document.getElementById("timer").innerText = "5:00";

        // Reset room inputs & messages
        for (let i = 1; i <= 5; i++) {
            const msg = document.getElementById("message" + i);
            if (msg) msg.innerText = "";
            const hint = document.getElementById("hint" + i);
            if (hint) hint.style.display = "none";
            const btn = document.querySelector("#room" + i + " .submit-btn");
            if (btn) btn.disabled = false;
        }

        document.getElementById("startScreen").style.display = "none";
        document.getElementById("finalScreen").style.display = "none";
        document.getElementById("gameScreen").style.display = "block";

        showRoom(1);

        if (timer) clearInterval(timer);
        timer = setInterval(function () {
            time--;
            let minutes = Math.floor(time / 60);
            let seconds = time % 60;
            document.getElementById("timer").innerText = minutes + ":" + (seconds < 10 ? "0" : "") + seconds;
            if (time <= 0) {
                clearInterval(timer);
                endGame();
            }
        }, 1000);

    } catch (err) {
        alert("Error connecting to server to start game: " + err.message);
    }
}

function showRoom(roomNumber) {
    let rooms = document.querySelectorAll(".room");
    rooms.forEach(function (room) {
        room.style.display = "none";
    });
    const targetRoom = document.getElementById("room" + roomNumber);
    if (targetRoom) targetRoom.style.display = "block";
    document.getElementById("currentRoom").innerText = roomNumber;
}

async function checkRoom1() {
    let password = document.getElementById("password").value;
    let message = document.getElementById("message1");
    let btn = document.querySelector("#room1 .submit-btn");

    btn.disabled = true;
    message.innerText = "Verifying with security server...";
    message.style.color = "#b8c7d1";

    try {
        const response = await fetch("saveRoomResult", {
            method: "POST",
            headers: { "Content-Type": "application/x-www-form-urlencoded" },
            body: new URLSearchParams({
                roomNumber: "1",
                password: password,
                hintUsed: hintUsed ? "true" : "false"
            })
        });

        const data = await response.json();
        if (response.ok && data.success) {
            score = data.totalScore;
            roomsCompleted = data.roomsCompleted;
            document.getElementById("score").innerText = score;
            message.innerText = "Correct! Strong password accepted.";
            message.style.color = "#00eaff";
            hintUsed = false;
            setTimeout(function () {
                showRoom(2);
            }, 1000);
        } else {
            message.innerText = data.error || "Invalid password.";
            message.style.color = "#ff6b6b";
            btn.disabled = false;
            if (data.timeUp) {
                endGame();
            }
        }
    } catch (err) {
        message.innerText = "Connection error. Could not verify.";
        message.style.color = "#ff6b6b";
        btn.disabled = false;
    }
}

async function checkRoom2() {
    let website = document.getElementById("website").value;
    let message = document.getElementById("message2");
    let btn = document.querySelector("#room2 .submit-btn");

    btn.disabled = true;
    message.innerText = "Analyzing message on security server...";
    message.style.color = "#b8c7d1";

    try {
        const response = await fetch("saveRoomResult", {
            method: "POST",
            headers: { "Content-Type": "application/x-www-form-urlencoded" },
            body: new URLSearchParams({
                roomNumber: "2",
                website: website,
                hintUsed: hintUsed ? "true" : "false"
            })
        });

        const data = await response.json();
        if (response.ok && data.success) {
            score = data.totalScore;
            roomsCompleted = data.roomsCompleted;
            document.getElementById("score").innerText = score;
            message.innerText = "Correct! You identified the phishing message.";
            message.style.color = "#00eaff";
            hintUsed = false;
            setTimeout(function () {
                showRoom(3);
            }, 1000);
        } else {
            message.innerText = data.error || "Incorrect. Look for the message using urgency and suspicious links.";
            message.style.color = "#ff6b6b";
            btn.disabled = false;
            if (data.timeUp) {
                endGame();
            }
        }
    } catch (err) {
        message.innerText = "Connection error. Could not verify.";
        message.style.color = "#ff6b6b";
        btn.disabled = false;
    }
}

async function checkRoom3() {
    let answer = document.getElementById("room3Answer").value;
    let message = document.getElementById("message3");
    let btn = document.querySelector("#room3 .submit-btn");

    btn.disabled = true;
    message.innerText = "Verifying cryptographic cipher...";
    message.style.color = "#b8c7d1";

    try {
        const response = await fetch("saveRoomResult", {
            method: "POST",
            headers: { "Content-Type": "application/x-www-form-urlencoded" },
            body: new URLSearchParams({
                roomNumber: "3",
                answer: answer,
                hintUsed: hintUsed ? "true" : "false"
            })
        });

        const data = await response.json();
        if (response.ok && data.success) {
            score = data.totalScore;
            roomsCompleted = data.roomsCompleted;
            document.getElementById("score").innerText = score;
            message.innerText = "Correct! KHOOR decodes to HELLO.";
            message.style.color = "#00eaff";
            hintUsed = false;
            setTimeout(function () {
                showRoom(4);
            }, 1000);
        } else {
            message.innerText = data.error || "Incorrect. Move each letter 3 positions backward.";
            message.style.color = "#ff6b6b";
            btn.disabled = false;
            if (data.timeUp) {
                endGame();
            }
        }
    } catch (err) {
        message.innerText = "Connection error. Could not verify.";
        message.style.color = "#ff6b6b";
        btn.disabled = false;
    }
}

async function checkRoom4() {
    let protocol = document.querySelector('input[name="protocol"]:checked');
    let firewall = document.getElementById("firewall").checked;
    let message = document.getElementById("message4");
    let btn = document.querySelector("#room4 .submit-btn");

    btn.disabled = true;
    message.innerText = "Validating network security rules...";
    message.style.color = "#b8c7d1";

    try {
        const response = await fetch("saveRoomResult", {
            method: "POST",
            headers: { "Content-Type": "application/x-www-form-urlencoded" },
            body: new URLSearchParams({
                roomNumber: "4",
                protocol: protocol ? protocol.value : "",
                firewall: firewall ? "true" : "false",
                hintUsed: hintUsed ? "true" : "false"
            })
        });

        const data = await response.json();
        if (response.ok && data.success) {
            score = data.totalScore;
            roomsCompleted = data.roomsCompleted;
            document.getElementById("score").innerText = score;
            message.innerText = "Correct! Network security settings are valid.";
            message.style.color = "#00eaff";
            hintUsed = false;
            setTimeout(function () {
                showRoom(5);
            }, 1000);
        } else {
            message.innerText = data.error || "Incorrect. Select HTTPS and enable the firewall.";
            message.style.color = "#ff6b6b";
            btn.disabled = false;
            if (data.timeUp) {
                endGame();
            }
        }
    } catch (err) {
        message.innerText = "Connection error. Could not verify.";
        message.style.color = "#ff6b6b";
        btn.disabled = false;
    }
}

async function checkRoom5() {
    let evidence1 = document.getElementById("evidence1").checked;
    let evidence2 = document.getElementById("evidence2").checked;
    let evidence3 = document.getElementById("evidence3").checked;
    let evidence4 = document.getElementById("evidence4").checked;
    let priority = document.getElementById("investigation").value;
    let message = document.getElementById("message5");
    let btn = document.querySelector("#room5 .submit-btn");

    btn.disabled = true;
    message.innerText = "Submitting digital forensics evidence...";
    message.style.color = "#b8c7d1";

    try {
        const response = await fetch("saveRoomResult", {
            method: "POST",
            headers: { "Content-Type": "application/x-www-form-urlencoded" },
            body: new URLSearchParams({
                roomNumber: "5",
                evidence1: evidence1 ? "true" : "false",
                evidence2: evidence2 ? "true" : "false",
                evidence3: evidence3 ? "true" : "false",
                evidence4: evidence4 ? "true" : "false",
                investigation: priority,
                hintUsed: hintUsed ? "true" : "false"
            })
        });

        const data = await response.json();
        if (response.ok && data.success) {
            score = data.totalScore;
            roomsCompleted = data.roomsCompleted;
            document.getElementById("score").innerText = score;
            message.innerText = "Correct! Suspicious evidence identified.";
            message.style.color = "#00eaff";
            hintUsed = false;
            setTimeout(function () {
                endGame();
            }, 1000);
        } else {
            message.innerText = data.error || "Incorrect. Check the suspicious evidence and investigation priority.";
            message.style.color = "#ff6b6b";
            btn.disabled = false;
            if (data.timeUp) {
                endGame();
            }
        }
    } catch (err) {
        message.innerText = "Connection error. Could not verify.";
        message.style.color = "#ff6b6b";
        btn.disabled = false;
    }
}

function showHint(roomNumber) {
    document.getElementById("hint" + roomNumber).style.display = "block";
    if (hintUsed == false) {
        hintsUsed++;
        document.getElementById("hintsUsed").innerText = hintsUsed;
        hintUsed = true;
    }
}

async function endGame() {
    if (timer) clearInterval(timer);

    try {
        const response = await fetch("endGame", {
            method: "POST"
        });

        const data = await response.json();
        if (response.ok && data.success) {
            document.getElementById("finalScore").innerText = data.finalScore;
            document.getElementById("roomsCompleted").innerText = data.roomsCompleted + " / 5";
            document.getElementById("finalHints").innerText = data.hintsUsed;
            if (data.status === "COMPLETED") {
                document.getElementById("finalTitle").innerText = "MISSION COMPLETE";
            } else {
                document.getElementById("finalTitle").innerText = "TIME'S UP";
            }
        } else {
            document.getElementById("finalScore").innerText = score;
            document.getElementById("roomsCompleted").innerText = roomsCompleted + " / 5";
            document.getElementById("finalHints").innerText = hintsUsed;
            document.getElementById("finalTitle").innerText = (roomsCompleted === 5) ? "MISSION COMPLETE" : "TIME'S UP";
        }
    } catch (err) {
        document.getElementById("finalScore").innerText = score;
        document.getElementById("roomsCompleted").innerText = roomsCompleted + " / 5";
        document.getElementById("finalHints").innerText = hintsUsed;
        document.getElementById("finalTitle").innerText = (roomsCompleted === 5) ? "MISSION COMPLETE" : "TIME'S UP";
    }

    document.getElementById("gameScreen").style.display = "none";
    document.getElementById("finalScreen").style.display = "flex";
}

function restartGame() {
    location.reload();
}
