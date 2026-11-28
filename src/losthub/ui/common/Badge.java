package losthub.ui.common;

import losthub.model.Post;
import losthub.model.PostStatus;
import losthub.model.PostType;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** 알약 모양 작은 라벨 (습득물 / 분실물 / 진행 중 / 완료 / 필수 / 선택). */
public class Badge extends JComponent {

    private final String text;
    private final Color fill;
    private final Color fg;
    private final int fontSize;
    private final int padX;
    private final int height;
    private final boolean pill;

    public Badge(String text, Color fill, Color fg, int fontSize, int padX, int height, boolean pill) {
        this.text = text;
        this.fill = fill;
        this.fg = fg;
        this.fontSize = fontSize;
        this.padX = padX;
        this.height = height;
        this.pill = pill;
        setFont(Theme.bold(fontSize));
        setOpaque(false);
    }

    /** 게시글 유형 배지: 습득물 = 초록, 분실물 = 주황. */
    public static Badge type(PostType t) {
        return new Badge(t.label, t == PostType.FOUND ? Theme.GREEN : Theme.LOST, Theme.WHITE, 12, 10, 24, true);
    }

    /** 상태 배지: 진행 중 = 샌드/초록 글자, 완료 = 샌드/회색 글자. */
    public static Badge status(PostStatus s) {
        return new Badge(s.label, Theme.SAND, s == PostStatus.ACTIVE ? Theme.GREEN : Theme.SUB, 12, 10, 24, true);
    }

    public static Badge forType(Post p) { return type(p.type); }

    public static Badge forStatus(Post p) { return status(p.status); }

    /** 입력 칸 이름 옆 "필수" 표시. */
    public static Badge required() {
        return new Badge("필수", Theme.GREEN, Theme.WHITE, 11, 6, 19, false);
    }

    /** 입력 칸 이름 옆 "선택" 표시. */
    public static Badge optional() {
        return new Badge("선택", Theme.SAND, Theme.SUB, 11, 6, 19, false);
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.stringWidth(text) + padX * 2, height);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        int r = pill ? h : 12; // 알약이면 완전히 둥글게, 아니면 6px 모서리
        g2.setColor(fill);
        g2.fillRoundRect(0, 0, w, h, r, r);
        g2.setColor(fg);
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, (w - fm.stringWidth(text)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}
