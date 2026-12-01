package losthub.ui.post;

import losthub.api.Api;
import losthub.api.Session;
import losthub.model.Post;
import losthub.model.PostType;
import losthub.ui.Navigator;
import losthub.ui.common.Async;
import losthub.ui.common.Badge;
import losthub.ui.common.ImageBox;
import losthub.ui.common.Popups;
import losthub.ui.common.RoundedButton;
import losthub.ui.common.RoundedPanel;
import losthub.ui.common.ScrollPanel;
import losthub.ui.common.Theme;
import losthub.ui.common.WrapLabel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 게시글 상세 화면. 누가 보느냐/글 상태에 따라 세 가지 모습임.
 *   남의 글(진행 중)  → Figma 4  : [채팅으로 문의하기]
 *   내 글(진행 중)    → Figma 9  : [수정] [삭제] [완료 처리]   (완료 처리는 확인 창 Figma 10을 거침)
 *   완료된 글         → Figma 11 : 위쪽 "완료" 안내 띠 + (내 글이면) [삭제]만
 */
public class PostDetailPanel extends JPanel {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final int LEFT_W = 520;
    private static final int GAP = 40;

    private final Navigator nav;
    private final ScrollPanel content = new ScrollPanel(new BorderLayout());

    private Post post;
    private final List<WrapLabel> wrapFull = new ArrayList<>();   // 오른쪽 열 폭에 맞출 글
    private final List<WrapLabel> wrapInner = new ArrayList<>();  // 상자 안쪽 폭에 맞출 글 (폭 - 40)
    private final List<WrapLabel> wrapValue = new ArrayList<>();  // 정보 값 (폭 - 42 - 82)
    private final List<WrapLabel> wrapNote = new ArrayList<>();   // 안내 글 (폭 - 34)
    private JPanel mainRow;

    private ImageBox mainImage;
    private final List<ImageBox> thumbBoxes = new ArrayList<>();
    private BufferedImage[] loaded = new BufferedImage[0];
    private int selected;

    /** 서버에서 글을 받아 와서 보여줌. */
    public PostDetailPanel(Navigator nav, long postId) {
        this(nav);
        load(postId);
    }

    /** 이미 가진 글을 그대로 보여줌. (테스트·캡처용) */
    public PostDetailPanel(Navigator nav, Post post) {
        this(nav);
        show(post);
    }

    private PostDetailPanel(Navigator nav) {
        this.nav = nav;
        setLayout(new BorderLayout());
        setBackground(Theme.BG);
        add(content.wrap(), BorderLayout.CENTER);
    }

    private void load(long postId) {
        JLabel loading = new JLabel("불러오는 중…", JLabel.CENTER);
        loading.setFont(Theme.regular(14));
        loading.setForeground(Theme.SUB);
        content.removeAll();
        content.add(loading, BorderLayout.CENTER);
        Async.run(() -> Api.get().getPost(postId), this::show,
                e -> Popups.handle(this, e, () -> load(postId), nav));
    }

    // ---------------- 화면 그리기 ----------------

    private void show(Post p) {
        this.post = p;
        boolean mine = p.authorId == Session.userId();
        boolean done = p.isCompleted();

        wrapFull.clear();
        wrapInner.clear();
        wrapValue.clear();
        wrapNote.clear();
        thumbBoxes.clear();
        selected = 0;
        loaded = new BufferedImage[p.imageUrls.size()];

        JPanel page = new JPanel();
        page.setOpaque(false);
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBorder(BorderFactory.createEmptyBorder(32, 40, 40, 40));

        // ← 목록으로
        JLabel back = new JLabel("← 목록으로");
        back.setFont(Theme.bold(14));
        back.setForeground(Theme.SUB);
        back.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        back.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                nav.goBack();
            }
        });
        back.setAlignmentX(Component.LEFT_ALIGNMENT);
        page.add(back);
        page.add(Box.createVerticalStrut(20));

        // 완료된 글 안내 띠
        if (done) {
            RoundedPanel banner = new RoundedPanel(new BorderLayout(), Theme.SAND, null, 12);
            banner.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
            JLabel t = new JLabel(p.type == PostType.FOUND ? "반환이 완료된 글이에요" : "찾기가 완료된 글이에요");
            t.setFont(Theme.regular(13));
            t.setForeground(Theme.DEEP);
            banner.add(t);
            banner.setMaximumSize(new Dimension(Short.MAX_VALUE, 44));
            banner.setPreferredSize(new Dimension(10, 44));
            banner.setAlignmentX(Component.LEFT_ALIGNMENT);
            page.add(banner);
            page.add(Box.createVerticalStrut(20));
        }

        // 본문: 왼쪽 사진 / 오른쪽 정보
        mainRow = new JPanel(new GridBagLayout());
        mainRow.setOpaque(false);
        mainRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        GridBagConstraints gc = new GridBagConstraints();
        gc.anchor = GridBagConstraints.NORTHWEST;
        gc.gridy = 0;
        gc.gridx = 0;
        mainRow.add(buildPhotos(p), gc);
        gc.gridx = 1;
        gc.weightx = 1;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.insets = new Insets(0, GAP, 0, 0);
        mainRow.add(buildInfo(p, mine, done), gc);
        page.add(mainRow);

        mainRow.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyWidth();
            }
        });

        content.removeAll();
        content.add(page, BorderLayout.NORTH);
        applyWidth();
        content.revalidate();
        content.repaint();
        loadImages(p);
    }

    private JComponent buildPhotos(Post p) {
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));

        mainImage = new ImageBox(20, false, 96);
        mainImage.setLetter(p.initial());
        fixed(mainImage, LEFT_W, 420);
        mainImage.setAlignmentX(Component.LEFT_ALIGNMENT);
        left.add(mainImage);

        if (!p.imageUrls.isEmpty()) {
            left.add(Box.createVerticalStrut(12));
            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            row.setOpaque(false);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.setBorder(BorderFactory.createEmptyBorder(0, -10, 0, 0)); // FlowLayout의 왼쪽 여백 상쇄
            for (int i = 0; i < p.imageUrls.size(); i++) {
                final int idx = i;
                ImageBox th = new ImageBox(10, false, 24);
                th.setLetter(p.initial());
                th.setPreferredSize(new Dimension(72, 72));
                th.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                th.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        select(idx);
                    }
                });
                thumbBoxes.add(th);
                row.add(th);
            }
            row.setMaximumSize(new Dimension(LEFT_W, 72));
            row.setPreferredSize(new Dimension(LEFT_W, 72));
            left.add(row);
            thumbBoxes.get(0).setSelected(true);
        }
        return left;
    }

    private JComponent buildInfo(Post p, boolean mine, boolean done) {
        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));

        // 배지 줄: [습득물] [진행 중]
        JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        badges.setOpaque(false);
        badges.add(Badge.forType(p));
        badges.add(Badge.forStatus(p));
        badges.setBorder(BorderFactory.createEmptyBorder(0, -6, 0, 0));
        left(badges);
        badges.setMaximumSize(new Dimension(Short.MAX_VALUE, 24));
        badges.setPreferredSize(new Dimension(10, 24));
        right.add(badges);
        right.add(Box.createVerticalStrut(16));

        // 제목
        WrapLabel title = new WrapLabel(p.title, Theme.bold(30), Theme.INK, 560);
        wrapFull.add(title);
        left(title);
        right.add(title);
        right.add(Box.createVerticalStrut(16));

        // 정보 카드
        RoundedPanel info = new RoundedPanel(null, Theme.WHITE, Theme.SAND, 14);
        info.shadow();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBorder(BorderFactory.createEmptyBorder(19, 21, 19, 21));
        addInfoRow(info, "카테고리", p.category == null ? "미지정" : p.category.label, true);
        addInfoRow(info, "장소", p.place == null ? "미지정" : p.place, false);
        addInfoRow(info, "날짜", p.eventDate == null ? "-" : DATE_FMT.format(p.eventDate), false);
        addInfoRow(info, "특징", p.features == null || p.features.isBlank() ? "-" : p.features, false);
        addInfoRow(info, "작성자", p.authorName == null ? "-" : p.authorName, false);
        left(info);
        right.add(info);

        // 설명 상자 (내용이 있을 때만)
        if (p.description != null && !p.description.isBlank()) {
            right.add(Box.createVerticalStrut(16));
            RoundedPanel desc = new RoundedPanel(null, Theme.SAND, null, 14);
            desc.setLayout(new BoxLayout(desc, BoxLayout.Y_AXIS));
            desc.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
            JLabel h = new JLabel("설명");
            h.setFont(Theme.bold(13));
            h.setForeground(Theme.DEEP);
            left(h);
            desc.add(h);
            desc.add(Box.createVerticalStrut(6));
            WrapLabel body = new WrapLabel(p.description, Theme.regular(14), Theme.INK, 560);
            wrapInner.add(body);
            left(body);
            desc.add(body);
            left(desc);
            right.add(desc);
        }

        // 안내 + 버튼 (완료된 글에는 안내 없음)
        if (!done) {
            right.add(Box.createVerticalStrut(16));
            RoundedPanel note = new RoundedPanel(new BorderLayout(), null, Theme.GREEN, 12);
            note.setBorder(BorderFactory.createEmptyBorder(13, 17, 13, 17));
            WrapLabel nt = new WrapLabel(noteText(p, mine), Theme.regular(13), Theme.GREEN, 560);
            wrapNote.add(nt);
            note.add(nt);
            left(note);
            right.add(note);
        }

        if (!done || mine) {
            right.add(Box.createVerticalStrut(16));
            right.add(buildButtons(p, mine, done));
        }
        return right;
    }

    private static String noteText(Post p, boolean mine) {
        if (p.type == PostType.FOUND) {
            return "본인 확인 질문은 채팅에서 진행돼요. 물건의 특징을 설명할 준비를 해 주세요.";
        }
        return mine
                ? "주운 사람이 연락하면 채팅에서 본인 확인 질문을 받게 돼요."
                : "이 물건을 보셨다면 채팅으로 알려 주세요. 본인 확인은 주인이 채팅에서 진행해요.";
    }

    private JComponent buildButtons(Post p, boolean mine, boolean done) {
        if (!mine) {
            RoundedButton chat = new RoundedButton("채팅으로 문의하기", RoundedButton.Style.PRIMARY, 16).radius(14);
            chat.addActionListener(e -> nav.openChatForPost(p.id));
            fixedHeight(chat, 54);
            left(chat);
            return chat;
        }
        RoundedButton delete = new RoundedButton("삭제", RoundedButton.Style.DANGER_OUTLINE, 16).radius(14);
        delete.addActionListener(e -> onDelete());
        if (done) {
            fixedHeight(delete, 56);
            left(delete);
            return delete;
        }
        RoundedButton edit = new RoundedButton("수정", RoundedButton.Style.OUTLINE, 16).radius(14);
        RoundedButton complete = new RoundedButton("완료 처리", RoundedButton.Style.PRIMARY, 16).radius(14);
        edit.addActionListener(e -> nav.showPostEdit(post));
        complete.addActionListener(e -> onComplete());
        JPanel row = new JPanel(new GridLayout(1, 3, 12, 0));
        row.setOpaque(false);
        row.add(edit);
        row.add(delete);
        row.add(complete);
        fixedHeight(row, 56);
        left(row);
        return row;
    }

    private void addInfoRow(JPanel card, String label, String value, boolean first) {
        if (!first) {
            card.add(Box.createVerticalStrut(10));
        }
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(Theme.bold(14));
        l.setForeground(Theme.SUB);
        l.setVerticalAlignment(JLabel.TOP);
        l.setPreferredSize(new Dimension(82, 23));
        WrapLabel v = new WrapLabel(value, Theme.regular(15), Theme.INK, 400);
        wrapValue.add(v);
        row.add(l, BorderLayout.WEST);
        row.add(v, BorderLayout.CENTER);
        left(row);
        card.add(row);
    }

    /** 창 폭이 바뀌면 오른쪽 열 폭을 다시 계산해서 글 줄바꿈을 맞춤. */
    private void applyWidth() {
        int right = mainRow.getWidth() - LEFT_W - GAP;
        if (right <= 0) {
            return;
        }
        for (WrapLabel w : wrapFull) {
            w.setWrapWidth(right);
        }
        for (WrapLabel w : wrapInner) {
            w.setWrapWidth(right - 40);
        }
        for (WrapLabel w : wrapValue) {
            w.setWrapWidth(right - 42 - 82);
        }
        for (WrapLabel w : wrapNote) {
            w.setWrapWidth(right - 34);
        }
    }

    // ---------------- 사진 ----------------

    private void loadImages(Post p) {
        for (int i = 0; i < p.imageUrls.size(); i++) {
            final int idx = i;
            final String url = p.imageUrls.get(i);
            Async.run(() -> Api.get().fetchImage(url), img -> {
                if (post != p || idx >= loaded.length) {
                    return; // 그 사이에 다른 글로 바뀜
                }
                loaded[idx] = img;
                thumbBoxes.get(idx).setImage(img);
                if (idx == selected) {
                    mainImage.setImage(img);
                }
            }, e -> { });
        }
    }

    private void select(int idx) {
        selected = idx;
        for (int i = 0; i < thumbBoxes.size(); i++) {
            thumbBoxes.get(i).setSelected(i == idx);
        }
        mainImage.setImage(idx < loaded.length ? loaded[idx] : null);
    }

    // ---------------- 완료 처리 / 삭제 ----------------

    private void onComplete() {
        if (!Popups.confirmComplete(this)) {
            return;
        }
        final long id = post.id;
        Async.run(() -> {
            Api.get().completePost(id);
            return Api.get().getPost(id);
        }, this::show, e -> Popups.handle(this, e, this::onComplete, nav));
    }

    private void onDelete() {
        if (!Popups.confirmDelete(this)) {
            return;
        }
        final long id = post.id;
        Async.run(() -> {
            Api.get().deletePost(id);
            return Boolean.TRUE;
        }, ok -> nav.goBack(), e -> Popups.handle(this, e, this::onDelete, nav));
    }

    // ---------------- 작은 도우미 ----------------

    private static void left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    private static void fixed(JComponent c, int w, int h) {
        Dimension d = new Dimension(w, h);
        c.setPreferredSize(d);
        c.setMinimumSize(d);
        c.setMaximumSize(d);
    }

    private static void fixedHeight(JComponent c, int h) {
        c.setPreferredSize(new Dimension(10, h));
        c.setMinimumSize(new Dimension(10, h));
        c.setMaximumSize(new Dimension(Short.MAX_VALUE, h));
    }
}
