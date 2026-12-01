package losthub.ui.comp;

import java.awt.BorderLayout;
import java.awt.Container;
import java.awt.Dimension;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import losthub.model.Post;
import losthub.ui.Theme;

/**
 * 게시글 카드를 격자로 보여 주는 목록. Figma 시안의 세로형 카드를 줄바꿈하며 채운다.
 *
 * <p>결과가 없으면 안내 문구를 보여 준다(R-12).
 */
public final class PostCardList extends JPanel {

    private static final long serialVersionUID = 1L;

    private final JPanel items = new JPanel(new WrapLayout(WrapLayout.LEFT, 16, 16));
    private final JScrollPane scroll;
    private final Consumer<Post> onCardClick;

    public PostCardList(Consumer<Post> onCardClick) {
        this(onCardClick, false);
    }

    /**
     * @param embedded true면 목록이 자기 스크롤바를 만들지 않는다(바깥 화면이 통째로 스크롤될 때 사용).
     */
    public PostCardList(Consumer<Post> onCardClick, boolean embedded) {
        super(new BorderLayout());
        this.onCardClick = onCardClick;
        setOpaque(false);

        items.setOpaque(false);

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(items, BorderLayout.NORTH);

        if (embedded) {
            scroll = null;
            add(holder, BorderLayout.CENTER);
        } else {
            scroll = new JScrollPane(holder);
            scroll.setBorder(null);
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.getVerticalScrollBar().setUnitIncrement(18);
            add(scroll, BorderLayout.CENTER);
        }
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
            items.add(new PostCard(p, onCardClick));
        }
        refresh();
        if (scroll != null) {
            SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(0));
        }
    }

    /**
     * 내용을 갈아 끼운 뒤 다시 재고 다시 그린다.
     *
     * <p>{@code items} 만 다시 그리면 목록이 줄어들 때 그 아래 남은 옛 카드가 지워지지 않아,
     * 다른 곳을 한 번 눌러야 화면이 바뀌는 것처럼 보인다. 그래서 목록 전체와
     * 스크롤 안쪽(뷰포트)까지 함께 다시 그린다.
     */
    private void refresh() {
        items.revalidate();
        revalidate();
        repaint();
        Container viewport = SwingUtilities.getAncestorOfClass(JViewport.class, this);
        if (viewport != null) {
            viewport.revalidate();
            viewport.repaint();
        }
        // 한 번 더: 줄바꿈 배치는 칸 너비가 정해진 뒤에야 높이를 제대로 잰다.
        SwingUtilities.invokeLater(() -> {
            items.revalidate();
            repaint();
        });
    }

    private void replaceWithNotice(String message, java.awt.Color color) {
        items.removeAll();
        JLabel notice = new JLabel(message, SwingConstants.CENTER);
        notice.setFont(Theme.BODY);
        notice.setForeground(color);
        notice.setBorder(Theme.pad(48, 12, 48, 12));
        notice.setPreferredSize(new Dimension(640, 140));
        items.add(notice);
        refresh();
    }
}
