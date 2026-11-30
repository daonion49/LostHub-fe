package losthub.ui.comp;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.format.DateTimeFormatter;

import javax.swing.JPanel;
import javax.swing.JTextArea;

import losthub.model.Message;
import losthub.ui.Theme;

/**
 * 채팅 메시지 한 개. 내가 보낸 메시지는 오른쪽, 상대 메시지는 왼쪽에 둔다.
 */
public final class ChatBubble extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM/dd HH:mm");
    private static final int MAX_WIDTH = 420;

    public ChatBubble(Message message, long myUserId) {
        super(new FlowLayout(message.isMine(myUserId) ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        setOpaque(false);
        boolean mine = message.isMine(myUserId);

        Bubble bubble = new Bubble(message.content(), mine);
        JPanel column = new JPanel(new BorderLayout(0, 3));
        column.setOpaque(false);
        column.add(bubble, BorderLayout.CENTER);

        String meta = (mine ? "나" : message.senderName() == null ? "상대" : message.senderName())
                + "  ·  " + (message.sentAt() == null ? "" : message.sentAt().format(TIME));
        JPanel metaRow = new JPanel(new FlowLayout(mine ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        metaRow.setOpaque(false);
        metaRow.add(Theme.label(meta, Theme.TINY, Theme.TEXT_FAINT));
        column.add(metaRow, BorderLayout.SOUTH);

        add(column);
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
