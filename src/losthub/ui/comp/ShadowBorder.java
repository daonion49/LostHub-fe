package losthub.ui.comp;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

import javax.swing.border.Border;

import losthub.ui.Theme;

/**
 * 시안의 카드처럼 흰 바탕과 부드러운 그림자를 함께 그리는 테두리.
 *
 * <p>Swing 에는 그림자가 없으므로, 반투명 둥근 사각형을 조금씩 키우며 여러 겹 깔아
 * 번지는 느낌을 낸다. 테두리는 자식보다 먼저 그려지므로 바탕 역할도 할 수 있다.
 *
 * <p>쓰는 쪽은 {@code setOpaque(false)} 로 두어야 그림자 자리에 부모 배경이 비친다.
 * {@link Theme#asCard} 가 이 테두리를 붙여 준다.
 */
public final class ShadowBorder implements Border {

    /** 그림자가 번지는 거리(px). 이만큼 바깥 여백이 생긴다. */
    private static final int SPREAD = 6;
    /** 그림자를 아래로 내리는 정도. */
    private static final int DROP = 2;

    private final int pad;
    private final int arc;
    private final Color fill;

    public ShadowBorder(int pad, int radius, Color fill) {
        this.pad = pad;
        this.arc = radius * 2;
        this.fill = fill;
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return new Insets(pad + SPREAD, pad + SPREAD, pad + SPREAD + DROP, pad + SPREAD);
    }

    @Override
    public boolean isBorderOpaque() {
        return false;
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int left = x + SPREAD;
        int top = y + SPREAD;
        int w = width - SPREAD * 2;
        int h = height - SPREAD * 2 - DROP;

        paintShadow(g2, left, top + DROP, w, h, arc, SPREAD);

        g2.setColor(fill);
        g2.fillRoundRect(left, top, w, h, arc, arc);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(left, top, w - 1, h - 1, arc, arc);
        g2.dispose();
    }

    /**
     * 반투명 사각형을 바깥으로 한 겹씩 키우며 깔아 번지는 그림자를 만든다.
     * 직접 그리는 컴포넌트(PostCard)도 쓰므로 공개한다.
     *
     * @param spread 그림자가 번질 거리. 그릴 자리가 좁으면 줄여서 넘긴다.
     */
    public static void paintShadow(Graphics2D g2, int x, int y, int w, int h, int arc, int spread) {
        for (int i = spread; i >= 1; i--) {
            int alpha = 5 + (spread - i) * 3;       // 바깥은 옅게, 안쪽은 진하게
            g2.setColor(new Color(90, 94, 72, alpha));
            g2.fillRoundRect(x - i, y - i + 1, w + i * 2, h + i * 2, arc + i, arc + i);
        }
    }
}
