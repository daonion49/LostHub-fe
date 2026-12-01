package losthub.ui.comp;

import java.awt.Dimension;
import java.awt.Graphics;

import javax.swing.JPasswordField;

import losthub.ui.Theme;

/** 안내 문구가 보이는 비밀번호 입력칸. */
public final class HintPasswordField extends JPasswordField {

    private static final long serialVersionUID = 1L;

    private final String hint;

    public HintPasswordField(String hint, int columns) {
        super(columns);
        this.hint = hint;
        setFont(Theme.BODY);
        setForeground(Theme.TEXT);
        setCaretColor(Theme.PRIMARY);   // 안내 문구와 색이 달라야 겹쳐도 읽힌다
        setBorder(Theme.pad(8, 11, 8, 11));
        setOpaque(false);
        setEchoChar('●');
    }

    public HintPasswordField withHeight(int height) {
        Dimension d = getPreferredSize();
        setPreferredSize(new Dimension(d.width, height));
        setMinimumSize(new Dimension(80, height));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return this;
    }

    /** 입력된 비밀번호. 공백도 그대로 둔다(규칙 검사에서 걸러야 하므로). */
    public String value() {
        char[] chars = getPassword();
        String v = new String(chars);
        java.util.Arrays.fill(chars, '\0');
        return v;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Fields.paintBackground(g, this);
        super.paintComponent(g);
        Fields.paintHint(g, this, hint, getPassword().length == 0);
    }
}
