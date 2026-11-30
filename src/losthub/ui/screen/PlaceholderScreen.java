package losthub.ui.screen;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;

import losthub.ui.Nav;
import losthub.ui.Screen;
import losthub.ui.Theme;
import losthub.ui.comp.FlatButton;

/**
 * 아직 붙이지 않은 화면의 자리. 보고서 52쪽 역할 분담에서 팀원(강다언)이 맡은 화면들이다.
 *
 * <p>화면 틀과 이동 경로는 이미 이어져 있으므로, 해당 화면 클래스를 만들어
 * {@link losthub.ui.AppFrame} 에 등록만 하면 교체된다.
 */
public final class PlaceholderScreen implements Screen {

    private final String title;
    private final String heading;
    private final String detail;
    private final JPanel root = new JPanel(new GridBagLayout());

    private PlaceholderScreen(Nav nav, String title, String heading, String detail) {
        this.title = title;
        this.heading = heading;
        this.detail = detail;

        root.setBackground(Theme.BG);
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = 0;
        root.add(card(nav), gc);
    }

    /** MY 페이지 자리(보고서 38쪽 / UC-06). */
    public static PlaceholderScreen myPage(Nav nav) {
        return new PlaceholderScreen(nav, "MY 페이지", "MY 페이지는 준비 중입니다",
                "내가 등록한 글과 내가 연락한 글 목록이 들어갈 자리입니다. (담당: 강다언 / UC-06, R-25~R-27)");
    }

    /** 게시글 등록·수정 화면 자리(보고서 29~30쪽 / UC-02). */
    public static PlaceholderScreen postForm(Nav nav) {
        return new PlaceholderScreen(nav, "글 등록", "게시글 등록 화면은 준비 중입니다",
                "습득물·분실물 등록과 수정 화면이 들어갈 자리입니다. (담당: 강다언 / UC-02, R-04~R-07)");
    }

    private JComponent card(Nav nav) {
        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        Theme.asCard(box, 30);
        box.setPreferredSize(new Dimension(520, 230));

        FlatButton toMain = FlatButton.secondary("메인으로 돌아가기").withHeight(38);
        toMain.addActionListener(e -> nav.showMain());

        javax.swing.JLabel head = Theme.heading(heading);
        javax.swing.JTextArea text = new javax.swing.JTextArea(detail);
        text.setFont(Theme.BODY);
        text.setForeground(Theme.TEXT_SUB);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setEditable(false);
        text.setOpaque(false);

        Theme.alignLeft(head, text, toMain);
        head.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.add(head);
        box.add(Box.createVerticalStrut(10));
        box.add(text);
        box.add(Box.createVerticalStrut(20));
        box.add(toMain);
        return box;
    }

    @Override
    public JComponent component() {
        return root;
    }

    @Override
    public String title() {
        return title;
    }
}
