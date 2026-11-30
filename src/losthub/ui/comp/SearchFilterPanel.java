package losthub.ui.comp;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.Arrays;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import losthub.model.Category;
import losthub.model.Period;
import losthub.model.PlaceGroup;
import losthub.model.PostSearchRequest;
import losthub.model.PostType;
import losthub.ui.Theme;

/**
 * 검색 필터 선택 패널. 보고서 28쪽 시안 / R-10.
 *
 * <p>구분·카테고리·장소·기간의 선택지를 펼쳐 두고, 기본값은 모두 '전체'다.
 * 선택을 바꾸면 바로 다시 검색하고, '필터 초기화'로 한 번에 되돌린다.
 */
public final class SearchFilterPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** 구분 칩의 선택지. */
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

    private final PostSearchRequest request;
    private final Runnable onChange;

    private final ChipBar<TypeChoice> typeChips;
    private final ChipBar<Category> categoryChips;
    private final ChipBar<PlaceGroup> placeChips;
    private final ChipBar<Period> periodChips;

    public SearchFilterPanel(PostSearchRequest request, Runnable onChange) {
        super();
        this.request = request;
        this.onChange = onChange;

        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        Theme.asCard(this, 14);

        typeChips = new ChipBar<>(Arrays.asList(TypeChoice.values()), t -> t.label, TypeChoice.ALL);
        typeChips.onSelect(t -> {
            request.type(t.type);
            onChange.run();
        });

        categoryChips = new ChipBar<>(Arrays.asList(Category.choices()), (Category c) -> c.label, Category.ALL);
        categoryChips.onSelect(c -> {
            request.category(c);
            onChange.run();
        });

        placeChips = new ChipBar<>(Arrays.asList(PlaceGroup.choices()), (PlaceGroup g) -> g.label, PlaceGroup.ALL);
        placeChips.onSelect(p -> {
            request.location(p);
            onChange.run();
        });

        periodChips = new ChipBar<>(Arrays.asList(Period.choices()), (Period x) -> x.label, Period.ALL);
        periodChips.onSelect(p -> {
            request.period(p);
            onChange.run();
        });

        add(row("구분", typeChips));
        add(Box.createVerticalStrut(4));
        add(row("카테고리", categoryChips));
        add(Box.createVerticalStrut(4));
        add(row("장소", placeChips));
        add(Box.createVerticalStrut(4));
        add(row("기간", periodChips));
        add(Box.createVerticalStrut(6));
        add(note());
    }

    private JComponent row(String name, JComponent chips) {
        JLabel label = Theme.label(name, Theme.SMALL, Theme.TEXT_SUB);
        label.setPreferredSize(new Dimension(62, 30));
        label.setVerticalAlignment(JLabel.TOP);
        label.setBorder(Theme.pad(8, 0, 0, 0));

        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(label, BorderLayout.WEST);
        row.add(chips, BorderLayout.CENTER);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        return row;
    }

    private JComponent note() {
        JLabel note = Theme.label(
                "기간은 등록일이 아니라 실제 분실·습득 날짜를 기준으로 합니다. 날짜가 없는 글은 기간을 지정하면 제외됩니다.",
                Theme.TINY, Theme.TEXT_FAINT);
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        return note;
    }

    /** 선택된 필터를 한 번에 초기화한다(R-10). 검색어는 그대로 둔다. */
    public void reset() {
        request.resetFilters();
        typeChips.setSelectedQuietly(TypeChoice.ALL);
        categoryChips.setSelectedQuietly(Category.ALL);
        placeChips.setSelectedQuietly(PlaceGroup.ALL);
        periodChips.setSelectedQuietly(Period.ALL);
        onChange.run();
    }

    /** 요청 객체의 현재 값에 맞춰 칩 선택을 다시 그린다. */
    public void syncFromRequest() {
        typeChips.setSelectedQuietly(TypeChoice.of(request.type()));
        categoryChips.setSelectedQuietly(request.category());
        placeChips.setSelectedQuietly(request.location());
        periodChips.setSelectedQuietly(request.period());
    }
}
