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
import losthub.model.Post;
import losthub.model.PostSearchRequest;
import losthub.model.PostType;
import losthub.ui.Async;
import losthub.ui.Nav;
import losthub.ui.Screen;
import losthub.ui.Theme;
import losthub.ui.comp.ChipBar;
import losthub.ui.comp.FlatButton;
import losthub.ui.comp.PostSectionList;
import losthub.ui.comp.SearchFilterPanel;

/**
 * 검색 결과 화면. 보고서 27~28쪽 시안 / UC-03 S1·S2.
 *
 * <p>결과를 습득물·분실물 두 구역으로 나눠 최신순으로 보여 주고, 탭으로 원하는 구역만 본다(R-11).
 * 검색어와 필터는 함께 적용되며(A1), 필터는 한 번에 초기화할 수 있다(R-10).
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

    private final Nav nav;
    private final JPanel root = new JPanel(new BorderLayout());
    private final PostSearchRequest request = PostSearchRequest.empty();
    private final PostSectionList list;
    private final SearchFilterPanel filters;
    private final ChipBar<Tab> tabs;

    private final JLabel summary = Theme.sub("");
    private final losthub.ui.comp.HintTextField searchField =
            new losthub.ui.comp.HintTextField("물품명·특징·설명으로 검색", 18);
    private final FlatButton filterToggle = FlatButton.secondary("필터").withHeight(32);
    private final FlatButton resetButton = FlatButton.ghost("필터 초기화").withHeight(32);

    private List<Post> lastResult = new ArrayList<>();

    public SearchScreen(Nav nav) {
        this.nav = nav;
        this.list = new PostSectionList(post -> nav.showPostDetail(post.postId()));
        this.filters = new SearchFilterPanel(request, this::reload);

        tabs = new ChipBar<>(Arrays.asList(Tab.values()), t -> t.label, Tab.ALL);
        tabs.onSelect(t -> render());

        filters.setVisible(false);
        filterToggle.addActionListener(e -> {
            filters.setVisible(!filters.isVisible());
            filterToggle.setText(filters.isVisible() ? "필터 접기" : "필터");
            root.revalidate();
        });
        resetButton.addActionListener(e -> filters.reset());

        root.setBackground(Theme.BG);
        root.setBorder(Theme.pad(18, 24, 18, 24));
        root.add(header(), BorderLayout.NORTH);
        root.add(list, BorderLayout.CENTER);
    }

    private JComponent header() {
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(Theme.title("검색 결과"));
        left.add(summary);

        searchField.withHeight(36);
        FlatButton go = FlatButton.primary("검색").withHeight(36);
        go.addActionListener(e -> submitSearch());
        searchField.addActionListener(e -> submitSearch());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);
        right.add(searchField);
        right.add(go);
        right.add(resetButton);
        right.add(filterToggle);

        titleRow.add(left, BorderLayout.WEST);
        titleRow.add(right, BorderLayout.EAST);
        titleRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JPanel tabRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabRow.setOpaque(false);
        tabRow.add(tabs);
        tabRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setOpaque(false);
        Theme.alignLeft(titleRow, filters, tabRow);
        box.add(titleRow);
        box.add(Box.createVerticalStrut(10));
        box.add(filters);
        box.add(Box.createVerticalStrut(8));
        box.add(tabRow);
        box.add(Box.createVerticalStrut(8));
        return box;
    }

    /** 메인 화면 검색칸에서 넘어온 검색어를 받는다. */
    public void setKeyword(String keyword) {
        request.keyword(keyword);
        searchField.setText(keyword == null ? "" : keyword);
    }

    /** 이 화면의 검색칸으로 다시 검색한다. */
    private void submitSearch() {
        request.keyword(searchField.value());
        reload();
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
        filters.syncFromRequest();
        reload();
    }

    private void reload() {
        list.showLoading();
        summary.setText("");
        PostSearchRequest query = request.copy();
        Async.run(
                () -> Api.get().searchPosts(query),
                posts -> {
                    lastResult = posts.stream()
                            .filter(p -> !p.isDeleted())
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
                .filter(p -> p.type() == PostType.FOUND)
                .collect(Collectors.toList());
        List<Post> lost = lastResult.stream()
                .filter(p -> p.type() == PostType.LOST)
                .collect(Collectors.toList());

        List<PostSectionList.Section> sections = new ArrayList<>();
        Tab tab = tabs.selected();
        if (tab == Tab.ALL || tab == Tab.FOUND) {
            sections.add(new PostSectionList.Section("습득물", found, "습득물 결과가 없습니다."));
        }
        if (tab == Tab.ALL || tab == Tab.LOST) {
            sections.add(new PostSectionList.Section("분실물", lost, "분실물 결과가 없습니다."));
        }
        list.setSections(sections, emptyMessage());
        summary.setText(describeQuery());
    }

    /** 검색어와 필터 상태를 한 줄로 알려 준다. */
    private String describeQuery() {
        StringBuilder sb = new StringBuilder();
        if (request.keyword() != null) {
            sb.append('\'').append(request.keyword()).append("' ");
        }
        sb.append(lastResult.size()).append("건");
        int filterCount = request.activeFilterCount();
        if (filterCount > 0) {
            sb.append("  ·  필터 ").append(filterCount).append("개 적용");
        }
        return sb.toString();
    }

    private String emptyMessage() {
        if (request.keyword() == null && request.hasNoFilter()) {
            return "검색어를 입력하거나 필터를 선택해 보세요.";
        }
        return "검색 조건에 일치하는 게시글이 없습니다.";
    }
}
