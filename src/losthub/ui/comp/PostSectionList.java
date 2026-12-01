package losthub.ui.comp;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import losthub.model.Post;
import losthub.ui.Theme;

/**
 * 구역(습득물/분실물)으로 나눠 카드를 보여 주는 목록. Figma '3 검색 결과' 시안처럼
 * 각 구역을 색 테두리 상자로 감싸고, 배지와 안내 문구를 함께 둔다(R-11).
 */
public final class PostSectionList extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JPanel body = new JPanel();
    private final JScrollPane scroll;
    private final Consumer<Post> onCardClick;

    public PostSectionList(Consumer<Post> onCardClick) {
        super(new BorderLayout());
        this.onCardClick = onCardClick;
        setOpaque(false);

        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(body, BorderLayout.NORTH);

        scroll = new JScrollPane(holder);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
    }

    /** 한 구역. 배지 글자와 테두리 색이 구역마다 다르다. */
    public static final class Section {
        private final String badge;
        private final String title;
        private final String hint;
        private final Color tone;
        private final List<Post> posts;
        private final String emptyText;

        public Section(String badge, String title, String hint, Color tone,
                       List<Post> posts, String emptyText) {
            this.badge = badge;
            this.title = title;
            this.hint = hint;
            this.tone = tone;
            this.posts = posts == null ? new ArrayList<>() : posts;
            this.emptyText = emptyText;
        }

        public int size() {
            return posts.size();
        }
    }

    public void showLoading() {
        notice("불러오는 중입니다…", Theme.TEXT_SUB);
    }

    public void showError(String message) {
        notice(message, Theme.DANGER);
    }

    /** 구역들을 그린다. 모든 구역이 비어 있으면 결과 없음 안내만 보여 준다(R-12). */
    public void setSections(List<Section> sections, String emptyMessage) {
        body.removeAll();
        int total = 0;
        for (Section s : sections) {
            total += s.size();
        }
        if (total == 0) {
            notice(emptyMessage, Theme.TEXT_SUB);
            return;
        }
        for (Section section : sections) {
            body.add(sectionBox(section));
            body.add(Box.createVerticalStrut(16));
        }
        body.revalidate();
        body.repaint();
        SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(0));
    }

    /** 구역 하나를 색 테두리 상자로 감싼다. */
    private JPanel sectionBox(Section section) {
        JPanel box = new RoundBox(section.tone);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(Theme.pad(14, 16, 16, 16));
        box.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel head = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        head.setOpaque(false);
        head.add(new Badge(section.badge, section.tone, Color.WHITE));
        head.add(Theme.label(section.title + " " + section.size() + "건", Theme.H1, Theme.TEXT));
        head.add(Theme.label(section.hint, Theme.SMALL, Theme.TEXT_SUB));
        head.setAlignmentX(Component.LEFT_ALIGNMENT);
        head.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        box.add(head);
        box.add(Box.createVerticalStrut(8));

        if (section.posts.isEmpty()) {
            JLabel empty = Theme.label(section.emptyText, Theme.SMALL, Theme.TEXT_FAINT);
            empty.setAlignmentX(Component.LEFT_ALIGNMENT);
            empty.setBorder(Theme.pad(10, 4, 10, 4));
            box.add(empty);
        } else {
            JPanel grid = new JPanel(new WrapLayout(WrapLayout.LEFT, 16, 16));
            grid.setOpaque(false);
            for (Post p : section.posts) {
                grid.add(new PostCard(p, onCardClick));
            }
            grid.setAlignmentX(Component.LEFT_ALIGNMENT);
            box.add(grid);
        }
        return box;
    }

    private void notice(String message, Color color) {
        body.removeAll();
        JLabel label = new JLabel(message, SwingConstants.CENTER);
        label.setFont(Theme.BODY);
        label.setForeground(color);
        label.setBorder(Theme.pad(56, 12, 56, 12));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));
        label.setPreferredSize(new Dimension(600, 160));
        body.add(label);
        body.revalidate();
        body.repaint();
    }

    /** 구역을 감싸는 둥근 테두리 상자. */
    private static final class RoundBox extends JPanel {

        private static final long serialVersionUID = 1L;

        private final Color tone;

        RoundBox(Color tone) {
            this.tone = tone;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(255, 255, 255, 120));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
            g2.setColor(new Color(tone.getRed(), tone.getGreen(), tone.getBlue(), 140));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 20, 20);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
