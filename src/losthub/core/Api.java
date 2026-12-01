package losthub.core;

/**
 * 화면이 쓰는 {@link ApiClient} 하나를 보관하고, 실행 설정을 읽는다.
 *
 * <p>실행 설정(시스템 속성 또는 환경 변수)
 * <ul>
 *   <li>{@code -Dlosthub.server=https://example.up.railway.app} — 서버 주소. 주면 실제 서버에 붙는다.
 *   <li>{@code -Dlosthub.mock=true} — 서버 주소를 줘도 목업 모드로 강제한다.
 * </ul>
 * 아무것도 주지 않으면 DEFAULT_SERVER(배포 서버)에 붙는다. 서버 없이 보려면 -Dlosthub.mock=true. 팀원 백엔드가 준비되면 주소만 넘기면 된다.
 */
public final class Api {

    private static final String DEFAULT_SERVER = "https://losthub-be-production.up.railway.app";

    private static volatile ApiClient client;

    private Api() {
    }

    public static synchronized ApiClient get() {
        if (client == null) {
            client = createFromConfig();
        }
        return client;
    }

    /** 테스트나 모드 전환에서 직접 지정한다. */
    public static synchronized void use(ApiClient newClient) {
        client = newClient;
    }

    private static ApiClient createFromConfig() {
        String server = serverBaseUrl();
        if (isMockForced() || server.isEmpty()) {
            return new MockApiClient();
        }
        return new HttpApiClient(server);
    }

    /** 설정된 서버 주소. 없으면 빈 문자열. */
    public static String serverBaseUrl() {
        String v = setting("losthub.server", "LOSTHUB_SERVER");
        if (v == null || v.trim().isEmpty()) {
            return DEFAULT_SERVER;
        }
        String s = v.trim();
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    public static boolean isMockForced() {
        return "true".equalsIgnoreCase(setting("losthub.mock", "LOSTHUB_MOCK"));
    }

    /** 지금 목업 모드로 돌고 있는지. 상단 바 표시에 쓴다. */
    public static boolean isMockMode() {
        return get() instanceof MockApiClient;
    }

    private static String setting(String property, String envName) {
        String v = System.getProperty(property);
        if (v != null && !v.trim().isEmpty()) {
            return v;
        }
        return System.getenv(envName);
    }
}
