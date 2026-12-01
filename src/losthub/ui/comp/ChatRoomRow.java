package losthub.ui.comp;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import losthub.model.ChatRoomInfo;
import losthub.model.PostStatus;
import losthub.ui.Theme;

/**
 * 대화 목록의 한 줄. 상대 아이디, 게시글 제목, 마지막 메시지, 읽기 전용 표시를 보여 준다(R-19).
 */
public final class ChatRoomRow extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("M/d");
    private static final DateTimeFormatter TODAY =
            DateTimeFormatter.ofPattern("a h:mm", java.util.Locale.KOREAN);

    private final ChatRoomInfo room;
    private boolean selected;

    public ChatRoomRow(ChatRoomInfo room, Consumer<ChatRoomInfo> onClick) {
        super(new BorderLayout(8, 0));
        this.room = room;
        setOpaque(true);
        setBackground(Theme.SURFACE);
        setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                Theme.pad(10, 12, 10, 12)));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
        setPreferredSize(new Dimension(280, 82));
        setAlignmentX(LEFT_ALIGNMENT);

        add(avatarBox(room), BorderLayout.WEST);
        add(texts(room), BorderLayout.CENTER);
        add(Theme.label(room.lastMessageAt == null ? "" : room.lastMessageAt.format(WHEN),
                Theme.TINY, Theme.TEXT_FAINT), BorderLayout.EAST);

        MouseListener click = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                onClick.accept(room);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                if (!selected) {
                    setBackground(new Color(0xF7F9FB));
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (!selected) {
                    setBackground(Theme.SURFACE);
                }
            }
        };
        addMouseTo(this, click);
    }

    /** 시안의 시각 표기 — 오늘은 '오후 2:31', 어제는 '어제', 그 전은 '11/24'. */
    private static String when(java.time.LocalDateTime at) {
        if (at == null) {
            return "";
        }
        java.time.LocalDate day = at.toLocalDate();
        java.time.LocalDate today = java.time.LocalDate.now();
        if (day.equals(today)) {
            return at.format(TODAY);
        }
        if (day.equals(today.minusDays(1))) {
            return "어제";
        }
        return at.format(WHEN);
    }

    /** 왼쪽 동그란 아바타. */
    private static JPanel avatarBox(ChatRoomInfo room) {
        JPanel box = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        box.setOpaque(false);
        box.add(Avatar.of(room.otherUsername, 34));
        return box;
    }

    /** 상대 아이디 + 읽기 전용 배지 줄. */
    private static JPanel header(ChatRoomInfo room) {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        top.setOpaque(false);
        top.add(Theme.label(room.otherUsername, Theme.BODY_BOLD, Theme.TEXT));
        if (room.postDeleted) {
            top.add(Badge.deleted());
        } else if (room.isReadOnly()) {
            top.add(Badge.ofStatus(PostStatus.COMPLETED));
        }
        return top;
    }

    /** 상대 아이디 · 게시글 제목 · 마지막 메시지를 세로로 쌓는다. */
    private static JPanel texts(ChatRoomInfo room) {
        JPanel top = header(room);
        JLabel title = Theme.label(room.postTitle, Theme.SMALL, Theme.PRIMARY);
        JLabel preview = Theme.label(preview(room), Theme.SMALL, Theme.TEXT_FAINT);

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        Theme.alignLeft(top, title, preview);
        box.add(top);
        box.add(Box.createVerticalStrut(2));
        box.add(title);
        box.add(Box.createVerticalStrut(2));
        box.add(preview);
        return box;
    }

    /** 목록에 한 줄로 보여 줄 마지막 메시지 미리보기. */
    private static String preview(ChatRoomInfo room) {
        if (room.lastMessage == null || room.lastMessage.isBlank()) {
            return "아직 메시지가 없습니다.";
        }
        String one = room.lastMessage.replaceAll("\s+", " ").trim();
        return one.length() <= 28 ? one : one.substring(0, 28) + "…";
    }

    public ChatRoomInfo room() {
        return room;
    }

    /** 지금 열려 있는 방인지 표시한다. 시안처럼 왼쪽에 녹색 막대를 둔다. */
    public void setSelected(boolean selected) {
        this.selected = selected;
        setBackground(selected ? Theme.PRIMARY_SOFT : Theme.SURFACE);
        repaint();
    }

    @Override
    protected void paintComponent(java.awt.Graphics g) {
        super.paintComponent(g);
        if (selected) {
            g.setColor(Theme.PRIMARY);
            g.fillRect(0, 0, 4, getHeight());
        }
    }

    private static void addMouseTo(Component c, MouseListener listener) {
        c.addMouseListener(listener);
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                addMouseTo(child, listener);
            }
        }
    }
}
