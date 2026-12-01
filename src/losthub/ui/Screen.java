package losthub.ui;

import javax.swing.JComponent;

/**
 * 한 화면. {@link AppFrame} 이 카드로 바꿔 끼운다.
 */
public interface Screen {

    /** 화면 본체. */
    JComponent component();

    /** 상단 바에 보여 줄 제목. */
    default String title() {
        return "LostHub";
    }

    /** 상단 바를 띄울지. 로그인·회원가입 화면은 false. */
    default boolean showsTopBar() {
        return true;
    }

    /** 이 화면으로 들어올 때. 목록을 다시 불러오는 자리다. */
    default void onShow() {
    }

    /** 이 화면에서 나갈 때. 연결 정리에 쓴다. */
    default void onHide() {
    }
}
