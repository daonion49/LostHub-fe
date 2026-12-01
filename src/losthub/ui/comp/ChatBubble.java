package losthub.ui.comp;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.time.format.DateTimeFormatter;

import javax.swing.Box;
import javax.swing.JPanel;
import javax.swing.JTextArea;

import losthub.model.Message;
import losthub.ui.Theme;

/**
 * 채팅 메시지 한 개. 내가 보낸 메시지는 오른쪽, 상대 메시지는 왼쪽에 둔다.
 *
 * <p>보낸 시각은 시안처럼 말풍선 <b>옆</b>에 둔다 — 내 메시지는 왼쪽,
 * 상대 메시지는 오른쪽. 말풍선 아래쪽에 맞춰 붙인다.
 */
public final class ChatBubble extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("a h:mm", java.util.Locale.KOREAN);
    private static final int MAX_WIDTH = 420;
    /** 말풍선과 시각 사이 간격. */
    private static final int GAP = 7;

    public ChatBubble(Message message, long myUserId) {
        super(new GridBagLayout());
        setOpaque(false);
        boolean mine = message.isMine(myUserId);

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridy = 0;

        // 빈 자리: 내 메시지는 왼쪽, 상대 메시지는 오른쪽을 밀어 준다
        gc.gridx = mine ? 0 : 2;
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        add(Box.createHorizontalGlue(), gc);

        // 시각 — 말풍선 바로 옆, 아래쪽에 맞춰서
        gc.gridx = 1;
        gc.weightx = 0;
        gc.fill = GridBagConstraints.NONE;
        gc.anchor = GridBagConstraints.SOUTH;
        gc.insets = new Insets(0, mine ? 0 : GAP, 2, mine ? GAP : 0);
        String time = message.sentAt == null ? "" : message.sentAt.format(TIME);
        add(Theme.label(time, Theme.TINY, Theme.TEXT_FAINT), gc);

        // 말풍선
        gc.gridx = mine ? 2 : 0;
        gc.anchor = GridBagConstraints.NORTH;
        gc.insets = new Insets(0, 0, 0, 0);
        add(new Bubble(message.content, mine), gc);

        setAlignmentX(LEFT_ALIGNMENT);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    /** 말풍선 본체. 긴 내용은 줄바꿈된다. */
    private static final class Bubble extends JTextArea {

        private static final long serialVersionUID = 1L;

        private final boolean mine;

        Bubble(String text, boolean mine) {
            super(text);
            this.mine = mine;
            setFont(Theme.BODY);
            setForeground(mine ? Color.WHITE : Theme.TEXT);
            setLineWrap(true);
            setWrapStyleWord(true);
            setEditable(false);
            setFocusable(false);
            setOpaque(false);
            setBorder(Theme.pad(10, 14, 10, 14));
            setColumns(Math.min(28, Math.max(6, text.length())));
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(Math.min(MAX_WIDTH, d.width), d.height);
        }

        @Override
        public Dimension getMaximumSize() {
            return getPreferredSize();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(mine ? Theme.PRIMARY : Theme.SURFACE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            if (!mine) {
                g2.setColor(Theme.BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
