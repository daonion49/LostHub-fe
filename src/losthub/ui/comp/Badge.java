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
 *
 * <p>Figma 시안의 알약 모양을 따른다. '습득물'은 녹색 바탕에 흰 글자,
 * '진행 중'은 올리브 바탕에 진한 녹색 글자다.
 */
public final class Badge extends JLabel {

    private static final long serialVersionUID = 1L;

    private final Color fill;

    public Badge(String text, Color fill, Color textColor) {
        super(text, SwingConstants.CENTER);
        this.fill = fill;
        setFont(Theme.TINY.deriveFont(java.awt.Font.BOLD));
        setForeground(textColor);
        setBorder(Theme.pad(4, 10, 4, 10));
    }

    /** 연한 배경 + 같은 색 글자(보조 정보용). */
    public static Badge soft(String text, Color tone) {
        return new Badge(text, mix(tone, Color.WHITE, 0.86f), tone.darker());
    }

    /** 습득물/분실물 배지. */
    public static Badge ofType(PostType type) {
        return type == PostType.FOUND
                ? new Badge(type.label(), Theme.FOUND, Color.WHITE)
                : new Badge(type.label(), Theme.LOST, Color.WHITE);
    }

    /** 진행 상태 배지. */
    public static Badge ofStatus(PostStatus status) {
        return status == PostStatus.ACTIVE
                ? new Badge(status.label(), Theme.OLIVE, Theme.OLIVE_TEXT)
                : new Badge(status.label(), new Color(0xECECEA), Theme.DONE);
    }

    /** 삭제된 글 배지. */
    public static Badge deleted() {
        return new Badge("삭제됨", new Color(0xF7E2E0), Theme.DANGER);
    }

    /** 게시글에 맞는 상태 배지(삭제 > 완료 > 진행 중). */
    public static Badge ofPostState(Post post) {
        if (post.isDeleted()) {
            return deleted();
        }
        return ofStatus(post.status());
    }

    private static Color mix(Color a, Color b, float ratioOfB) {
        return new Color(
                Math.round(a.getRed() * (1 - ratioOfB) + b.getRed() * ratioOfB),
                Math.round(a.getGreen() * (1 - ratioOfB) + b.getGreen() * ratioOfB),
                Math.round(a.getBlue() * (1 - ratioOfB) + b.getBlue() * ratioOfB));
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        g2.dispose();
        super.paintComponent(g);
    }
}
