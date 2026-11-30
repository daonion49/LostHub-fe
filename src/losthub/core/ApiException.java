package losthub.core;

/**
 * 서버 요청 실패. 화면에서는 안내창으로 보여 준다(보고서 40쪽 ⑨ 서버 연결 또는 요청 실패).
 */
public class ApiException extends Exception {

    private static final long serialVersionUID = 1L;

    private final int statusCode;
    private final String code;

    public ApiException(String message) {
        this(0, null, message, null);
    }

    public ApiException(String message, Throwable cause) {
        this(0, null, message, cause);
    }

    public ApiException(int statusCode, String code, String message, Throwable cause) {
        super(message == null ? "요청을 처리하지 못했습니다." : message, cause);
        this.statusCode = statusCode;
        this.code = code;
    }

    /** HTTP 상태 코드. 연결 자체가 실패하면 0. */
    public int statusCode() {
        return statusCode;
    }

    /** 서버가 보낸 오류 코드. 없으면 null. */
    public String code() {
        return code;
    }

    /** 세션이 없거나 만료된 경우(R-03, UC-01 E4). 재로그인을 요구한다. */
    public boolean isUnauthorized() {
        return statusCode == 401 || statusCode == 403
                || "SESSION_EXPIRED".equals(code) || "UNAUTHORIZED".equals(code);
    }

    /** 서버에 닿지 못한 경우. 연결 실패 안내에 쓴다. */
    public boolean isNetworkFailure() {
        return statusCode == 0;
    }
}
