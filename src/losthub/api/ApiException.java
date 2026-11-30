package losthub.api;

/** 서버 통신 중 생길 수 있는 문제. 종류에 따라 화면이 보여줄 팝업이 달라짐. */
public class ApiException extends Exception {

    public enum Kind {
        NETWORK,          // 서버에 연결할 수 없음            → 팝업 ⑨
        SESSION_EXPIRED,  // 로그인 만료                       → 팝업 ⑩
        NOT_FOUND,        // 삭제됐거나 없는 게시글            → 팝업 ⑪
        INVALID,          // 입력값이 서버 검사에 걸림
        SERVER            // 그 밖의 서버 오류
    }

    public final Kind kind;

    public ApiException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }
}
