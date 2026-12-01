package losthub.ui.comp;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JButton;

import losthub.ui.Theme;

/** 공통 버튼. 색만 다르고 모양은 같다. */
public final class FlatButton extends JButton {

    private static final long serialVersionUID = 1L;

    public enum Kind {
        /** 주요 동작(로그인, 전송 등). */
        PRIMARY,
        /** 보조 동작(테두리만). */
        SECONDARY,
        /** 글자만 있는 버튼(링크처럼). */
        GHOST,
        /** 삭제처럼 주의가 필요한 동작. */
        DANGER,
        /** 녹색 상단바 위의 메뉴 글자. */
        NAV,
        /** 녹색 상단바 위의 흰 테두리 알약 버튼. */
        OUTLINE_LIGHT
    }

    private final Kind kind;

    /** 고정하고 싶은 높이/폭(없으면 -1). 글자 크기에 맞춘 값은 그릴 때마다 새로 계산한다. */
    private int fixedHeight = -1;
    private int fixedWidth = -1;

    private FlatButton(String text, Kind kind) {
        super(text);
        this.kind = kind;
        setFont(Theme.BODY_BOLD);
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setForeground(foreground(kind));
    }

    public static FlatButton primary(String text) {
        return new FlatButton(text, Kind.PRIMARY);
    }

    public static FlatButton secondary(String text) {
        return new FlatButton(text, Kind.SECONDARY);
    }

    public static FlatButton ghost(String text) {
        return new FlatButton(text, Kind.GHOST);
    }

    public static FlatButton danger(String text) {
        return new FlatButton(text, Kind.DANGER);
    }

    /** 상단바 메뉴(홈·채팅·MY). */
    public static FlatButton nav(String text) {
        FlatButton b = new FlatButton(text, Kind.NAV);
        b.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        return b;
    }

    /** 상단바의 흰 테두리 버튼(로그아웃). */
    public static FlatButton outlineLight(String text) {
        FlatButton b = new FlatButton(text, Kind.OUTLINE_LIGHT);
        b.setBorder(BorderFactory.createEmptyBorder(7, 16, 7, 16));
        return b;
    }

    /** 높이를 고정한다(폭은 글자에 맞춘다). */
    public FlatButton withHeight(int height) {
        this.fixedHeight = height;
        revalidate();
        return this;
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setForeground(enabled ? foreground(kind) : Theme.TEXT_FAINT);
    }

    public FlatButton withWidth(int width) {
        this.fixedWidth = width;
        revalidate();
        return this;
    }

    /**
     * 버튼 크기. 글자 폭에 여유(14px)를 더해 화면 배율에 따라 글자가 "검..."처럼 잘리는 것을 막는다.
     * 높이·폭을 고정했으면(withHeight, withWidth) 그 값을 쓴다.
     */
    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        Dimension d = super.getPreferredSize();
        int w = fixedWidth > 0 ? fixedWidth : d.width + 14;
        int h = fixedHeight > 0 ? fixedHeight : d.height;
        return new Dimension(w, h);
    }

    private static Color foreground(Kind kind) {
        switch (kind) {
            case PRIMARY:
                return Theme.DEEP;
            case DANGER:
                return Theme.DANGER;
            case SECONDARY:
                return Theme.DEEP;
            case NAV:
            case OUTLINE_LIGHT:
                return Color.WHITE;
            default:
                return Theme.PRIMARY;
        }
    }

    /** 마우스를 올렸을 때 살짝 어둡게. */
    private static Color darken(Color c) {
        return new Color(
                Math.round(c.getRed() * 0.94f),
                Math.round(c.getGreen() * 0.94f),
                Math.round(c.getBlue() * 0.94f));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        boolean pressed = getModel().isPressed();
        boolean hover = getModel().isRollover();
        boolean on = isEnabled();

        // 모서리 둥글기는 fe2 RoundedButton(radius 14)과 같게 맞춘다.
        final int arc = 28;
        switch (kind) {
            case PRIMARY:       // 노란 주요 버튼
                g2.setColor(!on ? Theme.OLIVE : pressed || hover ? darken(Theme.YELLOW) : Theme.YELLOW);
                g2.fillRoundRect(0, 0, w, h, arc, arc);
                break;
            case SECONDARY:     // 흰 바탕 + 모래색 테두리
                g2.setColor(hover && on ? new Color(0xFBF9F0) : Theme.SURFACE);
                g2.fillRoundRect(0, 0, w, h, arc, arc);
                g2.setColor(Theme.OLIVE);
                g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
                break;
            case DANGER:        // 흰 바탕 + 모래색 테두리 + 빨간 글자
                g2.setColor(hover && on ? new Color(0xFBF9F0) : Theme.SURFACE);
                g2.fillRoundRect(0, 0, w, h, arc, arc);
                g2.setColor(Theme.OLIVE);
                g2.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
                break;
            case NAV:
                if (hover && on) {
                    g2.setColor(new Color(255, 255, 255, 46));
                    g2.fillRoundRect(0, 0, w, h, 10, 10);
                }
                break;
            case OUTLINE_LIGHT:
                if (hover && on) {
                    g2.setColor(new Color(255, 255, 255, 40));
                    g2.fillRoundRect(0, 0, w, h, h, h);
                }
                g2.setColor(new Color(255, 255, 255, 190));
                g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
                break;
            default:
                if (hover && on) {
                    g2.setColor(Theme.PRIMARY_SOFT);
                    g2.fillRoundRect(0, 0, w, h, arc, arc);
                }
                break;
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
