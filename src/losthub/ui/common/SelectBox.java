package losthub.ui.common;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;

/** Figma 모양 드롭다운: 흰 바탕, 연한 테두리, 오른쪽 ▾ 표시. */
public class SelectBox<T> extends JComboBox<T> {

    public SelectBox(T[] items) {
        super(items);
        setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                b.setBorder(null);
                b.setContentAreaFilled(false);
                return b;
            }

            @Override
            public void paintCurrentValueBackground(Graphics g, java.awt.Rectangle bounds, boolean hasFocus) {
                // 배경은 아래 paintComponent에서 직접 그림
            }

            /**
             * 닫혀 있을 때 보이는 값을 직접 그린다.
             *
             * <p>기본 구현은 선택창에 초점이 있으면 글자색을 목록의 '선택된 줄' 색
             * (윈도우에서는 흰색)으로 덮어쓴다. 이 선택창은 바탕이 흰색이고 렌더러가
             * 투명이라, 그 순간 흰 글자가 흰 바탕에 그려져 칸이 비어 보였다.
             * 그래서 초점과 상관없이 렌더러가 정한 색 그대로 그린다.
             */
            @Override
            public void paintCurrentValue(Graphics g, java.awt.Rectangle bounds, boolean hasFocus) {
                Component c = comboBox.getRenderer().getListCellRendererComponent(
                        listBox, comboBox.getSelectedItem(), -1, false, false);
                c.setFont(comboBox.getFont());
                currentValuePane.paintComponent(g, c, comboBox, bounds.x, bounds.y,
                        bounds.width, bounds.height, c instanceof javax.swing.JPanel);
            }
        });
        setOpaque(false);
        // 목록을 진짜 창으로 띄운다 — 등록 화면은 스크롤 칸 안이라
        // 가벼운 팝업으로 띄우면 잘려서 빈 칸처럼 보일 수 있다.
        setLightWeightPopupEnabled(false);
        setFont(Theme.regular(15));
        setFocusable(true);
        setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                JLabel l = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                l.setFont(Theme.regular(15));
                l.setBorder(new EmptyBorder(6, 15, 6, 15));
                boolean unset = index < 0 ? getSelectedIndex() == 0 : index == 0;
                if (index < 0) { // 닫혀 있을 때 보이는 값
                    l.setOpaque(false);
                    l.setForeground(unset ? Theme.SUB : Theme.INK);
                } else {
                    l.setOpaque(true);
                    l.setBackground(isSelected ? Theme.SAND : Theme.WHITE);
                    l.setForeground(Theme.INK);
                }
                return l;
            }
        });
        setPreferredSize(new Dimension(219, 49));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Theme.WHITE);
        g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
        g2.dispose();
        super.paintComponent(g);
        g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Color line = hasFocus() ? Theme.GREEN : Theme.SAND;
        g2.setColor(line);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 20, 20));
        g2.setColor(Theme.SUB); // ▾ 모양 삼각형 (글꼴에 ▾ 글자가 없어도 보이도록 직접 그림)
        int cx = getWidth() - 17;
        int cy = getHeight() / 2;
        g2.fillPolygon(new int[]{cx - 4, cx + 4, cx}, new int[]{cy - 2, cy - 2, cy + 3}, 3);
        g2.dispose();
    }
}
