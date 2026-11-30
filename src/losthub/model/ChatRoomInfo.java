package losthub.model;

import java.time.LocalDateTime;
import java.util.Map;

import losthub.core.Json;

/**
 * 채팅방 한 개(ChatRoomResponse). 보고서 50쪽:
 * chatRoomId, postId, postTitle, postDeleted, otherUserId, otherUsername, createdAt.
 *
 * <p>{@link Post} 와 같이 공개 필드를 직접 읽고 쓰는 데이터 상자다.
 * 화면에 보여 줄 문구는 담지 않고, 규칙 판단({@link #isReadOnly()})만 둔다.
 */
public class ChatRoomInfo {

    public long chatRoomId;
    public long postId;
    public String postTitle = "(제목 없음)";
    public boolean postDeleted;
    public PostStatus postStatus = PostStatus.ACTIVE;
    public long otherUserId;
    public String otherUsername = "상대";
    public LocalDateTime createdAt;
    /** 대화 목록 미리보기에 쓰는 마지막 메시지. 없으면 null. */
    public String lastMessage;
    public LocalDateTime lastMessageAt;

    public ChatRoomInfo() {
    }

    public static ChatRoomInfo fromJson(Map<String, Object> m) {
        ChatRoomInfo r = new ChatRoomInfo();
        r.chatRoomId = Json.num(m, "chatRoomId", 0);
        r.postId = Json.num(m, "postId", 0);
        String title = Json.str(m, "postTitle");
        if (title != null) {
            r.postTitle = title;
        }
        r.postDeleted = Json.bool(m, "postDeleted", false);
        r.postStatus = PostStatus.from(Json.str(m, "postStatus"));
        r.otherUserId = Json.num(m, "otherUserId", 0);
        String other = Json.str(m, "otherUsername");
        if (other != null) {
            r.otherUsername = other;
        }
        r.createdAt = parse(Json.str(m, "createdAt"));
        r.lastMessage = Json.str(m, "lastMessage");
        r.lastMessageAt = parse(Json.str(m, "lastMessageAt"));
        return r;
    }

    private static LocalDateTime parse(String raw) {
        if (raw == null) {
            return null;
        }
        try {
            return LocalDateTime.parse(raw.replace(' ', 'T').substring(0, Math.min(19, raw.length())));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** 새 메시지를 보낼 수 있는지. 완료·삭제된 글의 채팅은 읽기 전용이다(R-20). */
    public boolean isReadOnly() {
        return postDeleted || postStatus == PostStatus.COMPLETED;
    }

    /** 대화 목록 정렬에 쓰는 시각. 메시지가 없으면 방을 만든 시각. */
    public LocalDateTime lastActivityAt() {
        return lastMessageAt != null ? lastMessageAt : createdAt;
    }
}
