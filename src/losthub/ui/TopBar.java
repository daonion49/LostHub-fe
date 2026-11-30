package losthub.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JLabel;
import javax.swing.JPanel;

import losthub.core.Api;
import losthub.core.Session;
import losthub.ui.comp.FlatButton;

/**
 * 모든 화면 위에 놓이는 상단 바. Figma 시안을 따라 녹색 바에 흰 로고를 왼쪽에 두고,
 * 오른쪽에 홈·채팅·MY 메뉴와 로그인한 사용자 이름, 테두리 로그아웃 버튼을 둔다.
 */
final class TopBar extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JLabel who = new JLabel();
    private final JLabel screenTitle = new JLabel();

    TopBar(Nav nav) {
        super(new BorderLayout());
        setOpaque(true);
        setBackground(Theme.PRIMARY);
        setBorder(Theme.pad(14, 28, 14, 28));

        add(left(nav), BorderLayout.WEST);
        add(right(nav), BorderLayout.EAST);
    }

    private JPanel left(Nav nav) {
        JLabel logo = Theme.label("LostHub", Theme.TITLE, Color.WHITE);
        logo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logo.setToolTipText("메인으로 이동");
        logo.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                nav.showMain();
            }
        });

        screenTitle.setFont(Theme.SMALL);
        screenTitle.setForeground(new Color(255, 255, 255, 170));

        JPanel box = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        box.setOpaque(false);
        box.add(logo);
        box.add(screenTitle);
        return box;
    }

    private JPanel right(Nav nav) {
        FlatButton home = FlatButton.nav("홈");
        home.addActionListener(e -> nav.showMain());

        FlatButton chats = FlatButton.nav("채팅");
        chats.addActionListener(e -> nav.showChatList());

        FlatButton myPage = FlatButton.nav("MY");
        myPage.addActionListener(e -> nav.showMyPage());

        FlatButton logout = FlatButton.outlineLight("로그아웃");
        logout.addActionListener(e -> nav.logout());

        who.setFont(Theme.SMALL);
        who.setForeground(new Color(255, 255, 255, 210));

        JPanel box = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        box.setOpaque(false);
        box.add(home);
        box.add(chats);
        box.add(myPage);
        box.add(who);
        box.add(logout);
        box.setPreferredSize(new Dimension(420, 40));
        return box;
    }

    /** 화면이 바뀔 때 제목과 로그인 사용자 표시를 갱신한다. */
    void refresh(String title) {
        screenTitle.setText(title == null ? "" : title);
        String name = Session.currentUsername();
        String target = Api.isMockMode() ? "  ·  목업 모드" : "";
        who.setText(name == null ? "" : name + " 님" + target);
    }
}
