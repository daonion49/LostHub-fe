package losthub.ui.comp;

import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;

import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

/**
 * 줄바꿈되는 격자 배치. {@link FlowLayout} 과 같지만 줄이 넘어간 만큼 높이를 제대로 계산한다.
 *
 * <p>그냥 FlowLayout 을 스크롤 안에 넣으면 한 줄 높이만 잡아서 카드가 잘린다.
 */
public final class WrapLayout extends FlowLayout {

    private static final long serialVersionUID = 1L;

    public WrapLayout(int align, int hgap, int vgap) {
        super(align, hgap, vgap);
    }

    @Override
    public Dimension preferredLayoutSize(Container target) {
        return layoutSize(target, true);
    }

    @Override
    public Dimension minimumLayoutSize(Container target) {
        Dimension min = layoutSize(target, false);
        min.width -= getHgap() + 1;
        return min;
    }

    private Dimension layoutSize(Container target, boolean preferred) {
        synchronized (target.getTreeLock()) {
            int targetWidth = target.getSize().width;
            if (targetWidth == 0) {
                targetWidth = Integer.MAX_VALUE;
            }
            int hgap = getHgap();
            int vgap = getVgap();
            Insets insets = target.getInsets();
            int horizontalInset = insets.left + insets.right + hgap * 2;
            int maxWidth = targetWidth - horizontalInset;

            Dimension size = new Dimension(0, 0);
            int rowWidth = 0;
            int rowHeight = 0;

            for (int i = 0; i < target.getComponentCount(); i++) {
                java.awt.Component c = target.getComponent(i);
                if (!c.isVisible()) {
                    continue;
                }
                Dimension d = preferred ? c.getPreferredSize() : c.getMinimumSize();
                if (rowWidth + d.width > maxWidth && rowWidth > 0) {
                    addRow(size, rowWidth, rowHeight, vgap);
                    rowWidth = 0;
                    rowHeight = 0;
                }
                if (rowWidth != 0) {
                    rowWidth += hgap;
                }
                rowWidth += d.width;
                rowHeight = Math.max(rowHeight, d.height);
            }
            addRow(size, rowWidth, rowHeight, vgap);

            size.width += horizontalInset;
            size.height += insets.top + insets.bottom + vgap * 2;

            // 스크롤 안에 있으면 세로 스크롤바 폭만큼 빼 준다.
            Container scrollPane = SwingUtilities.getAncestorOfClass(JScrollPane.class, target);
            if (scrollPane != null && target.isValid()) {
                size.width -= hgap + 2;
            }
            return size;
        }
    }

    private void addRow(Dimension size, int rowWidth, int rowHeight, int vgap) {
        size.width = Math.max(size.width, rowWidth);
        if (size.height > 0) {
            size.height += vgap;
        }
        size.height += rowHeight;
    }
}
