package losthub.ui.common;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;

/**
 * 정해진 가로 폭에서 자동으로 줄바꿈되는 글자 상자.
 * (HTML 라벨은 글꼴에 따라 줄 계산이 어긋나서, 글꼴 크기를 직접 재서 줄을 나누는 방식으로 만들었음.)
 * 폭이 바뀌면 setWrapWidth로 알려야 함.
 */
public class WrapLabel extends JComponent {

    private String text;
    private int width;
    private List<String> lines = new ArrayList<>();
    private final int lineHeight;

    public WrapLabel(String text, Font font, Color color, int width) {
        this.text = text == null ? "" : text;
        this.width = Math.max(40, width);
        setFont(font);
        setForeground(color);
        setOpaque(false);
        this.lineHeight = Math.round(font.getSize() * 1.5f);
        rebuild();
    }

    public void setWrapWidth(int w) {
        w = Math.max(80, w);
        if (w != width) {
            width = w;
            rebuild();
            revalidate();
            repaint();
        }
    }

    public void setText(String t) {
        text = t == null ? "" : t;
        rebuild();
        revalidate();
        repaint();
    }

    private void rebuild() {
        FontMetrics fm = getFontMetrics(getFont());
        lines = new ArrayList<>();
        for (String para : text.split("\n", -1)) {
            wrapParagraph(para, fm);
        }
    }

    private void wrapParagraph(String para, FontMetrics fm) {
        if (para.isEmpty()) {
            lines.add("");
            return;
        }
        StringBuilder cur = new StringBuilder();
        int lastSpace = -1; // cur 안에서 마지막 공백 위치
        for (int i = 0; i < para.length(); i++) {
            char c = para.charAt(i);
            cur.append(c);
            if (c == ' ') {
                lastSpace = cur.length() - 1;
            }
            if (fm.stringWidth(cur.toString()) > width && cur.length() > 1) {
                int cut;
                if (lastSpace > 0 && c != ' ') {
                    cut = lastSpace + 1; // 영어·숫자 단어는 단어 중간에서 끊지 않기
                } else {
                    cut = cur.length() - 1;
                }
                lines.add(cur.substring(0, cut).stripTrailing());
                String rest = cur.substring(cut);
                cur = new StringBuilder(rest.stripLeading());
                lastSpace = -1;
            }
        }
        lines.add(cur.toString());
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(width, Math.max(1, lines.size()) * lineHeight);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(40, getPreferredSize().height);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Short.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(getFont());
        g2.setColor(getForeground());
        FontMetrics fm = g2.getFontMetrics();
        int y = (lineHeight - fm.getHeight()) / 2 + fm.getAscent();
        for (String s : lines) {
            g2.drawString(s, 0, y);
            y += lineHeight;
        }
        g2.dispose();
    }
}
