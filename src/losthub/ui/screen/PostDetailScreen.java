package losthub.ui.screen;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;

import losthub.core.Api;
import losthub.core.Session;
import losthub.model.Post;
import losthub.model.PostStatus;
import losthub.ui.Async;
import losthub.ui.Nav;
import losthub.ui.Screen;
import losthub.ui.Theme;
import losthub.ui.comp.Badge;
import losthub.ui.comp.FlatButton;
import losthub.ui.comp.ImageLoader;

/**
 * 게시글 상세 화면(읽기 + 채팅 시작). 보고서 31쪽 시안 / UC-04.
 *
 * <p>담당 구분: 상세 화면의 작성자 관리 버튼(수정·완료·삭제, 보고서 32~34쪽)은 팀원(강다언) 담당이다.
 * 이 화면은 탐색·채팅 흐름을 잇기 위한 조회와 '채팅으로 문의하기'(R-16)까지를 담는다.
 */
public final class PostDetailScreen implements Screen {

    private static final int MAIN_IMAGE = 320;
    private static final int THUMB = 72;

    private final Nav nav;
    private final long postId;
    private final JPanel root = new JPanel(new BorderLayout());
    private final JPanel body = new JPanel();

    private Post post;

    public PostDetailScreen(Nav nav, long postId) {
        this.nav = nav;
        this.postId = postId;

        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(body, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(holder);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(18);

        root.setBackground(Theme.BG);
        root.setBorder(Theme.pad(18, 24, 18, 24));
        root.add(topRow(), BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
    }

    private JComponent topRow() {
        FlatButton back = FlatButton.ghost("← 목록으로").withHeight(30);
        back.addActionListener(e -> nav.showMain());

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        row.add(back);
        row.setBorder(Theme.pad(0, 0, 10, 0));
        return row;
    }

    @Override
    public JComponent component() {
        return root;
    }

    @Override
    public String title() {
        return "게시글";
    }

    @Override
    public void onShow() {
        body.removeAll();
        body.add(notice("불러오는 중입니다…"));
        body.revalidate();
        body.repaint();

        Async.run(
                () -> Api.get().getPost(postId),
                loaded -> {
                    post = loaded;
                    render(loaded);
                },
                error -> {
                    body.removeAll();
                    body.add(notice(error.getMessage()));
                    body.revalidate();
                    body.repaint();
                    if (error.isUnauthorized()) {
                        nav.handleApiError(root, error);
                    }
                });
    }

    private void render(Post p) {
        body.removeAll();

        JPanel card = new JPanel(new BorderLayout(24, 0));
        Theme.asCard(card, 22);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(images(p), BorderLayout.WEST);
        card.add(info(p), BorderLayout.CENTER);

        body.add(card);
        body.add(Box.createVerticalStrut(14));
        body.add(actions(p));
        body.revalidate();
        body.repaint();
    }

    /** 큰 사진 하나와 썸네일(최대 3장)을 보여 준다(R-14). */
    private JComponent images(Post p) {
        JLabel main = new JLabel();
        main.setPreferredSize(new Dimension(MAIN_IMAGE, MAIN_IMAGE));
        main.setIcon(ImageLoader.placeholder(MAIN_IMAGE));
        main.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        ImageLoader.load(p.thumbnailUrl(), MAIN_IMAGE, main::setIcon);

        JPanel thumbs = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        thumbs.setOpaque(false);
        List<String> urls = p.imageUrls();
        for (String url : urls) {
            JLabel thumb = new JLabel();
            thumb.setPreferredSize(new Dimension(THUMB, THUMB));
            thumb.setIcon(ImageLoader.placeholder(THUMB));
            thumb.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
            thumb.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            ImageLoader.load(url, THUMB, thumb::setIcon);
            thumb.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    ImageLoader.load(url, MAIN_IMAGE, main::setIcon);
                }
            });
            thumbs.add(thumb);
        }
        if (urls.isEmpty()) {
            thumbs.add(Theme.label("첨부된 사진이 없습니다.", Theme.TINY, Theme.TEXT_FAINT));
        }

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        Theme.alignLeft(main, thumbs);
        box.add(main);
        box.add(Box.createVerticalStrut(8));
        box.add(thumbs);
        return box;
    }

    private JComponent info(Post p) {
        JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        badges.setOpaque(false);
        badges.add(Badge.ofType(p.type()));
        badges.add(Badge.ofPostState(p));
        badges.setAlignmentX(Component.LEFT_ALIGNMENT);
        badges.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JLabel name = Theme.label(p.itemName(), Theme.TITLE, Theme.TEXT);
        name.setAlignmentX(Component.LEFT_ALIGNMENT);

        box.add(badges);
        box.add(Box.createVerticalStrut(8));
        box.add(name);
        box.add(Box.createVerticalStrut(16));
        box.add(field("카테고리", p.category() == losthub.model.Category.UNSPECIFIED
                ? "미지정" : p.category().label()));
        box.add(field("장소", p.location() == losthub.model.PlaceGroup.UNSPECIFIED
                ? "미지정" : p.location().label()));
        box.add(field("세부 위치", p.placeDetail() == null ? "미입력" : p.placeDetail()));
        box.add(field("분실·습득 날짜", p.eventDate() == null ? "미입력" : p.eventDate().toString()));
        box.add(field("특징", p.features() == null ? "미입력" : p.features()));
        box.add(Box.createVerticalStrut(8));
        box.add(Theme.label("상세 설명", Theme.SMALL, Theme.TEXT_SUB));
        box.add(Box.createVerticalStrut(4));
        box.add(description(p.description()));
        return box;
    }

    private JComponent field(String name, String value) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        JLabel label = Theme.label(name, Theme.SMALL, Theme.TEXT_SUB);
        label.setPreferredSize(new Dimension(110, 24));
        row.add(label, BorderLayout.WEST);
        row.add(Theme.label(value, Theme.BODY, Theme.TEXT), BorderLayout.CENTER);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        return row;
    }

    private JComponent description(String text) {
        JTextArea area = new JTextArea(text == null ? "미입력" : text);
        area.setFont(Theme.BODY);
        area.setForeground(text == null ? Theme.TEXT_FAINT : Theme.TEXT);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setOpaque(false);
        area.setBorder(Theme.pad(0));
        area.setAlignmentX(Component.LEFT_ALIGNMENT);
        return area;
    }

    /** 채팅으로 문의하기. 진행 중·미삭제·남의 글에서만 보인다(R-16, UC-05 E1·E2). */
    private JComponent actions(Post p) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        long me = Session.currentUserId();
        if (p.canStartChat(me)) {
            FlatButton chat = FlatButton.primary("채팅으로 문의하기").withHeight(42);
            chat.addActionListener(e -> startChat(chat, p));
            row.add(chat);
            row.add(Theme.label("물건의 특징을 물어 소유 여부를 확인한 뒤 인계 시간과 장소를 정해 주세요.",
                    Theme.SMALL, Theme.TEXT_SUB));
        } else if (p.isMine(me)) {
            row.add(Theme.label("내가 등록한 글입니다. 수정·완료·삭제는 MY 페이지에서 할 수 있습니다.",
                    Theme.SMALL, Theme.TEXT_SUB));
        } else if (p.status() == PostStatus.COMPLETED) {
            row.add(Theme.label("완료된 게시글입니다. 새 채팅을 시작할 수 없습니다.",
                    Theme.SMALL, Theme.TEXT_SUB));
        }
        return row;
    }

    private void startChat(FlatButton button, Post p) {
        button.setEnabled(false);
        Async.run(
                () -> Api.get().openChat(p.postId()),
                room -> {
                    button.setEnabled(true);
                    nav.openChatRoom(room);
                },
                error -> {
                    button.setEnabled(true);
                    nav.handleApiError(root, error);
                });
    }

    private JLabel notice(String text) {
        JLabel label = new JLabel(text, JLabel.CENTER);
        label.setFont(Theme.BODY);
        label.setForeground(Theme.TEXT_SUB);
        label.setBorder(Theme.pad(60, 12, 60, 12));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));
        return label;
    }
}
