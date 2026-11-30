package losthub.core;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.SwingUtilities;

import losthub.model.Message;

/**
 * JDK 내장 {@code java.net.http.WebSocket} 으로 서버와 실시간 채팅을 주고받는다.
 * 보고서 47쪽 F-05 의 클라이언트 쪽이다.
 *
 * <p>연결이 끊기면 몇 번 다시 시도하고, 그래도 안 되면 화면에 안내한다(보고서 40쪽 ⑨).
 * 메시지는 서버가 DB 저장에 성공한 뒤 내려 주므로, 받은 메시지를 그대로 화면에 더한다.
 */
final class WebSocketChatSocket implements ChatSocket {

    private static final int MAX_RETRY = 3;
    private static final long RETRY_DELAY_MS = 2000L;

    private final HttpClient http;
    private final URI uri;
    private final Listener listener;

    private final AtomicBoolean closedByUser = new AtomicBoolean(false);
    private final StringBuilder partial = new StringBuilder();

    private volatile WebSocket socket;
    private volatile int retryCount;

    WebSocketChatSocket(HttpClient http, URI uri, Listener listener) {
        this.http = http;
        this.uri = uri;
        this.listener = listener;
    }

    @Override
    public void connect() {
        if (socket != null || closedByUser.get()) {
            return;
        }
        String sessionId = Session.currentId();
        if (sessionId == null) {
            notifyState(false, "세션이 없어 채팅 서버에 연결할 수 없습니다. 다시 로그인해 주세요.");
            return;
        }
        URI target = URI.create(uri.toString()
                + (uri.toString().contains("?") ? "&" : "?")
                + "sessionId=" + sessionId);

        http.newWebSocketBuilder()
                .header(Endpoints.SESSION_HEADER, sessionId)
                .connectTimeout(Duration.ofSeconds(10))
                .buildAsync(target, new Handler())
                .whenComplete((ws, error) -> {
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

    @Override
    public boolean send(long chatRoomId, String content) {
        if (Message.isBlank(content)) {
            return false;   // 공백만 있는 빈 메시지는 전송하지 않는다(R-17).
        }
        WebSocket ws = socket;
        if (ws == null) {
            return false;
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("chatRoomId", chatRoomId);
        body.put("content", content);
        try {
            ws.sendText(Json.write(body), true);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    @Override
    public void close() {
        closedByUser.set(true);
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

    @Override
    public boolean isOpen() {
        WebSocket ws = socket;
        return ws != null && !ws.isOutputClosed();
    }

    // ------------------------------------------------------------------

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
        }, "losthub-ws-retry");
        t.setDaemon(true);
        t.start();
    }

    private void notifyState(boolean open, String notice) {
        SwingUtilities.invokeLater(() -> listener.onStateChanged(open, notice));
    }

    /** 서버가 보낸 텍스트 한 덩어리를 메시지로 바꿔 화면에 전달한다. */
    private void handleText(String text) {
        Object parsed;
        try {
            parsed = Json.parse(text);
        } catch (RuntimeException e) {
            return;
        }
        Map<String, Object> m = Json.asObject(parsed);
        if (m.get("data") instanceof Map) {
            m = Json.asObject(m.get("data"));
        } else if (m.get("message") instanceof Map) {
            m = Json.asObject(m.get("message"));
        }
        if (m.get("content") == null && m.get("messageId") == null) {
            return;     // 메시지가 아닌 알림(ping 등)은 무시한다.
        }
        Message message = Message.fromJson(m);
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
