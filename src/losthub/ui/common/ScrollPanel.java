package losthub.ui.common;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import java.awt.Dimension;
import java.awt.LayoutManager;
import java.awt.Rectangle;

/** 스크롤 영역 안에서 "가로는 창 폭에 맞추고 세로만 스크롤"되게 하는 패널. */
public class ScrollPanel extends JPanel implements Scrollable {

    public ScrollPanel(LayoutManager lm) {
        super(lm);
        setOpaque(false);
    }

    /** 이 패널을 담은 스크롤 상자를 만듦 (배경색은 화면 배경). */
    public JScrollPane wrap() {
        JScrollPane sp = new JScrollPane(this, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.getViewport().setBackground(Theme.BG);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        return sp;
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
        return 18;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
        return 120;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
