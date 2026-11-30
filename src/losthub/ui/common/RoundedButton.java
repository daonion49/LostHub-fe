package losthub.ui.common;

import javax.swing.JButton;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/** Figma 버튼 모양: 노란 주요 버튼 / 흰 테두리 버튼 / 빨간 삭제 버튼. */
public class RoundedButton extends JButton {

    public enum Style {
        PRIMARY(Theme.YELLOW, null, Theme.DEEP),            // 노란 버튼 (등록하기, 완료 처리, 확인)
        OUTLINE(Theme.WHITE, Theme.SAND, Theme.DEEP),       // 흰 버튼 (취소, 수정, 사진 선택)
        OUTLINE_INK(Theme.WHITE, Theme.SAND, Theme.INK),    // 흰 버튼, 검은 글자 (등록 화면 취소)
        DANGER(Theme.DANGER, null, Theme.WHITE),            // 빨간 버튼 (팝업의 삭제)
        DANGER_OUTLINE(Theme.WHITE, Theme.SAND, Theme.DANGER); // 흰 버튼, 빨간 글자 (상세의 삭제)

        final Color fill;
        final Color border;
        final Color text;

        Style(Color fill, Color border, Color text) {
            this.fill = fill;
            this.border = border;
            this.text = text;
        }
    }

    private final Style style;
    private int radius = 14;
    private boolean hover;

    public RoundedButton(String text, Style style, int fontSize) {
        super(text);
        this.style = style;
        setFont(Theme.bold(fontSize));
        setForeground(style.text);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) { hover = true; repaint(); }

            @Override
            public void mouseExited(MouseEvent e) { hover = false; repaint(); }
        });
    }

    public RoundedButton radius(int r) {
        this.radius = r;
        return this;
    }

    public RoundedButton size(int w, int h) {
        setPreferredSize(new Dimension(w, h));
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        Color fill = style.fill;
        if (!isEnabled()) {
            fill = Theme.SAND;
        } else if (hover) {
            fill = darker(fill, style.border == null ? 0.94f : 0.97f);
        }
        g2.setColor(fill);
        g2.fill(new RoundRectangle2D.Float(0, 0, w, h, radius * 2f, radius * 2f));
        if (style.border != null) {
            g2.setColor(style.border);
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, radius * 2f, radius * 2f));
        }
        g2.setFont(getFont());
        g2.setColor(isEnabled() ? getForeground() : Theme.SUB);
        FontMetrics fm = g2.getFontMetrics();
        int tx = (w - fm.stringWidth(getText())) / 2;
        int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(getText(), tx, ty);
        g2.dispose();
    }

    private static Color darker(Color c, float f) {
        return new Color(Math.round(c.getRed() * f), Math.round(c.getGreen() * f), Math.round(c.getBlue() * f));
    }
}
