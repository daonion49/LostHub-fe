package losthub.ui;

import java.awt.Component;

import javax.swing.JOptionPane;

/**
 * 경고와 안내 팝업. 보고서 39~40쪽 '안내창의 표시 조건' 표에 맞춘 창구다.
 */
public final class Dialogs {

    private Dialogs() {
    }

    /** 단순 안내. */
    public static void info(Component owner, String message) {
        JOptionPane.showMessageDialog(owner, message, "안내", JOptionPane.INFORMATION_MESSAGE);
    }

    /** 입력 오류·로그인 실패 등 오류 안내(①②③④⑤⑧⑨⑩⑪). */
    public static void error(Component owner, String message) {
        JOptionPane.showMessageDialog(owner, message, "확인해 주세요", JOptionPane.WARNING_MESSAGE);
    }

    /**
     * 예/아니오 확인창(⑥ 완료 처리 확인, ⑦ 삭제 확인).
     *
     * @return 사용자가 확정했으면 true. 취소하면 false 이고 기존 상태를 그대로 둔다.
     */
    public static boolean confirm(Component owner, String title, String message, String yesLabel) {
        Object[] options = {yesLabel, "취소"};
        int chosen = JOptionPane.showOptionDialog(owner, message, title,
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, options, options[1]);
        return chosen == 0;
    }

    /** 세션 만료 안내(⑩). */
    public static void sessionExpired(Component owner) {
        JOptionPane.showMessageDialog(owner,
                "세션이 만료되었습니다. 다시 로그인해 주세요.",
                "다시 로그인", JOptionPane.WARNING_MESSAGE);
    }
}
