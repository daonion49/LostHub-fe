package losthub.ui.common;

import javax.swing.BorderFactory;
import javax.swing.JTextArea;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** 여러 줄 입력칸(상세 설명). 비어 있으면 안내 글자를 보여줌. */
public class HintArea extends JTextArea {

    private final String hint;

    public HintArea(String hint) {
        this.hint = hint;
        setOpaque(false);
        setFont(Theme.regular(15));
        setForeground(Theme.INK);
        setCaretColor(Theme.GREEN);
        setLineWrap(true);
        setWrapStyleWord(true);
        setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (getText().isEmpty()) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(Theme.HINT);
            g2.setFont(getFont());
            g2.drawString(hint, getInsets().left + (isFocusOwner() ? 4 : 0),
                    getInsets().top + g2.getFontMetrics().getAscent());
            g2.dispose();
        }
    }
}
