package losthub.ui.common;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.BasicStroke;
import java.awt.geom.RoundRectangle2D;

/** 둥근 모서리 상자. 배경색·테두리색·모서리 크기를 정할 수 있음. */
public class RoundedPanel extends JPanel {

    private Color fill;
    private Color border;
    private int arc;
    private float borderWidth = 1f;
    private boolean dashed;

    public RoundedPanel(LayoutManager lm, Color fill, Color border, int arc) {
        super(lm);
        this.fill = fill;
        this.border = border;
        this.arc = arc;
        setOpaque(false);
    }

    public RoundedPanel fill(Color c) { this.fill = c; repaint(); return this; }

    public RoundedPanel border(Color c) { this.border = c; repaint(); return this; }

    public RoundedPanel borderWidth(float w) { this.borderWidth = w; return this; }

    public RoundedPanel dashed(boolean d) { this.dashed = d; return this; }

    public RoundedPanel arc(int a) { this.arc = a; return this; }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        if (fill != null) {
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Float(0, 0, w, h, arc * 2f, arc * 2f));
        }
        if (border != null) {
            g2.setColor(border);
            if (dashed) {
                g2.setStroke(new BasicStroke(borderWidth, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                        new float[]{5f, 4f}, 0f));
            } else {
                g2.setStroke(new BasicStroke(borderWidth));
            }
            float o = borderWidth / 2f;
            g2.draw(new RoundRectangle2D.Float(o, o, w - borderWidth, h - borderWidth, arc * 2f, arc * 2f));
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
