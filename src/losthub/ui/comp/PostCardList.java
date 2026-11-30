package losthub.ui.comp;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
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
 * 게시글 카드를 세로로 쌓아 보여 주는 목록.
 *
 * <p>결과가 없으면 안내 문구를 보여 준다(R-12).
 */
public final class PostCardList extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JPanel items = new JPanel();
    private final JScrollPane scroll;
    private final Consumer<Post> onCardClick;

    public PostCardList(Consumer<Post> onCardClick) {
        super(new BorderLayout());
        this.onCardClick = onCardClick;
        setOpaque(false);

        items.setOpaque(false);
        items.setLayout(new BoxLayout(items, BoxLayout.Y_AXIS));
        items.setBorder(Theme.pad(2, 2, 2, 2));

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(items, BorderLayout.NORTH);

        scroll = new JScrollPane(holder);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
    }

    /** 불러오는 중 안내. */
    public void showLoading() {
        replaceWithNotice("불러오는 중입니다…", Theme.TEXT_SUB);
    }

    /** 결과 없음 안내(R-12). */
    public void showEmpty(String message) {
        replaceWithNotice(message, Theme.TEXT_SUB);
    }

    /** 조회 실패 안내(UC-03 E2). */
    public void showError(String message) {
        replaceWithNotice(message, Theme.DANGER);
    }

    /** 카드 목록을 갈아 끼운다. 비어 있으면 결과 없음 안내를 보여 준다. */
    public void setPosts(List<Post> posts, String emptyMessage) {
        items.removeAll();
        if (posts == null || posts.isEmpty()) {
            showEmpty(emptyMessage);
            return;
        }
        for (Post p : posts) {
            PostCard card = new PostCard(p, onCardClick);
            card.setAlignmentX(Component.LEFT_ALIGNMENT);
            items.add(card);
            items.add(Box.createVerticalStrut(10));
        }
        items.revalidate();
        items.repaint();
        // 배치가 끝난 뒤에 맨 위로 올린다.
        javax.swing.SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(0));
    }

    /** 현재 보여 주는 카드 수. */
    public int count() {
        int n = 0;
        for (Component c : items.getComponents()) {
            if (c instanceof PostCard) {
                n++;
            }
        }
        return n;
    }

    private void replaceWithNotice(String message, java.awt.Color color) {
        items.removeAll();
        JLabel notice = new JLabel(message, SwingConstants.CENTER);
        notice.setFont(Theme.BODY);
        notice.setForeground(color);
        notice.setBorder(Theme.pad(48, 12, 48, 12));
        notice.setAlignmentX(Component.LEFT_ALIGNMENT);
        notice.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));
        notice.setPreferredSize(new Dimension(600, 140));
        items.add(notice);
        items.revalidate();
        items.repaint();
    }
}
