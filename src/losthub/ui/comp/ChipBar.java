package losthub.ui.comp;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.event.MouseInputAdapter;

import losthub.ui.Theme;

/**
 * 가로로 늘어선 칩 가운데 하나만 고르는 줄. 메인 화면의 카테고리 칩(R-08)과
 * 검색 필터의 선택지에 쓴다.
 *
 * @param <T> 칩이 나타내는 값(카테고리, 장소, 기간 등)
 */
public final class ChipBar<T> extends JPanel {

    private static final long serialVersionUID = 1L;

    private final Map<T, Chip> chips = new LinkedHashMap<>();
    private final List<Consumer<T>> listeners = new ArrayList<>();
    private T selected;

    public ChipBar(List<T> values, Function<T, String> labeller, T initial) {
        super(new FlowLayout(FlowLayout.LEFT, 6, 6));
        setOpaque(false);
        for (T value : values) {
            Chip chip = new Chip(labeller.apply(value), value);
            chips.put(value, chip);
            add(chip);
        }
        this.selected = initial;
        repaintChips();
    }

    /** 선택이 바뀔 때 부를 함수를 등록한다. */
    public void onSelect(Consumer<T> listener) {
        listeners.add(listener);
    }

    public T selected() {
        return selected;
    }

    /** 칩 글자를 바꾼다(탭에 결과 개수를 붙일 때 쓴다). */
    public void setLabel(T value, String text) {
        Chip chip = chips.get(value);
        if (chip != null) {
            chip.setText(text);
            chip.revalidate();
            chip.repaint();
        }
    }

    /** 선택을 바꾼다. 리스너는 부르지 않는다(화면 초기화에 쓴다). */
    public void setSelectedQuietly(T value) {
        this.selected = value;
        repaintChips();
    }

    private void select(T value) {
        if (value == null || value.equals(selected)) {
            return;
        }
        selected = value;
        repaintChips();
        for (Consumer<T> l : new ArrayList<>(listeners)) {
            l.accept(value);
        }
    }

    private void repaintChips() {
        for (Map.Entry<T, Chip> e : chips.entrySet()) {
            e.getValue().setOn(e.getKey().equals(selected));
        }
        repaint();
    }

    /** 칩 하나. */
    private final class Chip extends JLabel {

        private static final long serialVersionUID = 1L;

        private final T value;
        private boolean on;
        private boolean hover;

        Chip(String text, T value) {
            super(text, SwingConstants.CENTER);
            this.value = value;
            setFont(Theme.SMALL);
            setBorder(Theme.pad(6, 14, 6, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            MouseInputAdapter mouse = new MouseInputAdapter() {
                @Override
                public void mousePressed(java.awt.event.MouseEvent e) {
                    // 누르는 순간 바로 바꾼다. mouseClicked 는 누른 채 손이 조금만
                    // 움직여도 오지 않아 한 번에 안 눌리는 것처럼 보인다.
                    select(Chip.this.value);
                }

                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    hover = false;
                    repaint();
                }
            };
            addMouseListener(mouse);
        }

        void setOn(boolean on) {
            this.on = on;
            setForeground(on ? Color.WHITE : Theme.TEXT_SUB);
            setFont(on ? Theme.BODY_BOLD.deriveFont(12f) : Theme.SMALL);
            repaint();
        }

        @Override
        public Dimension getMaximumSize() {
            return getPreferredSize();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int h = getHeight();
            if (on) {
                g2.setColor(Theme.PRIMARY);
                g2.fillRoundRect(0, 0, getWidth(), h, h, h);
            } else {
                g2.setColor(hover ? Theme.PRIMARY_SOFT : Theme.SURFACE);
                g2.fillRoundRect(0, 0, getWidth(), h, h, h);
                g2.setColor(Theme.BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, h - 1, h, h);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
