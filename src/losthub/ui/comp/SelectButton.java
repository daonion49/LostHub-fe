package losthub.ui.comp;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.SwingConstants;

import losthub.ui.Theme;

/**
 * '구분: 전체 ▾' 처럼 보이는 드롭다운 버튼. Figma '3 검색 결과' 의 선택 조건 줄에 쓴다.
 *
 * @param <T> 고를 값
 */
public final class SelectButton<T> extends JLabel {

    private static final long serialVersionUID = 1L;

    private final String name;
    private final Function<T, String> labeller;
    private final Consumer<T> onPick;
    private boolean hover;
    private T value;

    public SelectButton(String name, List<T> choices, Function<T, String> labeller,
                        T initial, Consumer<T> onPick) {
        super("", SwingConstants.LEFT);
        this.name = name;
        this.labeller = labeller;
        this.onPick = onPick;
        this.value = initial;

        setFont(Theme.SMALL);
        setForeground(Theme.TEXT);
        setBorder(Theme.pad(7, 12, 7, 26));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        refresh();

        JPopupMenu menu = new JPopupMenu();
        menu.setLightWeightPopupEnabled(false);
        for (T choice : choices) {
            JMenuItem item = new JMenuItem(labeller.apply(choice));
            item.setFont(Theme.BODY);
            item.addActionListener(e -> pick(choice));
            menu.add(item);
        }
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                // 누르는 순간 연다. mouseClicked 는 누른 채 손이 조금만 움직여도 오지 않는다.
                menu.show(SelectButton.this, 0, getHeight() + 2);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }
        });
    }

    private void pick(T choice) {
        this.value = choice;
        refresh();
        onPick.accept(choice);
    }

    /** 선택을 바꾸되 알리지는 않는다(초기화에 쓴다). */
    public void setValueQuietly(T newValue) {
        this.value = newValue;
        refresh();
    }

    private void refresh() {
        setText(name + ": " + labeller.apply(value));
        setForeground(Theme.TEXT);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(hover ? new Color(0xFBF9F0) : Theme.SURFACE);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);

        // 오른쪽 작은 삼각형(글꼴에 없는 기호 대신 직접 그린다)
        int cx = getWidth() - 15;
        int cy = getHeight() / 2 - 1;
        g2.setColor(Theme.TEXT_SUB);
        g2.fillPolygon(new int[] {cx - 4, cx + 4, cx}, new int[] {cy - 2, cy - 2, cy + 3}, 3);
        g2.dispose();
        super.paintComponent(g);
    }
}
