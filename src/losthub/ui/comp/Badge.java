package losthub.ui.comp;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JLabel;
import javax.swing.SwingConstants;

import losthub.model.Post;
import losthub.model.PostStatus;
import losthub.model.PostType;
import losthub.ui.Theme;

/**
 * 카드와 상세 화면에 쓰는 작은 배지. 유형(습득/분실)과 진행 상태를 보여 준다(R-13).
 */
public final class Badge extends JLabel {

    private static final long serialVersionUID = 1L;

    private final Color tone;

    public Badge(String text, Color tone) {
        super(text, SwingConstants.CENTER);
        this.tone = tone;
        setFont(Theme.TINY);
        setForeground(tone.darker());
        setBorder(Theme.pad(3, 9, 3, 9));
    }

    /** 습득물/분실물 배지. */
    public static Badge ofType(PostType type) {
        return new Badge(type.label(), type == PostType.FOUND ? Theme.FOUND : Theme.LOST);
    }

    /** 진행 상태 배지. */
    public static Badge ofStatus(PostStatus status) {
        return new Badge(status.label(), status == PostStatus.ACTIVE ? Theme.PRIMARY : Theme.DONE);
    }

    /** 삭제된 글 배지. */
    public static Badge deleted() {
        return new Badge("삭제됨", Theme.DANGER);
    }

    /** 게시글에 맞는 상태 배지(삭제 > 완료 > 진행 중). */
    public static Badge ofPostState(Post post) {
        if (post.isDeleted()) {
            return deleted();
        }
        return ofStatus(post.status());
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(tone.getRed(), tone.getGreen(), tone.getBlue(), 28));
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        g2.setColor(new Color(tone.getRed(), tone.getGreen(), tone.getBlue(), 90));
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
        g2.dispose();
        super.paintComponent(g);
    }
}
