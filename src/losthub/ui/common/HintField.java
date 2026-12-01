package losthub.ui.common;

import javax.swing.BorderFactory;
import javax.swing.JTextField;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** 비어 있을 때 안내 글자(예: "예) 에어팟 프로")가 보이는 한 줄 입력칸. 모양은 감싸는 RoundedPanel이 그림. */
public class HintField extends JTextField {

    private final String hint;

    public HintField(String hint) {
        this.hint = hint;
        setOpaque(false);
        setFont(Theme.regular(15));
        setForeground(Theme.INK);
        setCaretColor(Theme.GREEN);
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
            int y = (getHeight() - g2.getFontMetrics().getHeight()) / 2 + g2.getFontMetrics().getAscent();
            g2.drawString(hint, getInsets().left + (isFocusOwner() ? 4 : 0), y);
            g2.dispose();
        }
    }
}
