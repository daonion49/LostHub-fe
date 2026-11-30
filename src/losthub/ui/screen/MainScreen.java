package losthub.ui.screen;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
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
 * 메인 화면. 보고서 26쪽 시안 / UC-03 기본 경로.
 *
 * <p>진행 중인 최근 글을 등록 시각 최신순으로 카드로 보여 주고, 상단 카테고리 칩과
 * 습득물·분실물 구분으로 목록을 좁힌다(R-08, R-11, R-13). 완료·삭제된 글은 나오지 않는다(R-15).
 */
public final class MainScreen implements Screen {

    private final Nav nav;
    private final JPanel root = new JPanel(new BorderLayout());
    private final PostCardList list;
    private final JLabel countLabel = Theme.sub("");
    private final ChipBar<Category> categoryChips;
    private final ChipBar<TypeChoice> typeChips;
    private final HintTextField search = new HintTextField("물품명·특징·설명으로 검색", 20);

    private final PostSearchRequest request = PostSearchRequest.empty();

    /** 유형 칩의 선택지(전체 포함). */
    private enum TypeChoice {
        ALL("전체", null),
        FOUND("습득물", PostType.FOUND),
        LOST("분실물", PostType.LOST);

        private final String label;
        private final PostType type;

        TypeChoice(String label, PostType type) {
            this.label = label;
            this.type = type;
        }
    }

    public MainScreen(Nav nav) {
        this.nav = nav;
        this.list = new PostCardList(post -> nav.showPostDetail(post.postId()));

        categoryChips = new ChipBar<>(Arrays.asList(Category.choices()), Category::label, Category.ALL);
        categoryChips.onSelect(c -> {
            request.category(c);
            reload();
        });

        typeChips = new ChipBar<>(Arrays.asList(TypeChoice.values()), t -> t.label, TypeChoice.ALL);
        typeChips.onSelect(t -> {
            request.type(t.type);
            reload();
        });

        root.setBackground(Theme.BG);
        root.setBorder(Theme.pad(18, 24, 18, 24));
        root.add(header(), BorderLayout.NORTH);
        root.add(list, BorderLayout.CENTER);
    }

    private JComponent header() {
        JLabel title = Theme.title("진행 중인 최근 글");

        FlatButton refresh = FlatButton.secondary("새로고침").withHeight(32);
        refresh.addActionListener(e -> reload());

        FlatButton newPost = FlatButton.primary("글 등록").withHeight(32);
        newPost.addActionListener(e -> nav.showPostForm(PostType.FOUND));

        search.withHeight(36);
        FlatButton go = FlatButton.primary("검색").withHeight(36);
        go.addActionListener(e -> nav.showSearch(search.value()));
        search.addActionListener(e -> nav.showSearch(search.value()));

        JPanel searchRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        searchRow.setOpaque(false);
        searchRow.add(search);
        searchRow.add(go);

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        JPanel titleLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        titleLeft.setOpaque(false);
        titleLeft.add(title);
        titleLeft.add(countLabel);
        JPanel titleRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        titleRight.setOpaque(false);
        titleRight.add(searchRow);
        titleRight.add(refresh);
        titleRight.add(newPost);
        titleRow.add(titleLeft, BorderLayout.WEST);
        titleRow.add(titleRight, BorderLayout.EAST);
        titleRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        JPanel chips = new JPanel();
        chips.setLayout(new BoxLayout(chips, BoxLayout.Y_AXIS));
        chips.setOpaque(false);
        chips.add(labelledRow("구분", typeChips));
        chips.add(labelledRow("카테고리", categoryChips));

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setOpaque(false);
        Theme.alignLeft(titleRow, chips);
        box.add(titleRow);
        box.add(Box.createVerticalStrut(10));
        box.add(chips);
        box.add(Box.createVerticalStrut(12));
        return box;
    }

    private JComponent labelledRow(String name, JComponent chips) {
        JLabel label = Theme.label(name, Theme.SMALL, Theme.TEXT_SUB);
        label.setPreferredSize(new Dimension(56, 30));

        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(label, BorderLayout.WEST);
        row.add(chips, BorderLayout.CENTER);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        return row;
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
        reload();
    }

    /** 현재 칩 선택에 맞춰 목록을 다시 불러온다. */
    private void reload() {
        list.showLoading();
        countLabel.setText("");
        PostSearchRequest query = request.copy();
        Async.run(
                () -> Api.get().searchPosts(query),
                posts -> {
                    List<Post> visible = posts.stream()
                            .filter(p -> !p.isDeleted())
                            .collect(Collectors.toList());
                    list.setPosts(visible, emptyMessage());
                    countLabel.setText(visible.isEmpty() ? "" : visible.size() + "건");
                },
                error -> {
                    list.showError(error.getMessage());
                    nav.handleApiError(root, error);
                });
    }

    private String emptyMessage() {
        if (request.hasNoFilter()) {
            return "아직 등록된 진행 중인 글이 없습니다.";
        }
        return "선택한 조건에 맞는 게시글이 없습니다.";
    }
}
