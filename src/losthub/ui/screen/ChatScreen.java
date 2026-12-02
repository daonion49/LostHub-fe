package losthub.ui.screen;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;

import losthub.core.Api;
import losthub.core.ChatSocket;
import losthub.core.Session;
import losthub.model.ChatRoomInfo;
import losthub.model.Message;
import losthub.ui.Async;
import losthub.ui.Dialogs;
import losthub.ui.Nav;
import losthub.ui.Screen;
import losthub.ui.Theme;
import losthub.ui.comp.ChatBubble;
import losthub.ui.comp.ChatRoomRow;
import losthub.ui.comp.FlatButton;
import losthub.ui.comp.HintTextField;

/**
 * 대화 목록 + 채팅방 화면. 보고서 35~37쪽 시안 / UC-05.
 *
 * <p>왼쪽에 내가 참여 중인 대화 목록(R-19), 오른쪽에 선택한 채팅방을 보여 준다.
 * 메시지는 WebSocket 으로 실시간으로 주고받고(R-17), 연결이 없으면 HTTP 로 보낸다.
 * 완료·삭제된 글의 채팅은 입력칸과 전송 버튼을 막는다(R-20).
 */
public final class ChatScreen implements Screen {

    private final Nav nav;
    private final JPanel root = new JPanel(new BorderLayout());

    // 왼쪽: 대화 목록
    private final JPanel roomList = new JPanel();
    private final JLabel roomListNotice = Theme.sub("불러오는 중입니다…");
    private final List<ChatRoomRow> rows = new ArrayList<>();

    // 오른쪽: 채팅방
    private final JLabel roomTitle = Theme.heading("대화를 선택해 주세요");
    private final JLabel roomSubtitle = Theme.sub("");
    private final JLabel guideLabel = Theme.label("", Theme.SMALL, Theme.PRIMARY_DARK);
    private final JPanel guideBar = new JPanel(new BorderLayout());
    private final JPanel messagePanel = new JPanel();
    private final JScrollPane messageScroll;
    private final HintTextField input = new HintTextField("메시지를 입력하세요", 40);
    private final FlatButton sendButton = FlatButton.primary("전송");
    private final JLabel connectionLabel = Theme.label("", Theme.TINY, Theme.TEXT_FAINT);
    private final FlatButton openPostButton = FlatButton.ghost("게시글 보기").withHeight(28);

    private final JPanel headerAvatar = new JPanel(new java.awt.BorderLayout());
    private final JPanel statusBadgeBox = new JPanel(new java.awt.FlowLayout(
            java.awt.FlowLayout.RIGHT, 0, 0));

    private ChatRoomInfo currentRoom;
    private ChatSocket socket;
    private final Set<Long> shownMessageIds = new LinkedHashSet<>();

    public ChatScreen(Nav nav) {
        this.nav = nav;

        messagePanel.setLayout(new BoxLayout(messagePanel, BoxLayout.Y_AXIS));
        messagePanel.setOpaque(false);
        messagePanel.setBorder(Theme.pad(14, 16, 14, 16));
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(messagePanel, BorderLayout.NORTH);
        messageScroll = new JScrollPane(holder);
        messageScroll.setBorder(null);
        messageScroll.setOpaque(false);
        messageScroll.getViewport().setOpaque(true);
        messageScroll.getViewport().setBackground(Theme.BG);
        messageScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        messageScroll.getVerticalScrollBar().setUnitIncrement(18);

        root.setBackground(Theme.BG);
        root.setBorder(Theme.pad(18, 24, 18, 24));
        root.add(leftPane(), BorderLayout.WEST);
        root.add(rightPane(), BorderLayout.CENTER);

        sendButton.addActionListener(e -> trySend());
        input.addActionListener(e -> trySend());
        openPostButton.addActionListener(e -> {
            if (currentRoom != null && !currentRoom.postDeleted) {
                nav.showPostDetail(currentRoom.postId);
            }
        });
        setRoomControlsEnabled(false, null);
    }

    // ------------------------------------------------------------------
    // 왼쪽: 대화 목록
    // ------------------------------------------------------------------

    private JComponent leftPane() {
        roomList.setLayout(new BoxLayout(roomList, BoxLayout.Y_AXIS));
        roomList.setOpaque(true);
        roomList.setBackground(Theme.SURFACE);

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(true);
        holder.setBackground(Theme.SURFACE);
        holder.add(roomList, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(holder);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);

        FlatButton refresh = FlatButton.ghost("새로고침").withHeight(28);
        refresh.addActionListener(e -> loadRooms());

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(true);
        header.setBackground(Theme.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                Theme.pad(10, 12, 10, 8)));
        header.add(Theme.label("대화 목록", Theme.H1, Theme.TEXT), BorderLayout.WEST);
        header.add(refresh, BorderLayout.EAST);

        JPanel pane = new JPanel(new BorderLayout());
        pane.setBackground(Theme.SURFACE);
        pane.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1, true));
        pane.setPreferredSize(new Dimension(300, 100));
        pane.add(header, BorderLayout.NORTH);
        pane.add(scroll, BorderLayout.CENTER);
        return pane;
    }

    // ------------------------------------------------------------------
    // 오른쪽: 채팅방
    // ------------------------------------------------------------------

    private JComponent rightPane() {
        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        Theme.alignLeft(roomTitle, roomSubtitle);
        titleBox.add(roomTitle);
        titleBox.add(Box.createVerticalStrut(2));
        titleBox.add(roomSubtitle);

        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        headerRight.setOpaque(false);
        headerRight.add(connectionLabel);
        headerRight.add(openPostButton);
        headerRight.add(statusBadgeBox);

        JPanel headerLeft = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 10, 0));
        headerLeft.setOpaque(false);
        headerLeft.add(headerAvatar);
        headerLeft.add(titleBox);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(true);
        header.setBackground(Theme.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                Theme.pad(12, 16, 12, 12)));
        header.add(headerLeft, BorderLayout.WEST);
        header.add(headerRight, BorderLayout.EAST);

        // R-18: 소유 여부 확인과 반환 장소·시간 협의를 돕는 안내 문구
        guideBar.setOpaque(true);
        guideBar.setBackground(Theme.PRIMARY_SOFT);
        guideBar.setBorder(Theme.pad(8, 16, 8, 16));
        guideBar.add(guideLabel, BorderLayout.CENTER);
        guideBar.setVisible(false);

        input.withHeight(40);
        sendButton.withHeight(40);

        JPanel inputRow = new JPanel(new BorderLayout(8, 0));
        inputRow.setOpaque(true);
        inputRow.setBackground(Theme.SURFACE);
        inputRow.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                Theme.pad(12, 16, 12, 16)));
        inputRow.add(input, BorderLayout.CENTER);
        inputRow.add(sendButton, BorderLayout.EAST);

        JPanel center = new JPanel(new BorderLayout());
        center.setBackground(Theme.BG);      // 시안의 크림색 대화 배경
        center.add(guideBar, BorderLayout.NORTH);
        center.add(messageScroll, BorderLayout.CENTER);

        JPanel pane = new JPanel(new BorderLayout());
        pane.setBackground(Theme.BG);
        pane.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 0));

        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Theme.BG);
        card.setBorder(BorderFactory.createLineBorder(Theme.BORDER, 1, true));
        card.add(header, BorderLayout.NORTH);
        card.add(center, BorderLayout.CENTER);
        card.add(inputRow, BorderLayout.SOUTH);
        pane.add(card, BorderLayout.CENTER);
        return pane;
    }

    // ------------------------------------------------------------------
    // Screen
    // ------------------------------------------------------------------

    @Override
    public JComponent component() {
        return root;
    }

    @Override
    public String title() {
        return "대화";
    }

    @Override
    public void onShow() {
        loadRooms();
        connectSocket();
    }

    @Override
    public void onHide() {
        closeSocket();
    }

    /**
     * 열 방을 지정한다. null 이면 목록만 보여 준다.
     * 다른 화면(게시글 상세의 '채팅으로 문의하기')에서 넘어올 때 쓴다.
     */
    public void selectRoom(ChatRoomInfo room) {
        this.currentRoom = room;
        if (room == null) {
            clearRoomView();
        } else {
            openRoom(room);
        }
    }

    // ------------------------------------------------------------------
    // 대화 목록 불러오기
    // ------------------------------------------------------------------

    private void loadRooms() {
        roomList.removeAll();
        rows.clear();
        roomListNotice.setText("불러오는 중입니다…");
        roomListNotice.setBorder(Theme.pad(20, 14, 20, 14));
        roomList.add(roomListNotice);
        roomList.revalidate();
        roomList.repaint();

        Async.run(
                () -> Api.get().getChatRooms(),
                this::renderRooms,
                error -> {
                    roomList.removeAll();
                    roomListNotice.setText("대화 목록을 불러오지 못했습니다.");
                    roomList.add(roomListNotice);
                    roomList.revalidate();
                    nav.handleApiError(root, error);
                });
    }

    private void renderRooms(List<ChatRoomInfo> allRooms) {
        // 메시지가 한 번도 오가지 않은 방은 목록에서 숨긴다
        List<ChatRoomInfo> rooms = new java.util.ArrayList<>();
        for (ChatRoomInfo r : allRooms) {
            boolean hasMessage = r.lastMessage != null && !r.lastMessage.isEmpty();
            boolean opened = currentRoom != null && r.chatRoomId == currentRoom.chatRoomId;
            if (hasMessage || opened) {
                rooms.add(r);
            }
        }
        roomList.removeAll();
        rows.clear();
        if (rooms.isEmpty()) {
            roomListNotice.setText("참여 중인 대화가 없습니다.");
            roomList.add(roomListNotice);
            roomList.revalidate();
            roomList.repaint();
            return;
        }
        for (ChatRoomInfo room : rooms) {
            ChatRoomRow row = new ChatRoomRow(room, this::openRoom);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            rows.add(row);
            roomList.add(row);
        }
        roomList.revalidate();
        roomList.repaint();

        // 이전에 보고 있던 방이 있으면 계속 열어 둔다.
        if (currentRoom != null) {
            highlightSelected(currentRoom.chatRoomId);
            for (ChatRoomInfo room : rooms) {
                if (room.chatRoomId == currentRoom.chatRoomId) {
                    currentRoom = room;
                    applyRoomHeader(room);
                    break;
                }
            }
        }
    }

    private void highlightSelected(long chatRoomId) {
        for (ChatRoomRow row : rows) {
            row.setSelected(row.room().chatRoomId == chatRoomId);
        }
    }

    // ------------------------------------------------------------------
    // 채팅방 열기
    // ------------------------------------------------------------------

    private void openRoom(ChatRoomInfo room) {
        currentRoom = room;
        shownMessageIds.clear();
        highlightSelected(room.chatRoomId);
        applyRoomHeader(room);
        if (socket != null) {
            socket.joinRoom(room.chatRoomId);   // 서버는 방마다 따로 연결한다
        }

        messagePanel.removeAll();
        messagePanel.add(centerNotice("불러오는 중입니다…"));
        messagePanel.revalidate();
        messagePanel.repaint();

        long roomId = room.chatRoomId;
        Async.run(
                () -> Api.get().getMessages(roomId),
                messages -> {
                    if (currentRoom == null || currentRoom.chatRoomId != roomId) {
                        return;         // 그 사이에 다른 방으로 옮겼으면 버린다.
                    }
                    messagePanel.removeAll();
                    if (messages.isEmpty()) {
                        messagePanel.add(centerNotice("아직 주고받은 메시지가 없습니다."));
                    } else {
                        for (Message m : messages) {
                            appendBubble(m);
                        }
                    }
                    messagePanel.revalidate();
                    messagePanel.repaint();
                    scrollToBottom();
                },
                error -> {
                    messagePanel.removeAll();
                    messagePanel.add(centerNotice("대화를 불러오지 못했습니다."));
                    messagePanel.revalidate();
                    nav.handleApiError(root, error);
                });
    }

    private void applyRoomHeader(ChatRoomInfo room) {
        roomTitle.setText(room.otherUsername);
        roomSubtitle.setText(room.postTitle);

        headerAvatar.removeAll();
        headerAvatar.setOpaque(false);
        headerAvatar.add(losthub.ui.comp.Avatar.of(room.otherUsername, 36));
        headerAvatar.revalidate();

        statusBadgeBox.removeAll();
        statusBadgeBox.setOpaque(false);
        if (room.postDeleted) {
            statusBadgeBox.add(losthub.ui.comp.Badge.deleted());
        } else {
            statusBadgeBox.add(losthub.ui.comp.Badge.ofStatus(room.postStatus));
        }
        statusBadgeBox.revalidate();
        openPostButton.setVisible(!room.postDeleted);

        String readOnly = readOnlyNotice(room);
        if (readOnly != null) {
            // 시안 13·14번도 진행 중일 때와 같은 모래색 띠를 쓴다.
            guideBar.setBackground(Theme.OLIVE);
            guideLabel.setForeground(Theme.TEXT);
            guideLabel.setText(readOnly);
        } else {
            guideBar.setBackground(Theme.OLIVE);
            guideLabel.setForeground(Theme.TEXT);
            guideLabel.setText("채팅으로 소유 여부를 확인하고, 반환 장소와 시간을 정해 보세요."
                    + " 물건의 특징을 자세히 알려 주면 도움이 돼요.");
        }
        guideBar.setVisible(true);
        setRoomControlsEnabled(!room.isReadOnly(), readOnly);
    }

    /** 읽기 전용인 이유를 알리는 문구. 메시지를 보낼 수 있으면 null(R-20). */
    private static String readOnlyNotice(ChatRoomInfo room) {
        if (room.postDeleted) {
            return "이 게시글은 작성자에 의해 삭제되었습니다. 기존 대화만 확인할 수 있습니다.";
        }
        if (room.postStatus == losthub.model.PostStatus.COMPLETED) {
            return "반환 또는 회수가 완료된 게시글입니다. 기존 대화만 확인할 수 있습니다.";
        }
        return null;
    }

    private void clearRoomView() {
        currentRoom = null;
        headerAvatar.removeAll();
        headerAvatar.revalidate();
        statusBadgeBox.removeAll();
        statusBadgeBox.revalidate();
        roomTitle.setText("대화를 선택해 주세요");
        roomSubtitle.setText("");
        guideBar.setVisible(false);
        openPostButton.setVisible(false);
        messagePanel.removeAll();
        messagePanel.add(centerNotice("왼쪽에서 대화를 선택하면 내용이 표시됩니다."));
        messagePanel.revalidate();
        messagePanel.repaint();
        setRoomControlsEnabled(false, null);
        highlightSelected(-1);
    }

    /** 입력칸과 전송 버튼을 켜고 끈다. 읽기 전용이면 안내 문구를 입력칸 자리에 쓴다(R-20). */
    private void setRoomControlsEnabled(boolean enabled, String readOnlyNotice) {
        input.setEnabled(enabled);
        sendButton.setEnabled(enabled);
        if (!enabled) {
            input.setText("");
            input.setHint("더 이상 메시지를 보낼 수 없어요");    // 시안 13·14번
            input.setToolTipText(readOnlyNotice);
        } else {
            input.setHint("메시지를 입력하세요");
            input.setToolTipText(null);
        }
    }

    // ------------------------------------------------------------------
    // 메시지 전송
    // ------------------------------------------------------------------

    private void trySend() {
        if (currentRoom == null) {
            return;
        }
        if (currentRoom.isReadOnly()) {
            losthub.ui.common.Popup.show(root, losthub.ui.common.Popup.Spec.info(
                    "메시지를 보낼 수 없어요", readOnlyNotice(currentRoom)));
            return;
        }
        String text = input.getText();
        if (Message.isBlank(text)) {
            // 팝업 ⑧: 공백만 있는 메시지는 보내지 않는다(R-17, UC-05 E3).
            losthub.ui.common.Popups.emptyMessage(root);    // 팝업 ⑧
            input.setText("");
            return;
        }
        String content = text.trim();
        input.setText("");

        // WebSocket 이 열려 있으면 그쪽으로, 아니면 HTTP 로 보낸다.
        if (socket != null && socket.isOpen() && socket.send(currentRoom.chatRoomId, content)) {
            return;
        }
        long roomId = currentRoom.chatRoomId;
        sendButton.setEnabled(false);
        Async.run(
                () -> Api.get().sendMessage(roomId, content),
                saved -> {
                    sendButton.setEnabled(currentRoom != null && !currentRoom.isReadOnly());
                    showIncoming(saved);
                },
                error -> {
                    sendButton.setEnabled(currentRoom != null && !currentRoom.isReadOnly());
                    input.setText(content);         // 실패하면 입력 내용을 돌려준다
                    nav.handleApiError(root, error);
                });
    }

    /** 서버에서 온 메시지를 화면에 더한다. 같은 메시지를 두 번 그리지 않는다. */
    private void showIncoming(Message message) {
        if (currentRoom == null || message.chatRoomId != currentRoom.chatRoomId) {
            loadRooms();        // 다른 방 메시지면 목록 미리보기만 갱신한다
            return;
        }
        appendBubble(message);
        messagePanel.revalidate();
        messagePanel.repaint();
        scrollToBottom();
    }

    private void appendBubble(Message message) {
        if (message.messageId != 0 && !shownMessageIds.add(message.messageId)) {
            return;
        }
        // 안내 문구만 있던 상태면 지운다.
        for (Component c : messagePanel.getComponents()) {
            if (c instanceof JLabel) {
                messagePanel.remove(c);
            }
        }
        ChatBubble bubble = new ChatBubble(message, Session.currentUserId());
        bubble.setAlignmentX(Component.LEFT_ALIGNMENT);
        messagePanel.add(bubble);
        messagePanel.add(Box.createVerticalStrut(10));
    }

    private void scrollToBottom() {
        SwingUtilities.invokeLater(() -> {
            javax.swing.JScrollBar bar = messageScroll.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    private JLabel centerNotice(String text) {
        JLabel label = new JLabel(text, JLabel.CENTER);
        label.setFont(Theme.BODY);
        label.setForeground(Theme.TEXT_SUB);
        label.setBorder(Theme.pad(60, 12, 60, 12));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));
        return label;
    }

    // ------------------------------------------------------------------
    // WebSocket
    // ------------------------------------------------------------------

    private void connectSocket() {
        if (socket != null) {
            return;
        }
        socket = Api.get().openSocket(new ChatSocket.Listener() {
            @Override
            public void onMessage(Message message) {
                showIncoming(message);
            }

            @Override
            public void onStateChanged(boolean open, String notice) {
                connectionLabel.setForeground(open ? Theme.FOUND : Theme.DANGER);
                connectionLabel.setText(open ? "실시간 연결됨" : notice == null ? "연결 끊김" : notice);
            }
        });
        socket.connect();
        if (currentRoom != null) {
            socket.joinRoom(currentRoom.chatRoomId);   // 화면에 들어오기 전에 방이 정해진 경우
        }
    }

    private void closeSocket() {
        if (socket != null) {
            socket.close();
            socket = null;
        }
        connectionLabel.setText("");
    }
}
