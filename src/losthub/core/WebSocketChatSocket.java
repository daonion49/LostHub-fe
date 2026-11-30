package losthub.core;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.SwingUtilities;

import losthub.model.Message;

/**
 * java.net.http.WebSocket 으로 만든 {@link ChatSocket}.
 *
 * <p>서버는 채팅방마다 따로 연결한다({@code wss://서버/ws/chat-rooms/{방 번호}}).
 * 그래서 방을 열 때 {@link #joinRoom(long)} 으로 그 방의 연결을 만들고, 방마다 연결 하나씩 들고 있는다.
 * 로그인 정보는 URL 이 아니라 {@code Authorization: Bearer} 헤더로 보낸다.
 * 보내는 메시지는 {@code {"type":"SEND_MESSAGE","requestId":...,"content":...}} 이고,
 * 받는 메시지는 {@code {"type":"MESSAGE_CREATED","message":{...}}} 이다.
 */
final class WebSocketChatSocket implements ChatSocket {

    private static final int MAX_RETRY = 3;
    private static final long RETRY_DELAY_MS = 2000L;

    private final HttpClient http;
    private final String wsBase;          // wss://서버 (경로 없음)
    private final Listener listener;
    private final AtomicBoolean closedByUser = new AtomicBoolean(false);
    private final Map<Long, RoomConnection> rooms = new ConcurrentHashMap<>();

    WebSocketChatSocket(HttpClient http, String wsBase, Listener listener) {
        this.http = http;
        this.wsBase = wsBase;
        this.listener = listener;
    }

    /** 방마다 연결하므로 여기서는 할 일이 없다. 방을 열 때 {@link #joinRoom(long)} 이 연결한다. */
    @Override
    public void connect() {
        // 의도적으로 비어 있음
    }

    @Override
    public void joinRoom(long chatRoomId) {
        if (closedByUser.get()) {
            return;
        }
        RoomConnection conn = rooms.computeIfAbsent(chatRoomId, RoomConnection::new);
        conn.connect();
    }

    @Override
    public boolean send(long chatRoomId, String content) {
        if (Message.isBlank(content)) {
            return false;   // 공백만 있는 빈 메시지는 전송하지 않는다(R-17).
        }
        RoomConnection conn = rooms.get(chatRoomId);
        if (conn == null) {
            joinRoom(chatRoomId);
            return false;   // 아직 연결 전이면 호출한 쪽이 다른 방법을 쓴다.
        }
        return conn.send(content);
    }

    @Override
    public void close() {
        closedByUser.set(true);
        for (RoomConnection conn : rooms.values()) {
            conn.close();
        }
        rooms.clear();
    }

    /** 지금 메시지를 보낼 수 있는 상태인지(연결 시도를 막지 않았으면 true). 방별 상태는 send 가 알려 준다. */
    @Override
    public boolean isOpen() {
        return !closedByUser.get() && Session.isLoggedIn();
    }

    private void notifyState(boolean open, String notice) {
        SwingUtilities.invokeLater(() -> listener.onStateChanged(open, notice));
    }

    // ------------------------------------------------------------------

    /** 채팅방 하나에 대한 연결. 끊기면 3회까지 다시 연결한다. */
    private final class RoomConnection {

        private final long roomId;
        private final StringBuilder partial = new StringBuilder();
        private volatile WebSocket socket;
        private volatile boolean connecting;
        private volatile int retryCount;

        RoomConnection(long roomId) {
            this.roomId = roomId;
        }

        void connect() {
            if (socket != null || connecting || closedByUser.get()) {
                return;
            }
            String sessionId = Session.currentId();
            if (sessionId == null) {
                notifyState(false, "세션이 없어 채팅 서버에 연결할 수 없습니다. 다시 로그인해 주세요.");
                return;
            }
            connecting = true;
            http.newWebSocketBuilder()
                    .header(Endpoints.AUTH_HEADER, "Bearer " + sessionId)
                    .connectTimeout(Duration.ofSeconds(10))
                    .buildAsync(URI.create(wsBase + Endpoints.chatSocket(roomId)), new Handler())
                    .whenComplete((ws, error) -> {
                        connecting = false;
                        if (error != null) {
                            socket = null;
                            scheduleRetry("채팅 서버에 연결하지 못했습니다.");
                            return;
                        }
                        socket = ws;
                        retryCount = 0;
                        notifyState(true, null);
                    });
        }

        boolean send(String content) {
            WebSocket ws = socket;
            if (ws == null) {
                connect();
                return false;
            }
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("type", "SEND_MESSAGE");
            body.put("requestId", UUID.randomUUID().toString());
            body.put("content", content);
            try {
                ws.sendText(Json.write(body), true);
                return true;
            } catch (RuntimeException e) {
                return false;
            }
        }

        void close() {
            WebSocket ws = socket;
            socket = null;
            if (ws != null) {
                try {
                    ws.sendClose(WebSocket.NORMAL_CLOSURE, "bye");
                } catch (RuntimeException ignored) {
                    ws.abort();
                }
            }
        }

        private void scheduleRetry(String reason) {
            if (closedByUser.get()) {
                return;
            }
            if (retryCount >= MAX_RETRY) {
                notifyState(false, reason + " 새로고침으로 다시 시도할 수 있습니다.");
                return;
            }
            retryCount++;
            notifyState(false, reason + " 다시 연결하는 중입니다… (" + retryCount + "/" + MAX_RETRY + ")");
            Thread t = new Thread(() -> {
                try {
                    Thread.sleep(RETRY_DELAY_MS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                connect();
            }, "losthub-ws-retry-" + roomId);
            t.setDaemon(true);
            t.start();
        }

        private void handleText(String text) {
            Map<String, Object> m;
            try {
                m = Json.asObject(Json.parse(text));
            } catch (RuntimeException e) {
                return;
            }
            String type = Json.str(m, "type");
            if ("ERROR".equals(type)) {
                String msg = Json.str(m, "message");
                notifyState(true, msg == null ? "메시지를 보내지 못했습니다." : msg);
                return;
            }
            if (!"MESSAGE_CREATED".equals(type) || !(m.get("message") instanceof Map)) {
                return;     // 그 밖의 알림은 무시한다.
            }
            Message message = Message.fromJson(Json.asObject(m.get("message")));
            SwingUtilities.invokeLater(() -> listener.onMessage(message));
        }

        private final class Handler implements WebSocket.Listener {

            @Override
            public void onOpen(WebSocket webSocket) {
                webSocket.request(1);
            }

            @Override
            public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                partial.append(data);
                if (last) {
                    String whole = partial.toString();
                    partial.setLength(0);
                    handleText(whole);
                }
                webSocket.request(1);
                return null;
            }

            @Override
            public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
                socket = null;
                if (!closedByUser.get()) {
                    scheduleRetry("채팅 연결이 끊어졌습니다.");
                }
                return null;
            }

            @Override
            public void onError(WebSocket webSocket, Throwable error) {
                socket = null;
                if (!closedByUser.get()) {
                    scheduleRetry("채팅 연결에 문제가 생겼습니다.");
                }
            }
        }
    }
}
