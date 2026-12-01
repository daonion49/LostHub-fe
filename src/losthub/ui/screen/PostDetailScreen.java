package losthub.ui.screen;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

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
 * 게시글 상세 화면. Figma 4번 '게시글 상세' 시안 / UC-04.
 *
 * <p>왼쪽에 큰 사진과 썸네일, 오른쪽에 배지·물품명·정보 카드·설명 상자·안내·채팅 버튼을 둔다(R-14).
 *
 * <p>담당 구분: 작성자용 관리 버튼(수정·완료·삭제, Figma 9·10·11번 화면)은 팀원(강다언) 담당이다.
 * 이 화면은 조회와 채팅 시작(R-16)까지를 맡는다.
 */
public final class PostDetailScreen implements Screen {

    private static final int PHOTO = 400;
    private static final int THUMB = 56;

    private final Nav nav;
    private final long postId;
    private final JPanel root = new JPanel(new BorderLayout());
    private final JPanel body = new JPanel(new BorderLayout(28, 0));

    private PhotoBox mainPhoto;

    public PostDetailScreen(Nav nav, long postId) {
        this.nav = nav;
        this.postId = postId;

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
        root.setBorder(Theme.pad(18, 32, 20, 32));
        root.add(backRow(), BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
    }

    private JComponent backRow() {
        FlatButton back = FlatButton.ghost("← 목록으로").withHeight(30);
        back.addActionListener(e -> nav.goBack());

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        row.add(back);
        row.setBorder(Theme.pad(0, 0, 12, 0));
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
        showNotice("불러오는 중입니다…", Theme.TEXT_SUB);
        Async.run(
                () -> Api.get().getPost(postId),
                this::render,
                error -> {
                    showNotice(error.getMessage(), Theme.DANGER);
                    if (error.isUnauthorized()) {
                        nav.handleApiError(root, error);
                    }
                });
    }

    private void showNotice(String text, Color color) {
        body.removeAll();
        JLabel label = new JLabel(text, JLabel.CENTER);
        label.setFont(Theme.BODY);
        label.setForeground(color);
        label.setBorder(Theme.pad(70, 12, 70, 12));
        body.add(label, BorderLayout.CENTER);
        body.revalidate();
        body.repaint();
    }

    private void render(Post post) {
        body.removeAll();
        body.add(photos(post), BorderLayout.WEST);
        body.add(info(post), BorderLayout.CENTER);
        body.revalidate();
        body.repaint();
    }

    // ------------------------------------------------------------------
    // 왼쪽: 큰 사진과 썸네일
    // ------------------------------------------------------------------

    private JComponent photos(Post post) {
        mainPhoto = new PhotoBox(post.initial(), PHOTO, PHOTO, 16);
        mainPhoto.setAlignmentX(Component.LEFT_ALIGNMENT);
        List<String> urls = post.imageUrls;
        if (!urls.isEmpty()) {
            ImageLoader.loadCover(urls.get(0), PHOTO, PHOTO, mainPhoto::setImage);
        }

        JPanel thumbs = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        thumbs.setOpaque(false);
        thumbs.setAlignmentX(Component.LEFT_ALIGNMENT);
        int shown = Math.max(1, urls.size());
        for (int i = 0; i < Math.min(3, shown); i++) {
            PhotoBox thumb = new PhotoBox(post.initial(), THUMB, THUMB, 10);
            thumb.setSelected(i == 0);
            thumb.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if (i < urls.size()) {
                String url = urls.get(i);
                ImageLoader.loadCover(url, THUMB, THUMB, thumb::setImage);
                thumb.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        ImageLoader.loadCover(url, PHOTO, PHOTO, mainPhoto::setImage);
                        for (Component c : thumbs.getComponents()) {
                            if (c instanceof PhotoBox) {
                                ((PhotoBox) c).setSelected(c == thumb);
                            }
                        }
                    }
                });
            }
            thumbs.add(thumb);
        }

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.add(mainPhoto);
        box.add(Box.createVerticalStrut(12));
        box.add(thumbs);
        return box;
    }

    // ------------------------------------------------------------------
    // 오른쪽: 배지·제목·정보 카드·설명·안내·버튼
    // ------------------------------------------------------------------

    private JComponent info(Post post) {
        JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        badges.setOpaque(false);
        badges.add(Badge.ofType(post.type));
        badges.add(Badge.ofPostState(post));
        badges.setAlignmentX(Component.LEFT_ALIGNMENT);
        badges.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        JLabel title = Theme.label(post.title, Theme.bold(26), Theme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.add(badges);
        box.add(Box.createVerticalStrut(10));
        box.add(title);
        box.add(Box.createVerticalStrut(18));
        box.add(factCard(post));
        box.add(Box.createVerticalStrut(14));
        box.add(descriptionBox(post));
        box.add(Box.createVerticalStrut(12));
        box.add(actions(post));
        return box;
    }

    /** 카테고리·장소·날짜·특징·작성자를 담은 흰 카드. */
    private JComponent factCard(Post post) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        Theme.asCard(card, 18);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(fact("카테고리", post.category == null ? "미지정" : post.category.label));
        card.add(fact("장소", post.place == null || post.place.isBlank() ? "미지정"
                : post.place + (post.placeDetail == null ? "" : " " + post.placeDetail)));
        card.add(fact("날짜", post.eventDate == null ? "미입력" : post.eventDate.toString()));
        card.add(fact("특징", post.features == null || post.features.isBlank()
                ? "미입력" : post.features));
        card.add(fact("작성자", post.authorName == null ? "알 수 없음" : post.authorName));
        return card;
    }

    private JComponent fact(String name, String value) {
        JLabel label = Theme.label(name, Theme.SMALL, Theme.TEXT_SUB);
        label.setPreferredSize(new Dimension(76, 26));

        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.add(label, BorderLayout.WEST);
        row.add(Theme.label(value, Theme.BODY, Theme.TEXT), BorderLayout.CENTER);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        return row;
    }

    /** '설명' 제목이 붙은 모래색 상자. */
    private JComponent descriptionBox(Post post) {
        JTextArea text = new JTextArea(post.description == null || post.description.isBlank()
                ? "상세 설명이 없습니다." : post.description);
        text.setFont(Theme.BODY);
        text.setForeground(Theme.TEXT);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setEditable(false);
        text.setOpaque(false);
        text.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel heading = Theme.label("설명", Theme.font(Font.BOLD, 12), Theme.TEXT);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel box = new RoundBox(Theme.OLIVE, Theme.OLIVE);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(Theme.pad(14, 16, 16, 16));
        box.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.add(heading);
        box.add(Box.createVerticalStrut(8));
        box.add(text);
        return box;
    }

    /** 안내 상자와 '채팅으로 문의하기' 버튼(R-16, UC-05 E1·E2). */
    private JComponent actions(Post post) {
        long me = Session.currentUserId();

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setAlignmentX(Component.LEFT_ALIGNMENT);

        if (post.canStartChat(me)) {
            box.add(guide("본인 확인 질문은 채팅에서 진행돼요. 물건의 특징을 설명할 준비를 해 주세요."));
            box.add(Box.createVerticalStrut(12));

            FlatButton chat = FlatButton.primary("채팅으로 문의하기").withHeight(46);
            chat.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            chat.setAlignmentX(Component.LEFT_ALIGNMENT);
            chat.addActionListener(e -> startChat(chat, post));
            box.add(chat);
        } else if (post.isMine(me)) {
            box.add(guide("내가 등록한 글입니다. 수정·완료·삭제는 MY 페이지에서 할 수 있습니다."));
        } else if (post.status == PostStatus.COMPLETED) {
            box.add(guide("완료된 게시글입니다. 새 채팅을 시작할 수 없습니다."));
        }
        return box;
    }

    /** 녹색 테두리 안내 상자. */
    private JComponent guide(String text) {
        JLabel label = Theme.label(text, Theme.SMALL, Theme.TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel box = new RoundBox(Color.WHITE, Theme.PRIMARY);
        box.setLayout(new BorderLayout());
        box.setBorder(Theme.pad(12, 16, 12, 16));
        box.setAlignmentX(Component.LEFT_ALIGNMENT);
        box.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        box.add(label, BorderLayout.CENTER);
        return box;
    }

    private void startChat(FlatButton button, Post post) {
        button.setEnabled(false);
        Async.run(
                () -> Api.get().openChat(post.id),
                room -> {
                    button.setEnabled(true);
                    nav.openChatRoom(room);
                },
                error -> {
                    button.setEnabled(true);
                    nav.handleApiError(root, error);
                });
    }

    // ------------------------------------------------------------------
    // 조각
    // ------------------------------------------------------------------

    /** 사진 자리. 사진이 없으면 모래색 바탕에 물품명 첫 글자를 띄운다. */
    private static final class PhotoBox extends JComponent {

        private static final long serialVersionUID = 1L;

        private final String initial;
        private final int arc;
        private Image image;
        private boolean selected;

        PhotoBox(String initial, int width, int height, int radius) {
            this.initial = initial;
            this.arc = radius * 2;
            setPreferredSize(new Dimension(width, height));
            setMinimumSize(new Dimension(width, height));
            setMaximumSize(new Dimension(width, height));
        }

        void setImage(Image image) {
            this.image = image;
            repaint();
        }

        void setSelected(boolean selected) {
            this.selected = selected;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, w - 1, h - 1, arc, arc);

            if (image != null) {
                Graphics2D clipped = (Graphics2D) g2.create();
                clipped.clip(shape);
                clipped.drawImage(image, 0, 0, w, h, null);
                clipped.dispose();
            } else {
                g2.setColor(Theme.OLIVE);
                g2.fill(shape);
                g2.setColor(Theme.OLIVE_FAINT);
                g2.setFont(Theme.bold(Math.max(14, h / 4)));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(initial, (w - fm.stringWidth(initial)) / 2,
                        h / 2 + fm.getAscent() / 2 - 4);
            }
            if (selected) {
                g2.setColor(Theme.PRIMARY);
                g2.draw(shape);
            }
            g2.dispose();
        }
    }

    /** 둥근 상자(설명·안내에 쓴다). */
    private static final class RoundBox extends JPanel {

        private static final long serialVersionUID = 1L;

        private final Color fill;
        private final Color border;

        RoundBox(Color fill, Color border) {
            this.fill = fill;
            this.border = border;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
            g2.setColor(border);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
