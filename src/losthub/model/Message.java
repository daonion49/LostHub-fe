package losthub.model;

import java.time.LocalDateTime;
import java.util.Map;

import losthub.core.Json;

/**
 * 메시지 한 건(MessageResponse). 보고서 50쪽: messageId, chatRoomId, senderId, content, sentAt.
 *
 * <p>텍스트만 지원하고 수정·삭제는 없다(UC-05 공통 규칙).
 * {@link Post} 와 같이 공개 필드를 직접 읽고 쓰는 데이터 상자다.
 */
public class Message {

    public long messageId;
    public long chatRoomId;
    public long senderId;
    public String senderName;
    public String content = "";
    public LocalDateTime sentAt;

    public Message() {
    }

    /** 목업과 화면에서 쉽게 만들기 위한 생성자. */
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
        Message msg = new Message();
        msg.messageId = Json.num(m, "messageId", 0);
        msg.chatRoomId = Json.num(m, "chatRoomId", 0);
        msg.senderId = Json.num(m, "senderId", 0);
        msg.senderName = Json.str(m, "senderUsername") != null
                ? Json.str(m, "senderUsername")
                : Json.str(m, "senderName");
        String text = Json.str(m, "content");
        msg.content = text == null ? "" : text;
        msg.sentAt = parse(Json.str(m, "sentAt"));
        return msg;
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

    public boolean isMine(long myUserId) {
        return senderId == myUserId;
    }

    /** 공백만 있는 빈 메시지는 전송을 차단한다(R-17, UC-05 E3). */
    public static boolean isBlank(String content) {
        return content == null || content.trim().isEmpty();
    }
}
