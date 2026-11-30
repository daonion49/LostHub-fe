package losthub.model;

import java.time.LocalDateTime;
import java.util.Map;

import losthub.core.Json;

/**
 * 메시지(MessageResponse). 보고서 50쪽: messageId, chatRoomId, senderId, content, sentAt.
 *
 * <p>텍스트만 지원하고 수정·삭제는 없다(UC-05 공통 규칙).
 */
public final class Message {

    private final long messageId;
    private final long chatRoomId;
    private final long senderId;
    private final String senderName;
    private final String content;
    private final LocalDateTime sentAt;

    public Message(long messageId, long chatRoomId, long senderId, String senderName,
                   String content, LocalDateTime sentAt) {
        this.messageId = messageId;
        this.chatRoomId = chatRoomId;
        this.senderId = senderId;
        this.senderName = senderName;
        this.content = content == null ? "" : content;
        this.sentAt = sentAt;
    }

    public static Message fromJson(Map<String, Object> m) {
        return new Message(
                Json.num(m, "messageId", 0),
                Json.num(m, "chatRoomId", 0),
                Json.num(m, "senderId", 0),
                Json.str(m, "senderUsername") != null
                        ? Json.str(m, "senderUsername")
                        : Json.str(m, "senderName"),
                Json.str(m, "content"),
                parse(Json.str(m, "sentAt")));
    }

    private static LocalDateTime parse(String raw) {
        if (raw == null) {
            return LocalDateTime.now();
        }
        try {
            return LocalDateTime.parse(raw.replace(' ', 'T').substring(0, Math.min(19, raw.length())));
        } catch (RuntimeException e) {
            return LocalDateTime.now();
        }
    }

    public long messageId() {
        return messageId;
    }

    public long chatRoomId() {
        return chatRoomId;
    }

    public long senderId() {
        return senderId;
    }

    public String senderName() {
        return senderName;
    }

    public String content() {
        return content;
    }

    /** 서버가 기록한 시각. */
    public LocalDateTime sentAt() {
        return sentAt;
    }

    public boolean isMine(long myUserId) {
        return senderId == myUserId;
    }

    /** 공백만 있는 빈 메시지는 전송을 차단한다(R-17, UC-05 E3). */
    public static boolean isBlank(String content) {
        return content == null || content.trim().isEmpty();
    }
}
