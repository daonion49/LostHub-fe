package losthub.core;

/**
 * 로그인 세션 보관. 보고서 7쪽 인증 공통 규칙:
 * 세션 ID 는 실행 중 메모리에만 보관하고 로컬 파일에 저장하지 않는다.
 * 프로그램을 다시 실행하면 이전 로그인 상태를 쓰지 않고 다시 로그인한다(UC-01 A1).
 */
public final class Session {

    private static volatile Session current;

    private final String sessionId;
    private final long userId;
    private final String username;

    public Session(String sessionId, long userId, String username) {
        this.sessionId = sessionId;
        this.userId = userId;
        this.username = username;
    }

    public static Session fromJson(java.util.Map<String, Object> m) {
        return new Session(
                Json.str(m, "sessionId"),
                Json.num(m, "userId", 0),
                Json.str(m, "username"));
    }

    /** 로그인된 세션. 없으면 null. */
    public static Session current() {
        return current;
    }

    public static void set(Session session) {
        current = session;
    }

    /** 로그아웃 또는 세션 만료 시 지운다(UC-01 S2, E4). */
    public static void clear() {
        current = null;
    }

    public static boolean isLoggedIn() {
        return current != null && current.sessionId != null;
    }

    /** 현재 세션 ID. 없으면 null. */
    public static String currentId() {
        Session s = current;
        return s == null ? null : s.sessionId;
    }

    /** 현재 로그인한 사용자 ID. 없으면 0. */
    public static long currentUserId() {
        Session s = current;
        return s == null ? 0 : s.userId;
    }

    public static String currentUsername() {
        Session s = current;
        return s == null ? null : s.username;
    }

    public String sessionId() {
        return sessionId;
    }

    public long userId() {
        return userId;
    }

    public String username() {
        return username;
    }
}
