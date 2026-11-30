package losthub.ui.comp;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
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

import losthub.model.Post;
import losthub.ui.Theme;

/**
 * 구역(습득물/분실물)으로 나눠 카드를 보여 주는 목록. 하나의 스크롤 안에 구역 제목과 카드를 쌓는다.
 *
 * <p>검색 결과 화면에서 쓴다(R-11: 습득물과 분실물 구역으로 구분하여 최신순 정렬).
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
        body.setBorder(Theme.pad(2));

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

    /** 한 구역. */
    public static final class Section {
        private final String title;
        private final List<Post> posts;
        private final String emptyText;

        public Section(String title, List<Post> posts, String emptyText) {
            this.title = title;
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

    /**
     * 구역들을 그린다. 모든 구역이 비어 있으면 결과 없음 안내만 보여 준다(R-12).
     */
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
            body.add(sectionHeader(section));
            body.add(Box.createVerticalStrut(8));
            if (section.posts.isEmpty()) {
                body.add(sectionEmpty(section.emptyText));
                body.add(Box.createVerticalStrut(16));
                continue;
            }
            for (Post p : section.posts) {
                PostCard card = new PostCard(p, onCardClick);
                card.setAlignmentX(Component.LEFT_ALIGNMENT);
                body.add(card);
                body.add(Box.createVerticalStrut(10));
            }
            body.add(Box.createVerticalStrut(8));
        }
        body.revalidate();
        body.repaint();
        // 배치가 끝난 뒤에 맨 위로 올린다.
        javax.swing.SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(0));
    }

    private JPanel sectionHeader(Section section) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(Theme.label(section.title, Theme.H1, Theme.TEXT), BorderLayout.WEST);
        row.add(Theme.sub(section.size() + "건"), BorderLayout.EAST);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        row.setBorder(Theme.pad(4, 2, 4, 2));
        return row;
    }

    private JLabel sectionEmpty(String text) {
        JLabel label = new JLabel(text == null ? "결과가 없습니다." : text, SwingConstants.LEFT);
        label.setFont(Theme.SMALL);
        label.setForeground(Theme.TEXT_FAINT);
        label.setBorder(Theme.pad(14, 6, 14, 6));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        return label;
    }

    private void notice(String message, java.awt.Color color) {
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
}
