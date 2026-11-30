package losthub.ui.comp;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

import javax.swing.text.JTextComponent;

import losthub.ui.Theme;

/** 입력칸 공통 그리기(둥근 테두리 + 안내 문구). */
final class Fields {

    static final Color DISABLED_BG = new Color(0xF2F4F7);

    private Fields() {
    }

    /** 배경과 테두리를 그린다. 글자는 호출한 쪽에서 super.paintComponent 로 그린다. */
    static void paintBackground(Graphics g, JTextComponent field) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(field.isEnabled() ? Theme.SURFACE : DISABLED_BG);
        g2.fillRoundRect(0, 0, field.getWidth(), field.getHeight(), 10, 10);
        g2.setColor(field.isFocusOwner() ? Theme.PRIMARY : Theme.BORDER);
        g2.drawRoundRect(0, 0, field.getWidth() - 1, field.getHeight() - 1, 10, 10);
        g2.dispose();
    }

    /** 입력이 비었을 때 안내 문구를 그린다. */
    static void paintHint(Graphics g, JTextComponent field, String hint, boolean empty) {
        if (hint == null || !empty || field.isFocusOwner()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Theme.TEXT_FAINT);
        g2.setFont(Theme.BODY);
        Insets in = field.getInsets();
        int baseline = field.getHeight() / 2 + g2.getFontMetrics().getAscent() / 2 - 2;
        g2.drawString(hint, in.left, baseline);
        g2.dispose();
    }
}
