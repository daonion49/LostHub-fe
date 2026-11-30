package losthub.api;

/**
 * 로그인한 사람 정보. 프로그램을 켜 둔 동안 메모리에만 들고 있음. (파일에 저장하지 않음)
 * TODO(담당 1): 실제 로그인 성공 시 set(...)을 호출하도록 연결. 담당 1의 SessionStore와 합칠 때 이 클래스는 지워도 됨.
 */
public final class Session {

    private Session() { }

    private static long userId = 1;
    private static String userName = "다언";
    private static String sessionId;

    public static void set(long id, String name, String sid) {
        userId = id;
        userName = name;
        sessionId = sid;
    }

    public static void clear() {
        userId = 0;
        userName = null;
        sessionId = null;
    }

    public static long userId() { return userId; }
    public static String userName() { return userName; }
    public static String sessionId() { return sessionId; }
}
