package losthub.ui.screen;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import losthub.core.Api;
import losthub.model.Category;
import losthub.model.Post;
import losthub.model.PostSearchRequest;
import losthub.model.PostType;
import losthub.ui.Async;
import losthub.ui.Nav;
import losthub.ui.Screen;
import losthub.ui.Theme;
import losthub.ui.comp.ChipBar;
import losthub.ui.comp.FlatButton;
import losthub.ui.comp.HintTextField;
import losthub.ui.comp.PostCardList;

/**
 * 메인 화면. Figma '2 메인' 시안 / UC-03 기본 경로.
 *
 * <p>위쪽 녹색 히어로에 제목·부제·큰 검색창·등록 버튼을 두고, 그 아래 카테고리 칩과
 * 습득물·분실물 칩으로 목록을 좁힌다(R-08, R-11). 완료·삭제된 글은 나오지 않는다(R-15).
 */
public final class MainScreen implements Screen {

    /** 구분 칩의 선택지. 라벨은 시안을 따른다. */
    private enum TypeChoice {
        FOUND("주웠어요 (습득물)", PostType.FOUND),
        LOST("찾아요 (분실물)", PostType.LOST),
        ALL("전체", null);

        private final String label;
        private final PostType type;

        TypeChoice(String label, PostType type) {
            this.label = label;
            this.type = type;
        }
    }

    private final Nav nav;
    private final JPanel root = new JPanel(new BorderLayout());
    private final PostCardList list;
    private final JLabel countLabel = Theme.sub("");
    private final ChipBar<Category> categoryChips;
    private final ChipBar<TypeChoice> typeChips;
    private final HintTextField search = new HintTextField("무엇을 찾으세요? 예) 에어팟, 검정 지갑", 30);

    private final PostSearchRequest request = PostSearchRequest.empty();

    /** 서버에서 받아 둔 진행 중 글 전체. 칩을 고르면 여기서 바로 걸러 낸다. */
    private List<Post> loaded = new ArrayList<>();
    /** 늦게 도착한 응답이 새 목록을 덮어쓰지 않게 세는 번호. */
    private int loadSeq;
    /** 첫 조회가 아직 오는 중인가. 그 사이 칩을 눌러도 '없음'이 아니라 '불러오는 중'을 보여 준다. */
    private boolean loading;

    public MainScreen(Nav nav) {
        this.nav = nav;
        this.list = new PostCardList(post -> nav.showPostDetail(post.id));

        categoryChips = new ChipBar<>(Arrays.asList(Category.choices()), c -> c.label, Category.ALL);
        categoryChips.onSelect(c -> {
            request.category(c);
            chipChanged();
        });

        typeChips = new ChipBar<>(
                Arrays.asList(TypeChoice.ALL, TypeChoice.FOUND, TypeChoice.LOST),
                t -> t.label, TypeChoice.ALL);
        typeChips.onSelect(t -> {
            request.type(t.type);
            chipChanged();
        });

        root.setBackground(Theme.BG);
        root.add(hero(), BorderLayout.NORTH);
        root.add(body(), BorderLayout.CENTER);
    }

    // ------------------------------------------------------------------
    // 위쪽 녹색 히어로
    // ------------------------------------------------------------------

    private JComponent hero() {
        JLabel title = Theme.label("잃어버린 물건, 여기서 찾아요", Theme.bold(28), Color.WHITE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = Theme.label(
                "캠퍼스에서 주운 물건과 잃어버린 물건을 한곳에서 확인하고, 채팅으로 바로 문의하세요",
                Theme.BODY, new Color(255, 255, 255, 205));
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel box = new JPanel();
        box.setOpaque(true);
        box.setBackground(Theme.PRIMARY);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(Theme.pad(40, 24, 36, 24));
        box.add(title);
        box.add(Box.createVerticalStrut(10));
        box.add(subtitle);
        box.add(Box.createVerticalStrut(24));
        box.add(searchBar());
        box.add(Box.createVerticalStrut(20));
        box.add(registerButtons());
        return box;
    }

    /** 히어로 가운데의 둥근 검색창 + 노란 검색 버튼. */
    private JComponent searchBar() {
        // 흰 통이 이미 검색창 모양이므로 입력칸은 테두리 없이 글자만 그린다
        search.plain();
        search.setBorder(Theme.pad(10, 20, 10, 10));

        FlatButton go = FlatButton.primary("검색").withHeight(38);
        go.addActionListener(e -> nav.showSearch(search.value()));
        search.addActionListener(e -> nav.showSearch(search.value()));

        JPanel bar = new RoundPanel(27, Color.WHITE);
        bar.setLayout(new BorderLayout(8, 0));
        bar.setBorder(Theme.pad(6, 6, 6, 6));
        bar.add(search, BorderLayout.CENTER);
        bar.add(go, BorderLayout.EAST);
        bar.setMaximumSize(new Dimension(620, 54));
        bar.setPreferredSize(new Dimension(620, 54));
        bar.setAlignmentX(Component.CENTER_ALIGNMENT);
        return bar;
    }

    /** 습득물 등록(노랑) / 분실물 등록(테두리) 두 버튼. */
    private JComponent registerButtons() {
        FlatButton found = FlatButton.primary("습득물 등록").withHeight(40);
        found.addActionListener(e -> nav.showPostForm(PostType.FOUND));

        FlatButton lost = FlatButton.outlineLight("분실물 등록");
        lost.withHeight(40);
        lost.addActionListener(e -> nav.showPostForm(PostType.LOST));

        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        row.setOpaque(false);
        row.add(found);
        row.add(lost);
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        return row;
    }

    // ------------------------------------------------------------------
    // 아래쪽 카테고리 + 카드 격자
    // ------------------------------------------------------------------

    private JComponent body() {
        JPanel box = new JPanel(new BorderLayout());
        box.setBackground(Theme.BG);
        box.setBorder(Theme.pad(22, 32, 16, 32));
        box.add(chipArea(), BorderLayout.NORTH);
        box.add(list, BorderLayout.CENTER);
        return box;
    }

    private JComponent chipArea() {
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(Theme.label("카테고리", Theme.H1, Theme.TEXT));
        left.add(countLabel);
        heading.add(left, BorderLayout.WEST);
        heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel typeRow = new JPanel(new BorderLayout());
        typeRow.setOpaque(false);
        typeRow.add(typeChips, BorderLayout.WEST);
        typeRow.add(Theme.label("최신순", Theme.SMALL, Theme.TEXT_SUB), BorderLayout.EAST);
        typeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        typeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        categoryChips.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.add(heading);
        box.add(Box.createVerticalStrut(8));
        box.add(categoryChips);
        box.add(typeRow);
        box.add(Box.createVerticalStrut(8));
        return box;
    }

    @Override
    public JComponent component() {
        return root;
    }

    @Override
    public String title() {
        return "메인";
    }

    @Override
    public void onShow() {
        search.setText("");
        reload();
    }

    /**
     * 서버에서 진행 중 글 전체를 다시 받아 둔다. 화면에 들어올 때만 부른다.
     * 칩 선택은 {@link #render()} 가 받아 둔 목록에서 바로 걸러 내므로 기다릴 일이 없다.
     */
    private void reload() {
        loading = true;
        long started = System.currentTimeMillis();
        if (loaded.isEmpty()) {
            list.showLoading();
            countLabel.setText("");
        }
        int seq = ++loadSeq;
        Async.run(
                () -> Api.get().searchPosts(PostSearchRequest.empty()),
                posts -> {
                    if (seq != loadSeq) {
                        return;         // 그 사이 새로 불러왔다면 지난 응답은 버린다
                    }
                    loaded = posts.stream()
                            .filter(p -> !p.deleted)
                            .collect(Collectors.toList());
                    loading = false;
                    System.out.println("[LostHub] 목록 조회 완료: " + loaded.size() + "건, "
                            + (System.currentTimeMillis() - started) + "ms");
                    for (Post p : loaded) {
                        System.out.println("[LostHub]   · " + p.title + " / 카테고리 " + p.category
                                + " / 구분 " + p.type + " / 장소 " + p.place);
                    }
                    render();
                },
                error -> {
                    if (seq != loadSeq) {
                        return;
                    }
                    loaded = new ArrayList<>();
                    loading = false;
                    list.showError(error.getMessage());
                    nav.handleApiError(root, error);
                });
    }

    /**
     * 칩을 고쳤을 때. 받아 둔 목록에서 바로 걸러 보여 주고(기다림 없음),
     * 같은 조건을 서버에도 물어 결과가 오면 그것으로 바꾼다.
     *
     * <p>받아 둔 목록이 서버가 아는 전부가 아닐 수도 있어서 서버에게 한 번 더 묻는다.
     * 화면은 이미 차 있으므로 늦게 와도 기다리는 느낌이 없다.
     */
    private void chipChanged() {
        render();
        int seq = ++loadSeq;
        PostSearchRequest query = request.copy();
        Async.run(
                () -> Api.get().searchPosts(query),
                posts -> {
                    if (seq != loadSeq) {
                        return;         // 그 사이 다른 칩을 눌렀다
                    }
                    List<Post> visible = posts.stream()
                            .filter(p -> !p.deleted)
                            .collect(Collectors.toList());
                    System.out.println("[LostHub] 서버 확인: " + visible.size() + "건");
                    list.setPosts(visible, emptyMessage());
                    countLabel.setText(visible.isEmpty() ? "" : visible.size() + "건");
                },
                error -> {
                    // 이미 걸러 낸 결과가 화면에 있으니 조용히 넘어간다.
                    System.out.println("[LostHub] 서버 확인 실패: " + error.getMessage());
                });
    }

    /** 받아 둔 목록에서 지금 고른 칩에 맞는 글만 그린다(서버에 묻지 않는다). */
    private void render() {
        if (loading && loaded.isEmpty()) {
            list.showLoading();         // 아직 받는 중이다 — '없음'으로 오해하지 않게
            countLabel.setText("");
            return;
        }
        List<Post> visible = loaded.stream()
                .filter(this::matchesChips)
                .collect(Collectors.toList());
        System.out.println("[LostHub] 칩 선택 → 카테고리 " + request.category()
                + ", 구분 " + request.type() + " : 받아 둔 " + loaded.size() + "건 중 "
                + visible.size() + "건 표시");
        list.setPosts(visible, emptyMessage());
        countLabel.setText(visible.isEmpty() ? "" : visible.size() + "건");
    }

    /** 칩으로 고른 구분·카테고리에 맞는 글인가. */
    private boolean matchesChips(Post post) {
        PostType type = request.type();
        if (type != null && post.type != type) {
            return false;
        }
        Category category = request.category();
        return category == null || category.isAll() || post.category == category;
    }

    private String emptyMessage() {
        if (request.hasNoFilter()) {
            return "아직 등록된 진행 중인 글이 없습니다.";
        }
        return "선택한 조건에 맞는 게시글이 없습니다.";
    }

    /** 모서리가 둥근 단색 패널(히어로의 검색창 바탕). */
    private static final class RoundPanel extends JPanel {

        private static final long serialVersionUID = 1L;

        private final int arc;
        private final Color fill;

        RoundPanel(int radius, Color fill) {
            this.arc = radius * 2;
            this.fill = fill;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
