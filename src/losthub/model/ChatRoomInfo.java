package losthub.model;

import java.time.LocalDateTime;
import java.util.Map;

import losthub.core.Json;

/**
 * 채팅방(ChatRoomResponse). 보고서 50쪽:
 * chatRoomId, postId, postTitle, postDeleted, otherUserId, otherUsername, createdAt.
 *
 * <p>원본 글이 완료되거나 삭제되면 읽기 전용이다(R-20).
 */
public final class ChatRoomInfo {

    private final long chatRoomId;
    private final long postId;
    private final String postTitle;
    private final boolean postDeleted;
    private final PostStatus postStatus;
    private final long otherUserId;
    private final String otherUsername;
    private final LocalDateTime createdAt;
    private final String lastMessage;
    private final LocalDateTime lastMessageAt;

    public ChatRoomInfo(long chatRoomId, long postId, String postTitle, boolean postDeleted,
                        PostStatus postStatus, long otherUserId, String otherUsername,
                        LocalDateTime createdAt, String lastMessage, LocalDateTime lastMessageAt) {
        this.chatRoomId = chatRoomId;
        this.postId = postId;
        this.postTitle = postTitle == null ? "(제목 없음)" : postTitle;
        this.postDeleted = postDeleted;
        this.postStatus = postStatus == null ? PostStatus.ACTIVE : postStatus;
        this.otherUserId = otherUserId;
        this.otherUsername = otherUsername == null ? "상대" : otherUsername;
        this.createdAt = createdAt;
        this.lastMessage = lastMessage;
        this.lastMessageAt = lastMessageAt;
    }

    public static ChatRoomInfo fromJson(Map<String, Object> m) {
        return new ChatRoomInfo(
                Json.num(m, "chatRoomId", 0),
                Json.num(m, "postId", 0),
                Json.str(m, "postTitle"),
                Json.bool(m, "postDeleted", false),
                PostStatus.from(Json.str(m, "postStatus")),
                Json.num(m, "otherUserId", 0),
                Json.str(m, "otherUsername"),
                parse(Json.str(m, "createdAt")),
                Json.str(m, "lastMessage"),
                parse(Json.str(m, "lastMessageAt")));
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

    public long chatRoomId() {
        return chatRoomId;
    }

    public long postId() {
        return postId;
    }

    public String postTitle() {
        return postTitle;
    }

    public boolean isPostDeleted() {
        return postDeleted;
    }

    public PostStatus postStatus() {
        return postStatus;
    }

    public long otherUserId() {
        return otherUserId;
    }

    public String otherUsername() {
        return otherUsername;
    }

    public LocalDateTime createdAt() {
        return createdAt;
    }

    public String lastMessage() {
        return lastMessage;
    }

    public LocalDateTime lastMessageAt() {
        return lastMessageAt;
    }

    /** 새 메시지를 보낼 수 있는지. 완료·삭제된 글의 채팅은 읽기 전용(R-20). */
    public boolean isReadOnly() {
        return postDeleted || postStatus == PostStatus.COMPLETED;
    }

    /** 읽기 전용인 이유를 채팅방 상단에 안내한다. 보낼 수 있으면 null. */
    public String readOnlyNotice() {
        if (postDeleted) {
            return "삭제된 게시글의 대화입니다. 기존 메시지만 확인할 수 있습니다.";
        }
        if (postStatus == PostStatus.COMPLETED) {
            return "완료된 게시글의 대화입니다. 새 메시지를 보낼 수 없습니다.";
        }
        return null;
    }

    /** 대화 목록에 한 줄로 보여 줄 미리보기. */
    public String preview() {
        if (lastMessage == null || lastMessage.trim().isEmpty()) {
            return "아직 메시지가 없습니다.";
        }
        String one = lastMessage.replaceAll("\\s+", " ").trim();
        return one.length() <= 28 ? one : one.substring(0, 28) + "…";
    }
}
