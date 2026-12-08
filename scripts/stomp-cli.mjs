// Client STOMP tối giản để test chat không cần giao diện.
// Cách dùng: node scripts/stomp-cli.mjs <tên> [tin nhắn...]
//   node scripts/stomp-cli.mjs An                 -> join rồi ngồi nghe
//   node scripts/stomp-cli.mjs Binh "Chào" "Hi"   -> join, gửi từng tin, nghe tiếp
// Ctrl+C để thoát (server sẽ phát tin LEAVE).

const url = process.env.WS_URL ?? 'ws://localhost:8080/ws';
const [name, ...messages] = process.argv.slice(2);
if (!name) {
    console.error('Thiếu tên. Ví dụ: node scripts/stomp-cli.mjs An "Xin chào"');
    process.exit(1);
}

// Một frame STOMP = COMMAND \n header:value ... \n\n body \0
function frame(command, headers = {}, body = '') {
    const lines = Object.entries(headers).map(([k, v]) => `${k}:${v}`);
    return [command, ...lines, '', body].join('\n') + '\0';
}

function send(ws, destination, payload) {
    const raw = frame('SEND', {destination, 'content-type': 'application/json'}, JSON.stringify(payload));
    console.log('>>>', raw.replace('\0', '^@'));
    ws.send(raw);
}

const ws = new WebSocket(url, ['v12.stomp']);

ws.onopen = () => {
    console.log(`Đã mở WebSocket tới ${url}`);
    ws.send(frame('CONNECT', {'accept-version': '1.2', host: 'localhost'}));
};

ws.onmessage = ({data}) => {
    for (const raw of String(data).split('\0').filter((f) => f.trim())) {
        const [head, body] = raw.split('\n\n');
        const command = head.trim().split('\n')[0];

        if (command === 'CONNECTED') {
            console.log('<<< CONNECTED');
            ws.send(frame('SUBSCRIBE', {id: 'sub-0', destination: '/topic/public'}));
            send(ws, '/app/chat.join', {sender: name});
            messages.forEach((content) => send(ws, '/app/chat.send', {content}));
        } else if (command === 'MESSAGE') {
            console.log('<<< MESSAGE', body);
        } else {
            console.log('<<<', raw);
        }
    }
};

ws.onclose = () => {
    console.log('Đã đóng kết nối');
    process.exit(0);
};

process.on('SIGINT', () => {
    ws.send(frame('DISCONNECT'));
    ws.close();
});
