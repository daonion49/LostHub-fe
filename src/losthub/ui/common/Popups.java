package losthub.ui.common;

import losthub.api.ApiException;
import losthub.ui.Navigator;

import java.awt.Component;
import java.util.ArrayList;
import java.util.List;

/**
 * Figma 15번 "경고·안내 팝업" 11종 모음.
 * 화면에서는 한 줄로 부르면 됨.  예) Popups.titleMissing(this);   if (Popups.confirmDelete(this)) { ... }
 * ①②③⑧은 담당 1(로그인·회원가입·채팅) 화면에서 쓰지만, 한곳에 모아 두려고 같이 만들어 뒀음.
 */
public final class Popups {

    private Popups() { }

    // ---- 문구 (Figma 15번과 같게) ----
    public static Popup.Spec loginFailed() {
        return Popup.Spec.info("로그인할 수 없어요", "아이디 또는 비밀번호가 일치하지 않습니다.");
    }

    public static Popup.Spec idDuplicate() {
        return Popup.Spec.info("사용할 수 없는 아이디예요", "이미 사용 중인 아이디입니다. 다른 아이디를 입력해 주세요.");
    }

    public static Popup.Spec signupFormat() {
        return Popup.Spec.info("입력 형식을 확인해 주세요",
                "아이디는 4~20자 영문·숫자·밑줄, 비밀번호는 공백 없는 8~20자로 입력해 주세요.");
    }

    public static Popup.Spec titleMissing() {
        return Popup.Spec.info("물품명을 입력해 주세요", "물품명은 꼭 필요한 항목이에요.");
    }

    public static Popup.Spec photoLimit() {
        return Popup.Spec.info("사진을 첨부할 수 없어요", "사진은 JPG·PNG, 최대 3장, 장당 5MB까지 첨부할 수 있어요.");
    }

    public static Popup.Spec confirmComplete() {
        return Popup.Spec.confirm("반환·회수가 실제로 완료되었나요?",
                "완료 처리 후에는 게시글을 다시 진행 중으로 변경할 수 없으며, 모든 채팅방에서 새 메시지를 보낼 수 없습니다.",
                "완료 처리", false);
    }

    public static Popup.Spec confirmDelete() {
        return Popup.Spec.confirm("게시글을 삭제하시겠습니까?",
                "삭제된 게시글은 검색 및 게시글 목록에 표시되지 않으며, 기존 채팅은 읽기 전용으로 유지됩니다.",
                "삭제", true);
    }

    public static Popup.Spec emptyMessage() {
        return Popup.Spec.info("메시지를 입력해 주세요", "빈 메시지는 보낼 수 없어요.");
    }

    public static Popup.Spec serverUnreachable() {
        return Popup.Spec.retry("서버에 연결할 수 없어요", "잠시 후 다시 시도해 주세요.");
    }

    public static Popup.Spec sessionExpired() {
        return Popup.Spec.info("로그인이 만료되었어요", "다시 로그인해 주세요.");
    }

    public static Popup.Spec postNotFound() {
        return Popup.Spec.info("게시글을 찾을 수 없어요", "삭제되었거나 존재하지 않는 게시글입니다.");
    }

    /** 15번 화면처럼 11종을 번호 순서대로 나열 (캡처·확인용). */
    public static List<Popup.Spec> all() {
        List<Popup.Spec> l = new ArrayList<>();
        l.add(loginFailed());
        l.add(idDuplicate());
        l.add(signupFormat());
        l.add(titleMissing());
        l.add(photoLimit());
        l.add(confirmComplete());
        l.add(confirmDelete());
        l.add(emptyMessage());
        l.add(serverUnreachable());
        l.add(sessionExpired());
        l.add(postNotFound());
        return l;
    }

    // ---- 띄우는 방법 ----
    public static void loginFailed(Component p) { Popup.show(p, loginFailed()); }

    public static void idDuplicate(Component p) { Popup.show(p, idDuplicate()); }

    public static void signupFormat(Component p) { Popup.show(p, signupFormat()); }

    public static void titleMissing(Component p) { Popup.show(p, titleMissing()); }

    public static void photoLimit(Component p) { Popup.show(p, photoLimit()); }

    public static void emptyMessage(Component p) { Popup.show(p, emptyMessage()); }

    public static void sessionExpired(Component p) { Popup.show(p, sessionExpired()); }

    public static void postNotFound(Component p) { Popup.show(p, postNotFound()); }

    /** 완료 처리 확인. "완료 처리"를 누르면 true. */
    public static boolean confirmComplete(Component p) { return Popup.show(p, confirmComplete()) == 1; }

    /** 삭제 확인. "삭제"를 누르면 true. */
    public static boolean confirmDelete(Component p) { return Popup.show(p, confirmDelete()) == 1; }

    /** 서버 연결 실패. "다시 시도"를 누르면 true. */
    public static boolean serverUnreachable(Component p) { return Popup.show(p, serverUnreachable()) == 1; }

    /**
     * 서버 통신 실패를 종류에 맞는 팝업으로 보여주는 공통 처리.
     * retry: "다시 시도"를 눌렀을 때 다시 실행할 일 (없으면 null)
     * nav:   로그인 만료/글 없음일 때 화면을 옮기는 데 사용 (없으면 null)
     */
    public static void handle(Component parent, ApiException e, Runnable retry, Navigator nav) {
        switch (e.kind) {
            case NETWORK:
                if (serverUnreachable(parent) && retry != null) {
                    retry.run();
                }
                break;
            case SESSION_EXPIRED:
                sessionExpired(parent);
                if (nav != null) {
                    nav.showLogin();
                }
                break;
            case NOT_FOUND:
                postNotFound(parent);
                if (nav != null) {
                    nav.goBack();
                }
                break;
            default:
                String m = e.getMessage();
                Popup.show(parent, Popup.Spec.info("문제가 생겼어요",
                        m == null || m.isBlank() ? "잠시 후 다시 시도해 주세요." : m));
        }
    }
}
