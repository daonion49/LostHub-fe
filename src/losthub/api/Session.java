package losthub.api;

/**
 * 로그인한 사람 정보. 프로그램을 켜 둔 동안 메모리에만 들고 있음. (파일에 저장하지 않음)
 * TODO(담당 1): 실제 로그인 성공 시 set(...)을 호출하도록 연결. 담당 1의 SessionStore와 합칠 때 이 클래스는 지워도 됨.
 */
public final class Session {

    private Session() { }

    // 합치면서 세션을 한 곳에서만 들고 있도록 바꿨다. 실제 값은 losthub.core.Session 에 있고
    // 여기서는 읽어 오기만 한다 — 로그인·로그아웃 때 두 군데를 맞출 필요가 없다.

    /** 남겨 둔 자리. 세션은 {@link losthub.core.Session} 이 가지고 있다. */
    public static void set(long id, String name, String sid) {
        // 아무것도 하지 않는다. 로그인은 losthub.core.Session 이 맡는다.
    }

    public static void clear() {
        losthub.core.Session.clear();
    }

    public static long userId() { return losthub.core.Session.currentUserId(); }

    public static String userName() { return losthub.core.Session.currentUsername(); }

    public static String sessionId() { return losthub.core.Session.currentId(); }
}
