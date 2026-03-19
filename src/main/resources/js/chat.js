let stompClient = null;
let currentUser = "";

function connectChat(userEmail) {
    currentUser = userEmail;

    const socket = new SockJS('/chat');
    stompClient = Stomp.over(socket);

    stompClient.connect({}, function () {
        stompClient.subscribe('/topic/public', function (message) {
            showChatMessage(JSON.parse(message.body));
        });
    });
}

function sendChatMessage() {
    const input = document.getElementById("chatInput");
    const message = input.value;

    if (!message.trim()) return;

    stompClient.send("/app/sendMessage", {}, JSON.stringify({
        sender: currentUser,
        content: message
    }));

    input.value = "";
}

function showChatMessage(message) {
    const box = document.getElementById("chatMessages");

    const msg = document.createElement("div");
    msg.style.marginBottom = "8px";

    if (message.sender === currentUser) {
        msg.style.textAlign = "right";
        msg.innerHTML = `<b>You:</b> ${message.content}`;
    } else {
        msg.innerHTML = `<b>${message.sender}:</b> ${message.content}`;
    }

    box.appendChild(msg);
    box.scrollTop = box.scrollHeight;
}

function toggleChat() {
    const widget = document.getElementById("chatWidget");
    widget.style.display = widget.style.display === "flex" ? "none" : "flex";
}