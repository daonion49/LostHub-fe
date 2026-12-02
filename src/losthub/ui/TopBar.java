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
    private DotBox chatsBox;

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
        chatsBox = new DotBox(chats);
        box.add(chatsBox);
        box.add(myPage);
        box.add(who);
        box.add(logout);
        box.setPreferredSize(new Dimension(420, 40));
        return box;
    }

    /** 읽지 않은 새 메시지가 있으면 "채팅" 메뉴 위에 빨간 점을 보여 준다. */
    void setUnread(int count) {
        if (chatsBox != null) {
            chatsBox.setDot(count > 0);
        }
    }

    /** 화면이 바뀔 때 제목과 로그인 사용자 표시를 갱신한다. */
    void refresh(String title) {
        screenTitle.setText(title == null ? "" : title);
        String name = Session.currentUsername();
        who.setText(name == null ? "" : name + " 님");
    }

    /** 버튼 오른쪽 위에 빨간 점을 얹어 그리는 상자. */
    private static final class DotBox extends JPanel {

        private static final long serialVersionUID = 1L;

        private boolean dot;

        DotBox(FlatButton button) {
            super(new BorderLayout());
            setOpaque(false);
            add(button, BorderLayout.CENTER);
        }

        void setDot(boolean on) {
            if (dot != on) {
                dot = on;
                repaint();
            }
        }

        @Override
        public void paint(java.awt.Graphics g) {
            super.paint(g);
            if (dot) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                int d = 10;
                int x = getWidth() - d - 4;
                int y = 3;
                g2.setColor(Color.WHITE);
                g2.fillOval(x - 1, y - 1, d + 2, d + 2);
                g2.setColor(new Color(0xE53935));
                g2.fillOval(x, y, d, d);
                g2.dispose();
            }
        }
    }
}
