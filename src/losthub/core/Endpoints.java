package losthub.core;

/**
 * 서버 경로를 한 곳에 모아 둔다. 백엔드 API 명세(경로에 /api 접두사 없음)를 따른다.
 *
 * <p>세션은 {@code Authorization: Bearer <sessionId>} 헤더로 보낸다(JWT·쿠키 아님).
 */
public final class Endpoints {

    /** 보호된 요청에 세션 ID 를 실어 보내는 헤더 이름. 값은 "Bearer " + 세션 ID. */
    public static final String AUTH_HEADER = "Authorization";

    public static final String SIGN_UP = "/auth/signup";
    public static final String LOGIN = "/auth/login";
    public static final String LOGOUT = "/auth/logout";

    /** 게시글 검색(GET, 쿼리) / 등록(POST). */
    public static final String POSTS = "/posts";

    /** 내가 등록한 글(GET). */
    public static final String MY_POSTS = "/posts/mine";

    /** 내가 참여 중인 채팅방 목록(GET). */
    public static final String CHAT_ROOMS = "/chat-rooms";

    private Endpoints() {
    }

    public static String post(long postId) {
        return POSTS + "/" + postId;
    }

    public static String complete(long postId) {
        return POSTS + "/" + postId + "/complete";
    }

    /** 게시글 사진 목록(GET) / 올리기(POST, 원본 바이너리). */
    public static String images(long postId) {
        return POSTS + "/" + postId + "/images";
    }

    /** 게시글 기준 채팅방 열기(POST). */
    public static String openChatRoom(long postId) {
        return POSTS + "/" + postId + "/chat-room";
    }

    public static String messages(long chatRoomId) {
        return CHAT_ROOMS + "/" + chatRoomId + "/messages";
    }

    /** 실시간 채팅 연결 경로. 방마다 따로 연결한다. */
    public static String chatSocket(long chatRoomId) {
        return "/ws/chat-rooms/" + chatRoomId;
    }
}
