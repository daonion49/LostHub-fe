package losthub.ui.comp;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JComponent;

import losthub.ui.Theme;

/**
 * 이름 첫 글자를 담은 동그란 표시. Figma 시안의 대화 목록·채팅 헤더·로그인 로고에 쓴다.
 */
public final class Avatar extends JComponent {

    private static final long serialVersionUID = 1L;

    private final String letter;
    private final int size;
    private final Color fill;
    private final Color textColor;

    public Avatar(String text, int size, Color fill, Color textColor) {
        this.letter = text == null || text.isBlank() ? "?" : text.trim().substring(0, 1);
        this.size = size;
        this.fill = fill;
        this.textColor = textColor;
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
        setMaximumSize(new Dimension(size, size));
        setOpaque(false);
    }

    /** 대화 목록·채팅 헤더에 쓰는 모래색 바탕 아바타. */
    public static Avatar of(String name, int size) {
        return new Avatar(name, size, Theme.OLIVE, Theme.PRIMARY);
    }

    /** 로그인 화면의 녹색 로고 원. */
    public static Avatar logo(int size) {
        return new Avatar("L", size, Theme.PRIMARY, Color.WHITE);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(fill);
        g2.fillOval(0, 0, size, size);
        g2.setColor(textColor);
        g2.setFont(Theme.bold(Math.max(11, size / 2 - 2)));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(letter,
                (size - fm.stringWidth(letter)) / 2,
                size / 2 + fm.getAscent() / 2 - 2);
        g2.dispose();
    }
}
