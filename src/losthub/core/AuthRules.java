package losthub.core;

/**
 * 회원 입력 규칙(R-01). 화면에서 미리 검사하고, 서버에서도 다시 검사한다.
 *
 * <ul>
 *   <li>아이디: 영문·숫자·밑줄 4~20자, 대소문자 구분 없음, 중복 불가(중복은 서버가 판단)
 *   <li>비밀번호: 공백 없는 8~20자
 * </ul>
 */
public final class AuthRules {

    public static final int ID_MIN = 4;
    public static final int ID_MAX = 20;
    public static final int PW_MIN = 8;
    public static final int PW_MAX = 20;

    public static final String ID_HINT = "아이디는 영문·숫자·밑줄 4~20자입니다.";
    public static final String PW_HINT = "비밀번호는 공백 없는 8~20자입니다.";

    private AuthRules() {
    }

    /** 아이디 형식 오류 메시지. 올바르면 null. */
    public static String checkUsername(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "아이디를 입력해 주세요.";
        }
        String v = raw.trim();
        if (v.length() < ID_MIN || v.length() > ID_MAX) {
            return "아이디는 " + ID_MIN + "~" + ID_MAX + "자로 입력해 주세요.";
        }
        if (!v.matches("[A-Za-z0-9_]+")) {
            return "아이디에는 영문·숫자·밑줄(_)만 쓸 수 있습니다.";
        }
        return null;
    }

    /** 비밀번호 형식 오류 메시지. 올바르면 null. */
    public static String checkPassword(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "비밀번호를 입력해 주세요.";
        }
        if (raw.length() < PW_MIN || raw.length() > PW_MAX) {
            return "비밀번호는 " + PW_MIN + "~" + PW_MAX + "자로 입력해 주세요.";
        }
        if (raw.matches(".*\\s.*")) {
            return "비밀번호에는 공백을 쓸 수 없습니다.";
        }
        return null;
    }

    /** 비밀번호 확인 입력이 다를 때의 메시지. 같으면 null. */
    public static String checkPasswordConfirm(String password, String confirm) {
        if (confirm == null || confirm.isEmpty()) {
            return "비밀번호 확인을 입력해 주세요.";
        }
        if (!confirm.equals(password)) {
            return "비밀번호가 서로 다릅니다.";
        }
        return null;
    }

    /** 아이디를 대소문자 구분 없이 정규화한다(UC-01 S1-3). */
    public static String normalize(String username) {
        return username == null ? null : username.trim().toLowerCase();
    }
}
