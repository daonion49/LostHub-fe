package losthub.ui.my;

import losthub.api.Api;
import losthub.api.Session;
import losthub.model.Post;
import losthub.ui.Navigator;
import losthub.ui.common.Async;
import losthub.ui.common.Popups;
import losthub.ui.common.PostCard;
import losthub.ui.common.RoundedButton;
import losthub.ui.common.RoundedPanel;
import losthub.ui.common.ScrollPanel;
import losthub.ui.common.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * MY 페이지 (Figma 8). 프로필 + 두 개 탭("내가 등록한 물건", "내가 연락한 물건") + 카드 목록.
 * 완료된 글은 별도 탭 없이 같은 목록에서 흐리게 보여줌.
 *
 * 서버 담당에게 필요한 목록 두 가지: 내가 등록한 글 / 내가 연락한 글 (ApiClient 참고)
 */
public class MyPagePanel extends JPanel {

    private static final int CARD_W = 285;
    private static final int GAP = 20;

    private final Navigator nav;
    private final ScrollPanel content = new ScrollPanel(new BorderLayout());

    private List<Post> mine = new ArrayList<>();
    private List<Post> contacted = new ArrayList<>();
    private int tab = 0; // 0 = 내가 등록한 물건, 1 = 내가 연락한 물건

    private JPanel gridHolder;
    private JPanel grid;
    private TabButton tab0;
    private TabButton tab1;

    /** 서버에서 목록을 받아 와서 보여줌. */
    public MyPagePanel(Navigator nav) {
        this(nav, null, null);
        load();
    }

    /** 이미 가진 목록을 보여줌. (테스트·캡처용) */
    public MyPagePanel(Navigator nav, List<Post> mine, List<Post> contacted) {
        this.nav = nav;
        setLayout(new BorderLayout());
        setBackground(Theme.BG);
        add(content.wrap(), BorderLayout.CENTER);
        if (mine != null) {
            this.mine = mine;
            this.contacted = contacted == null ? Collections.emptyList() : contacted;
            build();
        }
    }

    private void load() {
        JLabel loading = new JLabel("불러오는 중…", JLabel.CENTER);
        loading.setFont(Theme.regular(14));
        loading.setForeground(Theme.SUB);
        content.removeAll();
        content.add(loading, BorderLayout.CENTER);
        Async.run(() -> {
            List<List<Post>> both = new ArrayList<>();
            both.add(Api.get().getMyPosts());
            both.add(Api.get().getContactedPosts());
            return both;
        }, both -> {
            mine = both.get(0);
            contacted = both.get(1);
            build();
        }, e -> Popups.handle(this, e, this::load, nav));
    }

    // ---------------- 화면 그리기 ----------------

    private void build() {
        JPanel page = new JPanel();
        page.setOpaque(false);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBorder(BorderFactory.createEmptyBorder(32, 40, 40, 40));

        page.add(left(buildProfile()));
        page.add(Box.createVerticalStrut(24));
        page.add(left(buildTabs()));
        page.add(Box.createVerticalStrut(24));

        grid = new JPanel();
        grid.setOpaque(false);
        gridHolder = new JPanel(new BorderLayout());
        gridHolder.setOpaque(false);
        gridHolder.add(grid, BorderLayout.NORTH);
        gridHolder.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                relayoutGrid();
            }
        });
        page.add(left(gridHolder));

        content.removeAll();
        content.add(page, BorderLayout.NORTH);
        fillGrid();
        content.revalidate();
        content.repaint();
    }

    private JComponent buildProfile() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(20, 0), Theme.WHITE, Theme.SAND, 16);
        card.shadow();
        card.setBorder(BorderFactory.createEmptyBorder(21, 25, 21, 25));
        card.setPreferredSize(new Dimension(10, 102));
        card.setMaximumSize(new Dimension(Short.MAX_VALUE, 102));

        String name = Session.userName() == null ? "" : Session.userName();
        card.add(new Avatar(name.isEmpty() ? "?" : name.substring(0, 1)), BorderLayout.WEST);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(Box.createVerticalGlue());
        JLabel n = new JLabel(name + " 님");
        n.setFont(Theme.bold(20));
        n.setForeground(Theme.INK);
        n.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel s = new JLabel("등록한 글 " + mine.size() + "개 · 연락한 글 " + contacted.size() + "개");
        s.setFont(Theme.regular(13));
        s.setForeground(Theme.SUB);
        s.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(n);
        text.add(Box.createVerticalStrut(2));
        text.add(s);
        text.add(Box.createVerticalGlue());
        card.add(text, BorderLayout.CENTER);

        RoundedButton logout = new RoundedButton("로그아웃", RoundedButton.Style.OUTLINE, 13).radius(10).size(86, 40);
        logout.addActionListener(e -> nav.logout());
        JPanel east = new JPanel(new java.awt.GridBagLayout());
        east.setOpaque(false);
        east.add(logout);
        card.add(east, BorderLayout.EAST);
        return card;
    }

    private JComponent buildTabs() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(0, -8, 0, 0));
        tab0 = new TabButton("내가 등록한 물건 (" + mine.size() + ")");
        tab1 = new TabButton("내가 연락한 물건 (" + contacted.size() + ")");
        tab0.addActionListener(e -> selectTab(0));
        tab1.addActionListener(e -> selectTab(1));
        row.add(tab0);
        row.add(tab1);
        updateTabs();
        row.setMaximumSize(new Dimension(Short.MAX_VALUE, 43));
        row.setPreferredSize(new Dimension(10, 43));
        return row;
    }

    private void selectTab(int t) {
        tab = t;
        updateTabs();
        fillGrid();
    }

    private void updateTabs() {
        tab0.setOn(tab == 0);
        tab1.setOn(tab == 1);
    }

    private void fillGrid() {
        grid.removeAll();
        List<Post> list = tab == 0 ? mine : contacted;
        if (list.isEmpty()) {
            grid.setLayout(new BorderLayout());
            JLabel empty = new JLabel(tab == 0 ? "아직 등록한 글이 없어요" : "아직 연락한 글이 없어요", JLabel.CENTER);
            empty.setFont(Theme.regular(14));
            empty.setForeground(Theme.SUB);
            empty.setBorder(BorderFactory.createEmptyBorder(60, 0, 60, 0));
            grid.add(empty, BorderLayout.CENTER);
        } else {
            grid.setLayout(new GridLayout(0, columns(), GAP, GAP));
            for (Post p : list) {
                PostCard c = new PostCard(p, post -> nav.showPostDetail(post.id));
                grid.add(c);
                if (!p.imageUrls.isEmpty()) {
                    Async.run(() -> Api.get().fetchImage(p.imageUrls.get(0)), img -> c.setPhoto(img), e -> { });
                }
            }
        }
        grid.revalidate();
        grid.repaint();
    }

    private int columns() {
        int w = gridHolder == null ? 0 : gridHolder.getWidth();
        if (w <= 0) {
            return 4;
        }
        return Math.max(1, (w + GAP) / (CARD_W + GAP));
    }

    private void relayoutGrid() {
        if (grid.getLayout() instanceof GridLayout) {
            int cols = columns();
            GridLayout gl = (GridLayout) grid.getLayout();
            if (gl.getColumns() != cols) {
                grid.setLayout(new GridLayout(0, cols, GAP, GAP));
                grid.revalidate();
            }
        }
    }

    private static JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    // ---------------- 작은 부품 ----------------

    /** 동그란 프로필(이름 첫 글자). */
    private static final class Avatar extends JComponent {
        private final String letter;

        Avatar(String letter) {
            this.letter = letter;
            setPreferredSize(new Dimension(60, 60));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int d = Math.min(getWidth(), getHeight());
            g2.setColor(Theme.GREEN);
            g2.fillOval(0, (getHeight() - d) / 2, d, d);
            g2.setColor(Theme.WHITE);
            g2.setFont(Theme.bold(24));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(letter, (getWidth() - fm.stringWidth(letter)) / 2,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /** 알약 모양 탭 버튼. 선택되면 초록 바탕 + 흰 글자. */
    private static final class TabButton extends JButton {
        private boolean on;

        TabButton(String text) {
            super(text);
            setFont(Theme.bold(14));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            FontMetrics fm = getFontMetrics(getFont());
            setPreferredSize(new Dimension(fm.stringWidth(text) + 36, 41));
        }

        void setOn(boolean on) {
            this.on = on;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            if (on) {
                g2.setColor(Theme.GREEN);
                g2.fill(new RoundRectangle2D.Float(0, 0, w, h, h, h));
            } else {
                g2.setColor(Theme.WHITE);
                g2.fill(new RoundRectangle2D.Float(0, 0, w, h, h, h));
                g2.setColor(Theme.SAND);
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, h, h));
            }
            g2.setColor(on ? Theme.WHITE : Theme.INK);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(getText(), (w - fm.stringWidth(getText())) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
