package losthub.ui.comp;

import java.awt.Dimension;
import java.awt.Graphics;

import javax.swing.JTextField;

import losthub.ui.Theme;

/** 안내 문구(placeholder)가 보이는 한 줄 입력칸. */
public final class HintTextField extends JTextField {

    private static final long serialVersionUID = 1L;

    private final String hint;

    public HintTextField(String hint, int columns) {
        super(columns);
        this.hint = hint;
        setFont(Theme.BODY);
        setForeground(Theme.TEXT);
        setBorder(Theme.pad(8, 11, 8, 11));
        setOpaque(false);
    }

    /** 높이를 고정한다. */
    public HintTextField withHeight(int height) {
        Dimension d = getPreferredSize();
        setPreferredSize(new Dimension(d.width, height));
        setMinimumSize(new Dimension(80, height));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return this;
    }

    /** 앞뒤 공백을 걷어낸 입력값. 비면 null. */
    public String value() {
        String v = getText() == null ? "" : getText().trim();
        return v.isEmpty() ? null : v;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Fields.paintBackground(g, this);
        super.paintComponent(g);
        Fields.paintHint(g, this, hint, getText().isEmpty());
    }
}
