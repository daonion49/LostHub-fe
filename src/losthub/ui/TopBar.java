package losthub.ui;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;

import losthub.core.Api;
import losthub.core.Session;
import losthub.model.PostType;
import losthub.ui.comp.FlatButton;
import losthub.ui.comp.HintTextField;

/**
 * 모든 화면 위에 놓이는 상단 바. 로고(메인으로), 검색칸, 등록·대화·MY·로그아웃 버튼을 담는다.
 *
 * <p>검색칸에서 엔터를 누르거나 검색 버튼을 누르면 검색 결과 화면으로 간다(R-09).
 */
final class TopBar extends JPanel {

    private static final long serialVersionUID = 1L;

    private final Nav nav;
    private final HintTextField search = new HintTextField("물품명·특징·설명으로 검색", 24);
    private final JLabel who = Theme.sub("");
    private final JLabel screenTitle = Theme.label("", Theme.H2, Theme.TEXT_SUB);

    TopBar(Nav nav) {
        super(new BorderLayout());
        this.nav = nav;
        setBackground(Theme.SURFACE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                Theme.pad(10, 18, 10, 18)));

        add(left(), BorderLayout.WEST);
        add(center(), BorderLayout.CENTER);
        add(right(), BorderLayout.EAST);
    }

    private JPanel left() {
        JLabel logo = Theme.label("LostHub", Theme.TITLE, Theme.PRIMARY);
        logo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logo.setToolTipText("메인으로 이동");
        logo.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                nav.showMain();
            }
        });

        JPanel box = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        box.setOpaque(false);
        box.add(logo);
        box.add(screenTitle);
        return box;
    }

    private JPanel center() {
        search.withHeight(36);
        FlatButton go = FlatButton.primary("검색").withHeight(36);
        go.addActionListener(e -> submitSearch());
        search.addActionListener(e -> submitSearch());

        JPanel box = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        box.setOpaque(false);
        box.add(search);
        box.add(go);
        return box;
    }

    private JPanel right() {
        FlatButton register = FlatButton.secondary("글 등록").withHeight(34);
        register.addActionListener(e -> nav.showPostForm(PostType.FOUND));

        FlatButton chats = FlatButton.secondary("대화").withHeight(34);
        chats.addActionListener(e -> nav.showChatList());

        FlatButton myPage = FlatButton.secondary("MY").withHeight(34);
        myPage.addActionListener(e -> nav.showMyPage());

        FlatButton logout = FlatButton.ghost("로그아웃").withHeight(34);
        logout.addActionListener(e -> nav.logout());

        JPanel box = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        box.setOpaque(false);
        box.add(who);
        box.add(Box.createHorizontalStrut(4));
        box.add(register);
        box.add(chats);
        box.add(myPage);
        box.add(logout);
        box.setPreferredSize(new Dimension(420, 40));
        return box;
    }

    private void submitSearch() {
        nav.showSearch(search.value());
    }

    /** 화면이 바뀔 때 제목과 로그인 사용자 표시를 갱신한다. */
    void refresh(String title) {
        screenTitle.setText(title == null ? "" : title);
        String name = Session.currentUsername();
        String target = Api.isMockMode() ? "  ·  목업 모드" : "";
        who.setText(name == null ? "" : name + " 님" + target);
    }

    /** 검색칸 내용을 외부에서 맞춘다(검색 결과 화면으로 들어올 때). */
    void setKeyword(String keyword) {
        search.setText(keyword == null ? "" : keyword);
    }
}
