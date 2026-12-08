'use strict';

const loginPage = document.getElementById('login-page');
const chatPage = document.getElementById('chat-page');
const statusEl = document.getElementById('status');
const messagesEl = document.getElementById('messages');
const messageInput = document.getElementById('message');

let client = null;
let username = null;

document.getElementById('login-form').addEventListener('submit', (e) => {
    e.preventDefault();
    username = document.getElementById('username').value.trim();
    if (!username) return;

    loginPage.classList.add('hidden');
    chatPage.classList.remove('hidden');
    connect();
});

document.getElementById('message-form').addEventListener('submit', (e) => {
    e.preventDefault();
    const content = messageInput.value.trim();
    if (!content || !client?.connected) return;

    client.publish({destination: '/app/chat.send', body: JSON.stringify({content})});
    messageInput.value = '';
});

function connect() {
    const protocol = location.protocol === 'https:' ? 'wss' : 'ws';
    client = new StompJs.Client({
        brokerURL: `${protocol}://${location.host}/ws`,
        reconnectDelay: 3000,
        onConnect: () => {
            statusEl.textContent = 'Đã kết nối';
            statusEl.className = 'online';
            client.subscribe('/topic/public', (frame) => render(JSON.parse(frame.body)));
            client.publish({destination: '/app/chat.join', body: JSON.stringify({sender: username})});
            messageInput.focus();
        },
        onWebSocketClose: () => {
            statusEl.textContent = 'Mất kết nối, đang thử lại...';
            statusEl.className = 'offline';
        },
    });
    client.activate();
}

function render(msg) {
    const li = document.createElement('li');
    if (msg.type === 'JOIN' || msg.type === 'LEAVE') {
        li.className = 'event';
        li.textContent = `${msg.sender} ${msg.type === 'JOIN' ? 'đã vào phòng' : 'đã rời phòng'}`;
    } else {
        li.className = msg.sender === username ? 'mine' : 'theirs';
        const name = document.createElement('strong');
        name.textContent = msg.sender;
        const time = document.createElement('time');
        time.textContent = new Date(msg.timestamp).toLocaleTimeString('vi-VN', {hour: '2-digit', minute: '2-digit'});
        const text = document.createElement('p');
        text.textContent = msg.content;
        li.append(name, time, text);
    }
    messagesEl.appendChild(li);
    messagesEl.scrollTop = messagesEl.scrollHeight;
}
