package losthub.ui;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import javax.swing.Timer;


import losthub.core.Api;
import losthub.core.Session;
import losthub.model.ChatRoomInfo;

/**
 * 새 채팅 메시지 알림.
 *
 * <p>서버에는 "읽지 않은 메시지" 기능이 없어서, 일정 시간마다 채팅방 목록을 불러와
 * 상대가 보낸 마지막 메시지가 새로 생겼는지 비교한다. 새 메시지가 있으면 상단바의
 * "채팅" 메뉴 위에 빨간 점을 보여 준다. 채팅 화면에 들어가면 점이 사라진다.
 *
 * <p>"어디까지 확인했는지"는 사용자별로 내 컴퓨터(사용자 폴더의 .losthub)에 기록해 둔다.
 * 그래서 로그아웃하거나 앱을 껐다 켜도, 그 사이에 온 메시지는 다시 로그인했을 때 점으로 알려 준다.
 * (세션 값 같은 비밀 정보는 기록하지 않고, 방 번호와 시각만 적는다.)
 */
final class ChatNotifier {

    /** 확인 주기. 너무 짧으면 서버에 부담이 되므로 5초로 한다. */
    private static final int INTERVAL_MS = 5_000;
    /** 앱을 켜고 첫 확인까지 기다리는 시간. */
    private static final int FIRST_DELAY_MS = 1_500;

    private final AppFrame owner;
    private final TopBar topBar;
    private final Timer timer;

    /** 방마다 "여기까지는 확인했다"는 마지막 메시지 시각. */
    private final Map<Long, LocalDateTime> seen = new HashMap<>();
    private List<ChatRoomInfo> lastRooms = new ArrayList<>();
    private boolean baselineDone;
    private boolean polling;
    /** 지금 확인 중인 사용자 번호(0이면 아직 없음). */
    private long user;
    private final Map<Long, LocalDateTime> stored = new HashMap<>();

    ChatNotifier(AppFrame owner, TopBar topBar) {
        this.owner = owner;
        this.topBar = topBar;
        this.timer = new Timer(INTERVAL_MS, e -> poll());
        this.timer.setInitialDelay(FIRST_DELAY_MS);
    }

    void start() {
        timer.start();
    }

    /** 채팅 화면에 들어왔을 때: 지금까지 온 메시지를 모두 확인한 것으로 친다. */
    void markSeen() {
        for (ChatRoomInfo r : lastRooms) {
            if (r.lastMessageAt != null) {
                seen.put(r.chatRoomId, r.lastMessageAt);
            }
        }
        save();
        topBar.setUnread(0);
    }

    private void poll() {
        if (!Session.isLoggedIn()) {
            reset();
            return;
        }
        long me = Session.currentUserId();
        if (me != user) {           // 다른 사람이 로그인했거나 처음 로그인한 경우
            reset();
            user = me;
            load();
        }
        if (polling) {
            return;
        }
        polling = true;
        Async.run(() -> Api.get().getChatRooms(),
                rooms -> {
                    polling = false;
                    handle(rooms);
                },
                error -> polling = false);   // 알림은 부가 기능이라 실패해도 조용히 넘어간다
    }

    private void reset() {
        seen.clear();
        stored.clear();
        lastRooms = new ArrayList<>();
        baselineDone = false;
        user = 0;
        topBar.setUnread(0);
    }

    private void handle(List<ChatRoomInfo> rooms) {
        if (!Session.isLoggedIn() || Session.currentUserId() != user) {
            return;                 // 확인하는 사이에 로그아웃·계정 변경이 있었다
        }
        lastRooms = rooms;
        long me = user;
        boolean onChat = owner.isChatShowing();

        // 앱을 처음 켠 뒤 첫 확인: 기록해 둔 "확인한 시각"을 불러온다.
        if (!baselineDone) {
            for (ChatRoomInfo r : rooms) {
                if (r.lastMessageAt == null) {
                    continue;
                }
                LocalDateTime old = stored.get(r.chatRoomId);
                if (old != null) {
                    seen.put(r.chatRoomId, old);    // 기록이 없는 방의 상대 메시지는 안 읽은 것으로 본다
                }
            }
        }

        int unread = 0;
        for (ChatRoomInfo r : rooms) {
            if (r.lastMessageAt == null) {
                continue;
            }
            if (onChat) {                       // 채팅 화면을 보는 중이면 다 본 것
                seen.put(r.chatRoomId, r.lastMessageAt);
                continue;
            }
            LocalDateTime before = seen.get(r.chatRoomId);
            boolean isNew = before == null || r.lastMessageAt.isAfter(before);
            boolean fromOther = r.lastSenderId != 0 && r.lastSenderId != me;
            if (isNew && fromOther) {
                unread++;
            } else if (isNew) {
                seen.put(r.chatRoomId, r.lastMessageAt);    // 내가 보낸 메시지는 알릴 필요가 없다
            }
        }
        baselineDone = true;
        save();
        topBar.setUnread(unread);
    }

    // ------------------------------------------------------------------
    // 내 컴퓨터에 "확인한 시각" 기록 (사용자별)
    // ------------------------------------------------------------------

    private Path storeFile() {
        return Paths.get(System.getProperty("user.home"), ".losthub", "seen-" + user + ".properties");
    }

    private void load() {
        stored.clear();
        Path file = storeFile();
        if (!Files.exists(file)) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
            for (String key : props.stringPropertyNames()) {
                stored.put(Long.parseLong(key), LocalDateTime.parse(props.getProperty(key)));
            }
        } catch (IOException | RuntimeException e) {
            stored.clear();                // 기록이 깨졌으면 처음부터 다시 쌓는다
        }
    }

    private void save() {
        if (user == 0) {
            return;
        }
        Properties props = new Properties();
        for (Map.Entry<Long, LocalDateTime> e : seen.entrySet()) {
            props.setProperty(String.valueOf(e.getKey()), e.getValue().toString());
        }
        try {
            Path file = storeFile();
            Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                props.store(out, "LostHub 채팅 확인 기록");
            }
        } catch (IOException ignored) {
            // 기록을 못 남겨도 알림 기능은 계속 동작한다.
        }
    }
}
