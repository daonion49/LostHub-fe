package losthub.ui.comp;

import java.awt.Dimension;
import java.awt.Graphics;

import javax.swing.JTextField;

import losthub.ui.Theme;

/** 안내 문구(placeholder)가 보이는 한 줄 입력칸. */
public final class HintTextField extends JTextField {

    private static final long serialVersionUID = 1L;

    private String hint;
    /** 바탕과 테두리를 그리지 않는다(이미 흰 통 안에 있는 메인 검색창용). */
    private boolean plain;

    public HintTextField(String hint, int columns) {
        super(columns);
        this.hint = hint;
        setFont(Theme.BODY);
        setForeground(Theme.TEXT);
        setCaretColor(Theme.PRIMARY);   // 안내 문구와 색이 달라야 겹쳐도 읽힌다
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

    /** 바탕·테두리 없이 글자만 그린다. 바깥에 이미 흰 통이 있을 때 쓴다. */
    public HintTextField plain() {
        this.plain = true;
        setOpaque(false);
        repaint();
        return this;
    }

    /** 안내 문구를 바꾼다(읽기 전용 채팅처럼 상황에 따라 달라질 때). */
    public void setHint(String hint) {
        this.hint = hint;
        repaint();
    }

    /** 앞뒤 공백을 걷어낸 입력값. 비면 null. */
    public String value() {
        String v = getText() == null ? "" : getText().trim();
        return v.isEmpty() ? null : v;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (!plain) {
            Fields.paintBackground(g, this);
        }
        super.paintComponent(g);
        Fields.paintHint(g, this, hint, getText().isEmpty());
    }
}
