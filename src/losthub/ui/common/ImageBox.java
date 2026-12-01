package losthub.ui.common;

import javax.swing.JComponent;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * 사진 칸. 사진이 있으면 꽉 차게(가운데 기준 잘라서) 보여주고, 없으면 Figma처럼 연한 배경에 큰 글자 한 개를 보여줌.
 * roundTop만 true면 위쪽 모서리만 둥글게 (카드 위 사진용).
 */
public class ImageBox extends JComponent {

    private BufferedImage image;
    private String letter = "?";
    private final int arc;
    private final boolean roundTop;
    private int letterSize;
    private boolean selected;

    public ImageBox(int arc, boolean roundTop, int letterSize) {
        this.arc = arc;
        this.roundTop = roundTop;
        this.letterSize = letterSize;
        setOpaque(false);
    }

    public void setImage(BufferedImage img) {
        this.image = img;
        repaint();
    }

    public void setLetter(String s) {
        this.letter = s;
        repaint();
    }

    /** 썸네일 선택 표시 (초록 2px 테두리). */
    public void setSelected(boolean s) {
        this.selected = s;
        repaint();
    }

    @Override
    public Dimension getMinimumSize() {
        return isMinimumSizeSet() ? super.getMinimumSize() : new Dimension(10, 10);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        Shape clip = shape(w, h);
        g2.setClip(clip);
        g2.setColor(Theme.SAND);
        g2.fillRect(0, 0, w, h);
        if (image != null) {
            double s = Math.max(w / (double) image.getWidth(), h / (double) image.getHeight());
            int dw = (int) Math.round(image.getWidth() * s);
            int dh = (int) Math.round(image.getHeight() * s);
            g2.drawImage(image, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
        } else {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
            g2.setColor(Theme.GREEN);
            g2.setFont(Theme.bold(letterSize));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(letter, (w - fm.stringWidth(letter)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
            g2.setComposite(AlphaComposite.SrcOver);
        }
        g2.setClip(null);
        if (selected) {
            g2.setColor(Theme.GREEN);
            g2.setStroke(new java.awt.BasicStroke(2f));
            g2.draw(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, arc * 2f, arc * 2f));
        }
        g2.dispose();
    }

    private Shape shape(int w, int h) {
        RoundRectangle2D rr = new RoundRectangle2D.Float(0, 0, w, h, arc * 2f, arc * 2f);
        if (!roundTop) {
            return rr;
        }
        Area a = new Area(rr);
        a.add(new Area(new Rectangle2D.Float(0, h / 2f, w, h / 2f))); // 아래쪽은 각지게
        return a;
    }
}
