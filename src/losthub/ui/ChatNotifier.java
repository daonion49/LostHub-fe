package losthub.ui;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
 */
final class ChatNotifier {

    /** 확인 주기. 너무 짧으면 서버에 부담이 되므로 10초로 한다. */
    private static final int INTERVAL_MS = 10_000;

    private final AppFrame owner;
    private final TopBar topBar;
    private final Timer timer;

    /** 방마다 "여기까지는 확인했다"는 마지막 메시지 시각. */
    private final Map<Long, LocalDateTime> seen = new HashMap<>();
    private List<ChatRoomInfo> lastRooms = new ArrayList<>();
    private boolean baselineDone;
    private boolean polling;

    ChatNotifier(AppFrame owner, TopBar topBar) {
        this.owner = owner;
        this.topBar = topBar;
        this.timer = new Timer(INTERVAL_MS, e -> poll());
        this.timer.setInitialDelay(INTERVAL_MS);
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
        topBar.setUnread(0);
    }

    private void poll() {
        if (!Session.isLoggedIn()) {
            reset();
            return;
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
        lastRooms = new ArrayList<>();
        baselineDone = false;
        topBar.setUnread(0);
    }

    private void handle(List<ChatRoomInfo> rooms) {
        if (!Session.isLoggedIn()) {
            reset();
            return;
        }
        lastRooms = rooms;
        long me = Session.currentUserId();
        boolean onChat = owner.isChatShowing();

        int unread = 0;
        for (ChatRoomInfo r : rooms) {
            if (r.lastMessageAt == null) {
                continue;
            }
            // 처음 확인할 때와 채팅 화면을 보고 있을 때는 "이미 본 것"으로 기록만 한다.
            if (!baselineDone || onChat) {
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
        topBar.setUnread(unread);
    }
}
