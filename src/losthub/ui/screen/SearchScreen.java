package losthub.ui.screen;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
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
import losthub.model.Period;
import losthub.model.PlaceGroup;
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
import losthub.ui.comp.PostSectionList;
import losthub.ui.comp.SelectButton;

/**
 * 검색 결과 화면. Figma 3번 '검색 결과' 시안 / UC-03 S1·S2.
 *
 * <p>위쪽 흰 패널에 검색어 칸과 선택 조건(구분·카테고리·장소·기간) 드롭다운을 항상 펼쳐 두고,
 * 아래에 습득물·분실물 두 구역을 테두리 상자로 나눠 최신순으로 보여 준다(R-10, R-11).
 * 결과가 없으면 안내 문구를 보여 준다(R-12).
 */
public final class SearchScreen implements Screen {

    /** 결과 구역 탭. */
    private enum Tab {
        ALL("전체"),
        FOUND("습득물"),
        LOST("분실물");

        private final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    /** 구분 드롭다운의 선택지. */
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

        static TypeChoice of(PostType type) {
            for (TypeChoice c : values()) {
                if (c.type == type) {
                    return c;
                }
            }
            return ALL;
        }
    }

    private final Nav nav;
    private final JPanel root = new JPanel(new BorderLayout());
    private final PostSearchRequest request = PostSearchRequest.empty();
    private final PostSectionList list;
    private final ChipBar<Tab> tabs;

    private final HintTextField searchField = new HintTextField("무엇을 찾으세요?", 30);
    private final JLabel resultLine = Theme.label("", Theme.H1, Theme.TEXT);
    private final SelectButton<TypeChoice> typeSelect;
    private final SelectButton<Category> categorySelect;
    private final SelectButton<PlaceGroup> placeSelect;
    private final SelectButton<Period> periodSelect;

    private List<Post> lastResult = new ArrayList<>();

    public SearchScreen(Nav nav) {
        this.nav = nav;
        this.list = new PostSectionList(post -> nav.showPostDetail(post.id));

        typeSelect = new SelectButton<>("구분", Arrays.asList(TypeChoice.values()),
                t -> t.label, TypeChoice.ALL, t -> {
                    request.type(t.type);
                    reload();
                });
        categorySelect = new SelectButton<>("카테고리", Arrays.asList(Category.choices()),
                SearchScreen::categoryLabel, Category.ALL, c -> {
                    request.category(c);
                    reload();
                });
        placeSelect = new SelectButton<>("장소", Arrays.asList(PlaceGroup.choices()),
                p -> p.label, PlaceGroup.ALL, p -> {
                    request.location(p);
                    reload();
                });
        periodSelect = new SelectButton<>("기간", Arrays.asList(Period.choices()),
                p -> p.label, Period.ALL, p -> {
                    request.period(p);
                    reload();
                });

        tabs = new ChipBar<>(Arrays.asList(Tab.values()), t -> t.label, Tab.ALL);
        tabs.onSelect(t -> render());

        root.setBackground(Theme.BG);
        root.setBorder(Theme.pad(18, 32, 16, 32));
        root.add(header(), BorderLayout.NORTH);
        root.add(list, BorderLayout.CENTER);
    }

    // ------------------------------------------------------------------
    // 위쪽 흰 검색 패널 + 결과 줄
    // ------------------------------------------------------------------

    private JComponent header() {
        JComponent panel = searchPanel();
        JComponent resultRow = resultRow();
        Theme.alignLeft(panel, resultRow);

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.add(panel);
        box.add(Box.createVerticalStrut(16));
        box.add(resultRow);
        box.add(Box.createVerticalStrut(10));
        return box;
    }

    private JComponent searchPanel() {
        searchField.withHeight(40);
        FlatButton go = FlatButton.primary("검색").withHeight(40);
        go.addActionListener(e -> submitSearch());
        searchField.addActionListener(e -> submitSearch());

        JPanel searchRow = new JPanel(new BorderLayout(10, 0));
        searchRow.setOpaque(false);
        searchRow.add(searchField, BorderLayout.CENTER);
        searchRow.add(go, BorderLayout.EAST);
        searchRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        searchRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        FlatButton reset = FlatButton.secondary("초기화").withHeight(34); // 변경
        reset.addActionListener(e -> resetFilters());

        JPanel conditions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        conditions.setOpaque(false);
        conditions.add(Theme.label("선택 조건", Theme.SMALL, Theme.TEXT_SUB));
        conditions.add(typeSelect);
        conditions.add(categorySelect);
        conditions.add(placeSelect);
        conditions.add(periodSelect);
        conditions.add(reset);
        conditions.add(Theme.label("카테고리·장소·기간은 선택사항", Theme.TINY, Theme.TEXT_FAINT));
        conditions.setAlignmentX(Component.LEFT_ALIGNMENT);
        conditions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        Theme.asCard(panel, 16);
        panel.add(searchRow);
        panel.add(Box.createVerticalStrut(10));
        panel.add(conditions);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        return panel;
    }

    /** 시안의 드롭다운 표기 — '기타'에는 예시를 붙인다. */
    private static String categoryLabel(Category c) {
        return c == Category.ETC ? "기타 (우산, 텀블러, 키링 등)" : c.label;
    }

    /** 검색 결과 건수와 오른쪽 탭. */
    private JComponent resultRow() {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(resultLine, BorderLayout.WEST);
        row.add(tabs, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        return row;
    }

    /** 메인 화면 검색칸에서 넘어온 검색어를 받는다. */
    public void setKeyword(String keyword) {
        request.keyword(keyword);
        searchField.setText(keyword == null ? "" : keyword);
    }

    private void submitSearch() {
        request.keyword(searchField.value());
        reload();
    }

    /** 선택한 조건을 한 번에 초기화한다(R-10). 검색어는 그대로 둔다. */
    private void resetFilters() {
        request.resetFilters();
        syncSelects();
        reload();
    }

    private void syncSelects() {
        typeSelect.setValueQuietly(TypeChoice.of(request.type()));
        categorySelect.setValueQuietly(request.category());
        placeSelect.setValueQuietly(request.location());
        periodSelect.setValueQuietly(request.period());
    }

    @Override
    public JComponent component() {
        return root;
    }

    @Override
    public String title() {
        return "검색";
    }

    @Override
    public void onShow() {
        syncSelects();
        reload();
    }

    private void reload() {
        list.showLoading();
        PostSearchRequest query = request.copy();
        Async.run(
                () -> Api.get().searchPosts(query),
                posts -> {
                    lastResult = posts.stream()
                            .filter(p -> !p.deleted)
                            .collect(Collectors.toList());
                    render();
                },
                error -> {
                    lastResult = new ArrayList<>();
                    list.showError(error.getMessage());
                    nav.handleApiError(root, error);
                });
    }

    /** 받아 온 결과를 탭 선택에 맞춰 구역으로 나눠 그린다. */
    private void render() {
        List<Post> found = lastResult.stream()
                .filter(p -> p.type == PostType.FOUND)
                .collect(Collectors.toList());
        List<Post> lost = lastResult.stream()
                .filter(p -> p.type == PostType.LOST)
                .collect(Collectors.toList());

        List<PostSectionList.Section> sections = new ArrayList<>();
        Tab tab = tabs.selected();
        if (tab == Tab.ALL || tab == Tab.FOUND) {
            sections.add(new PostSectionList.Section("주웠어요", "습득물",
                    "카드를 눌러 작성자에게 채팅으로 문의할 수 있어요",
                    Theme.PRIMARY, found, "습득물 결과가 없습니다."));
        }
        if (tab == Tab.ALL || tab == Tab.LOST) {
            sections.add(new PostSectionList.Section("찾아요", "분실물",
                    "주웠다면 작성자에게 채팅으로 연락할 수 있어요",
                    Theme.LOST, lost, "분실물 결과가 없습니다."));
        }
        list.setSections(sections, emptyMessage());

        // 시안처럼 탭에 결과 개수를 붙인다.
        tabs.setLabel(Tab.ALL, "전체 " + lastResult.size());
        tabs.setLabel(Tab.FOUND, "습득물 " + found.size());
        tabs.setLabel(Tab.LOST, "분실물 " + lost.size());

        String keyword = request.keyword();
        String prefix = keyword == null ? "" : "'" + keyword + "' ";
        resultLine.setText(prefix + "검색 결과 " + lastResult.size() + "건");
    }

    private String emptyMessage() {
        if (request.keyword() == null && request.hasNoFilter()) {
            return "검색어를 입력하거나 조건을 골라 보세요.";
        }
        return "검색 조건에 일치하는 게시글이 없습니다.";
    }
}
