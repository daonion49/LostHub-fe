package losthub.core;

/**
 * 서버 경로를 한 곳에 모아 둔다. 백엔드(고준희·최준서)가 정한 경로와 다르면 이 파일만 고치면 된다.
 *
 * <p>세션은 {@link #SESSION_HEADER} 헤더로 보낸다. WebSocket 연결에서는 쿼리로 함께 보낸다.
 */
public final class Endpoints {

    /** 보호된 요청에 세션 ID 를 실어 보내는 헤더 이름. */
    public static final String SESSION_HEADER = "X-Session-Id";

    public static final String SIGN_UP = "/api/auth/signup";
    public static final String LOGIN = "/api/auth/login";
    public static final String LOGOUT = "/api/auth/logout";

    /** 게시글 검색(쿼리 파라미터로 조건 전달). */
    public static final String POSTS = "/api/posts";

    /** 채팅방 목록 조회(GET) / 채팅방 열기(POST). */
    public static final String CHAT_ROOMS = "/api/chats";

    /** 실시간 채팅 연결 경로. */
    public static final String CHAT_SOCKET = "/ws/chat";

    private Endpoints() {
    }

    public static String post(long postId) {
        return POSTS + "/" + postId;
    }

    /** 게시글의 사진 목록(GET). */
    public static String images(long postId) {
        return POSTS + "/" + postId + "/images";
    }

    public static String messages(long chatRoomId) {
        return CHAT_ROOMS + "/" + chatRoomId + "/messages";
    }
}
