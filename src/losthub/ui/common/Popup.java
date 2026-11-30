package losthub.ui.common;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import javax.swing.RootPaneContainer;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.geom.RoundRectangle2D;
import java.util.function.IntConsumer;

/**
 * Figma 팝업 모양(둥근 흰 카드 + 어두운 반투명 배경)을 그려 주는 부품.
 * 직접 쓰기보다 Popups(11종 모음)를 쓰는 걸 추천함.
 *
 * show()는 창이 닫힐 때까지 기다렸다가 "누른 버튼 번호"(0부터)를 돌려줌. ESC를 누르면 0번(맨 앞 버튼)임.
 */
public final class Popup {

    private Popup() { }

    /** 팝업 한 종류의 내용. */
    public static final class Spec {
        public final String title;
        public final String message;
        public final String[] labels;
        public final RoundedButton.Style[] styles;
        public final boolean large;

        public Spec(String title, String message, boolean large, String[] labels, RoundedButton.Style[] styles) {
            this.title = title;
            this.message = message;
            this.large = large;
            this.labels = labels;
            this.styles = styles;
        }

        /** 확인 버튼 하나짜리 안내 팝업. */
        public static Spec info(String title, String message) {
            return new Spec(title, message, false, new String[]{"확인"}, new RoundedButton.Style[]{RoundedButton.Style.PRIMARY});
        }

        /** 취소/확정 두 버튼짜리 확인 창 (크게). */
        public static Spec confirm(String title, String message, String ok, boolean danger) {
            return new Spec(title, message, true, new String[]{"취소", ok},
                    new RoundedButton.Style[]{RoundedButton.Style.OUTLINE,
                            danger ? RoundedButton.Style.DANGER : RoundedButton.Style.PRIMARY});
        }

        /** 닫기/다시 시도 두 버튼짜리 팝업. */
        public static Spec retry(String title, String message) {
            return new Spec(title, message, false, new String[]{"닫기", "다시 시도"},
                    new RoundedButton.Style[]{RoundedButton.Style.OUTLINE, RoundedButton.Style.PRIMARY});
        }
    }

    /** 팝업 카드 한 장을 만듦. 화면 캡처나 직접 배치에도 쓸 수 있음. */
    public static JComponent buildCard(Spec s, IntConsumer onPick) {
        final int pad = s.large ? 32 : 24;
        final int cardW = s.large ? 520 : 360;
        final int inner = cardW - pad * 2;

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(pad, pad, pad, pad));

        WrapLabel title = new WrapLabel(s.title, Theme.bold(s.large ? 24 : 18), Theme.INK, inner);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(title);
        content.add(Box.createVerticalStrut(s.large ? 20 : 12));

        WrapLabel msg = new WrapLabel(s.message, Theme.regular(s.large ? 15 : 14), Theme.SUB, inner);
        msg.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(msg);
        content.add(Box.createVerticalStrut(s.large ? 20 : 20));

        int btnH = s.large ? 56 : 45;
        JPanel row = new JPanel(new GridLayout(1, s.labels.length, 12, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(inner, btnH));
        row.setPreferredSize(new Dimension(inner, btnH));
        for (int i = 0; i < s.labels.length; i++) {
            final int idx = i;
            RoundedButton b = new RoundedButton(s.labels[i], s.styles[i], s.large ? 16 : 14).radius(s.large ? 14 : 12);
            b.addActionListener(e -> onPick.accept(idx));
            row.add(b);
        }
        content.add(row);
        content.setPreferredSize(null);

        Card card = new Card(cardW);
        card.add(content);
        return card;
    }

    /** 둥근 흰 카드 + 부드러운 그림자. */
    private static final class Card extends JPanel {
        static final int M = 14; // 그림자 여백
        private final int cardW;

        Card(int cardW) {
            super(new java.awt.BorderLayout());
            this.cardW = cardW;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(M - 4, M, M + 4, M));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int x = M;
            int y = M - 4;
            int w = getWidth() - M * 2;
            int h = getHeight() - (M - 4) - (M + 4);
            for (int i = 8; i >= 1; i--) { // 겹쳐 그린 반투명 둥근 사각형으로 그림자 표현
                g2.setColor(new Color(31, 42, 27, 5));
                g2.fill(new RoundRectangle2D.Float(x - i, y - i + 4, w + i * 2, h + i * 2, 40 + i, 40 + i));
            }
            g2.setColor(Theme.WHITE);
            g2.fill(new RoundRectangle2D.Float(x, y, w, h, 40, 40));
            g2.dispose();
            super.paintComponent(g);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(cardW + M * 2, d.height);
        }
    }

    /** 팝업을 띄우고, 누른 버튼 번호를 돌려줌. (창이 닫힐 때까지 기다림) */
    public static int show(Component parent, Spec s) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        if (owner == null && parent instanceof Window) {
            owner = (Window) parent;
        }
        final int[] result = {0};
        JDialog dialog = new JDialog(owner, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        try {
            dialog.setBackground(new Color(0, 0, 0, 0)); // 둥근 모서리 바깥을 투명하게
        } catch (UnsupportedOperationException ignored) {
            dialog.getContentPane().setBackground(Theme.BG);
        }
        JComponent card = buildCard(s, i -> {
            result[0] = i;
            dialog.dispose();
        });
        dialog.setContentPane(card);
        JRootPane rp = dialog.getRootPane();
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "close");
        rp.getActionMap().put("close", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                result[0] = 0;
                dialog.dispose();
            }
        });
        dialog.pack();
        dialog.setLocationRelativeTo(owner);

        // 뒤 화면을 어둡게 (Figma: 검정 45%)
        JRootPane ownerRoot = owner instanceof RootPaneContainer ? ((RootPaneContainer) owner).getRootPane() : null;
        Component oldGlass = ownerRoot == null ? null : ownerRoot.getGlassPane();
        boolean oldVisible = oldGlass != null && oldGlass.isVisible();
        if (ownerRoot != null) {
            DimGlass dim = new DimGlass();
            ownerRoot.setGlassPane(dim);
            dim.setVisible(true);
        }
        try {
            dialog.setVisible(true);
        } finally {
            if (ownerRoot != null) {
                ownerRoot.getGlassPane().setVisible(false);
                ownerRoot.setGlassPane(oldGlass);
                oldGlass.setVisible(oldVisible);
            }
        }
        return result[0];
    }

    /** 뒤 화면을 덮는 어두운 막. 클릭이 아래 화면으로 새지 않게 막음. */
    public static final class DimGlass extends JComponent {
        public DimGlass() {
            setOpaque(false);
            addMouseListener(new MouseAdapter() { });
            addMouseMotionListener(new MouseAdapter() { });
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(new Color(0, 0, 0, 115)); // 0.45
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }
}
