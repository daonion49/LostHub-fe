package losthub.ui.post;

import losthub.api.Api;
import losthub.model.Category;
import losthub.model.Places;
import losthub.model.Post;
import losthub.model.PostForm;
import losthub.model.PostType;
import losthub.ui.Navigator;
import losthub.ui.common.Async;
import losthub.ui.common.Badge;
import losthub.ui.common.HintArea;
import losthub.ui.common.HintField;
import losthub.ui.common.Popups;
import losthub.ui.common.RoundedButton;
import losthub.ui.common.RoundedPanel;
import losthub.ui.common.SelectBox;
import losthub.ui.common.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.text.JTextComponent;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 게시글 등록 화면 (Figma 5 습득물 등록 / 6 분실물 등록). 수정할 때도 이 화면을 그대로 씀.
 * 새 글:  new PostFormPanel(nav, PostType.FOUND)
 * 수정:   new PostFormPanel(nav, existingPost)   (습득/분실 구분은 바꿀 수 없음)
 */
public class PostFormPanel extends JPanel {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 날짜 드롭다운 한 칸. */
    private static final class DateItem {
        final LocalDate date;

        DateItem(LocalDate date) {
            this.date = date;
        }

        @Override
        public String toString() {
            return DATE_FMT.format(date) + (date.equals(LocalDate.now()) ? " (오늘)" : "");
        }
    }

    private final Navigator nav;
    private final PostType type;
    private final Post editing; // 수정이면 원래 글, 새 글이면 null

    private final HintField titleField;
    private final PhotoPicker photos;
    private final SelectBox<Object> categoryBox;
    private final SelectBox<Object> placeBox;
    private final SelectBox<Object> dateBox;
    private final HintField featuresField;
    private final HintArea descArea;
    private final RoundedButton submit;

    public PostFormPanel(Navigator nav, PostType type) {
        this(nav, type, null);
    }

    public PostFormPanel(Navigator nav, Post editing) {
        this(nav, editing.type, editing);
    }

    private PostFormPanel(Navigator nav, PostType type, Post editing) {
        this.nav = nav;
        this.type = type;
        this.editing = editing;
        boolean found = type == PostType.FOUND;

        setLayout(new BorderLayout());
        setBackground(Theme.BG);

        // ---- 카드 (가로 760 고정) ----
        RoundedPanel card = new RoundedPanel(null, Theme.WHITE, Theme.SAND, 20) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(760, super.getPreferredSize().height);
            }
        };
        card.shadow();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(33, 37, 33, 37));

        // 제목 줄: [배지] 주운 물건 등록
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.X_AXIS));
        Badge badge = Badge.type(type);
        badge.setAlignmentY(Component.CENTER_ALIGNMENT);
        JLabel title = new JLabel((found ? "주운 물건 " : "잃어버린 물건 ") + (editing == null ? "등록" : "수정"));
        title.setFont(Theme.bold(24));
        title.setForeground(Theme.INK);
        title.setAlignmentY(Component.CENTER_ALIGNMENT);
        head.add(badge);
        head.add(Box.createHorizontalStrut(10));
        head.add(title);
        head.add(Box.createHorizontalGlue());
        head.setPreferredSize(new Dimension(10, 36));
        head.setMaximumSize(new Dimension(Short.MAX_VALUE, 36));
        add(card, head, 0);

        JLabel sub = new JLabel(found
                ? "꼭 필요한 건 물품명뿐이에요. 나머지는 알고 있는 만큼만 적어 주세요."
                : "꼭 필요한 건 물품명뿐이에요. 아는 만큼만 적어도 돼요.");
        sub.setFont(Theme.regular(14));
        sub.setForeground(Theme.SUB);
        add(card, sub, 17);

        // 물품명 (필수)
        titleField = new HintField(found ? "예) 에어팟 프로, 학생증" : "예) 에어팟, 검정 지갑");
        add(card, labeled("물품명", true, input(titleField, 49)), 20);

        // 사진
        photos = new PhotoPicker(found
                ? "물건 사진을 올리면 주인이 더 빨리 알아봐요 (최대 3장, 장당 5MB, JPG·PNG)"
                : "기억나는 비슷한 사진이 있으면 올려 주세요 (최대 3장, 장당 5MB, JPG·PNG)", "사");
        add(card, labeled("사진", false, photos), 20);

        // 카테고리 / 장소 / 날짜
        categoryBox = new SelectBox<>(categoryItems());
        placeBox = new SelectBox<>(placeItems(editing));
        dateBox = new SelectBox<>(dateItems(editing));
        fixHeight(categoryBox, 49);
        fixHeight(placeBox, 49);
        fixHeight(dateBox, 49);
        dateBox.setSelectedIndex(0);
        JPanel three = new JPanel(new GridLayout(1, 3, 14, 0));
        three.setOpaque(false);
        three.add(labeled("카테고리", false, categoryBox));
        three.add(labeled(found ? "발견한 장소" : "잃어버린 장소", false, placeBox));
        three.add(labeled("날짜", false, dateBox));
        three.setPreferredSize(new Dimension(10, 75));
        three.setMaximumSize(new Dimension(Short.MAX_VALUE, 75));
        add(card, three, 20);

        // 특징
        featuresField = new HintField("예) 흰색, 캐릭터 키링");
        add(card, labeled("특징", false, input(featuresField, 49)), 20);

        // 상세 설명
        descArea = new HintArea(found
                ? "자세한 위치(예: 1호관 3층 복도), 보관 장소 등"
                : "자세한 위치(예: 도서관 2층 열람실), 잃어버린 상황 등");
        descArea.setMargin(new java.awt.Insets(0, 0, 0, 0));
        add(card, labeled("상세 설명", false, areaBox(descArea, 96)), 20);

        // 안내 상자
        RoundedPanel note = new RoundedPanel(new BorderLayout(), Theme.SAND, null, 12);
        note.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        JLabel noteText = new JLabel(found
                ? "본인 확인 질문은 등록할 때 쓰지 않아요. 채팅에서 주인에게 직접 물어보세요."
                : "주운 사람이 연락하면 채팅에서 본인 확인 질문을 받게 돼요.");
        noteText.setFont(Theme.regular(13));
        noteText.setForeground(Theme.DEEP);
        note.add(noteText);
        note.setPreferredSize(new Dimension(10, 44));
        note.setMaximumSize(new Dimension(Short.MAX_VALUE, 44));
        add(card, note, 20);

        // 버튼
        RoundedButton cancel = new RoundedButton("취소", RoundedButton.Style.OUTLINE_INK, 15).radius(12).size(86, 50);
        submit = new RoundedButton(editing == null ? "등록하기" : "수정하기", RoundedButton.Style.PRIMARY, 15)
                .radius(12).size(128, 50);
        cancel.addActionListener(e -> nav.goBack());
        submit.addActionListener(e -> submit());
        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));
        buttons.add(Box.createHorizontalGlue());
        buttons.add(cancel);
        buttons.add(Box.createHorizontalStrut(10));
        buttons.add(submit);
        buttons.setPreferredSize(new Dimension(10, 50));
        buttons.setMaximumSize(new Dimension(Short.MAX_VALUE, 50));
        add(card, buttons, 20);

        // 화면 가운데 정렬 + 스크롤
        JPanel page = new JPanel(new GridBagLayout());
        page.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.anchor = GridBagConstraints.NORTH;
        gc.insets = new java.awt.Insets(32, 0, 32, 0);
        gc.weightx = 1;
        gc.weighty = 1;
        page.add(card, gc);
        JScrollPane sp = new JScrollPane(page, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.getViewport().setBackground(Theme.BG);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        add(sp, BorderLayout.CENTER);

        if (editing != null) {
            fill(editing);
        }
    }

    // ---------------- 값 채우기 / 모으기 ----------------

    private void fill(Post p) {
        titleField.setText(p.title);
        featuresField.setText(p.features);
        descArea.setText(p.description);
        descArea.setCaretPosition(0);
        if (p.category != null) {
            categoryBox.setSelectedItem(p.category);
        }
        if (p.place != null) {
            placeBox.setSelectedItem(p.place);
        }
        for (int i = 0; i < dateBox.getItemCount(); i++) {
            if (((DateItem) dateBox.getItemAt(i)).date.equals(p.eventDate)) {
                dateBox.setSelectedIndex(i);
                break;
            }
        }
        photos.setExisting(p.imageUrls);
    }

    private PostForm collect(String titleText) {
        PostForm f = new PostForm();
        f.type = type;
        f.title = titleText;
        Object c = categoryBox.getSelectedItem();
        f.category = c instanceof Category ? (Category) c : null;
        Object pl = placeBox.getSelectedItem();
        f.place = pl instanceof String && placeBox.getSelectedIndex() > 0 ? (String) pl : null;
        f.eventDate = ((DateItem) dateBox.getSelectedItem()).date;
        f.features = featuresField.getText().trim();
        f.description = descArea.getText().trim();
        f.keptImageUrls = photos.keptUrls();
        f.newImages = photos.newFiles();
        return f;
    }

    private void submit() {
        String t = titleField.getText().trim();
        if (t.isEmpty()) {
            Popups.titleMissing(this);
            titleField.requestFocusInWindow();
            return;
        }
        PostForm form = collect(t);
        submit.setEnabled(false); // 두 번 눌러 중복 등록되지 않게
        Async.run(() -> editing == null
                        ? Api.get().createPost(form)
                        : Api.get().updatePost(editing.id, form),
                saved -> nav.showPostDetail(saved.id),
                e -> {
                    submit.setEnabled(true);
                    Popups.handle(this, e, this::submit, nav);
                });
    }

    // ---------------- 드롭다운 항목 ----------------

    private static Object[] categoryItems() {
        List<Object> l = new ArrayList<>();
        l.add("미지정");
        for (Category c : Category.values()) {
            if (c == Category.ALL) {
                continue;   // ALL 은 검색 필터 전용이라 등록 화면에는 넣지 않는다
            }
            l.add(c);
        }
        return l.toArray();
    }

    private static Object[] placeItems(Post editing) {
        List<Object> l = new ArrayList<>();
        l.add("미지정");
        for (String p : Places.ALL) {
            l.add(p);
        }
        if (editing != null && editing.place != null && !l.contains(editing.place)) {
            l.add(editing.place); // 목록이 바뀐 뒤에도 기존 값은 보이게
        }
        return l.toArray();
    }

    private static Object[] dateItems(Post editing) {
        List<Object> l = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 0; i < 60; i++) {
            l.add(new DateItem(today.minusDays(i))); // 오늘부터 60일 전까지 (미래 날짜는 고를 수 없음)
        }
        if (editing != null && editing.eventDate != null && editing.eventDate.isBefore(today.minusDays(59))) {
            l.add(new DateItem(editing.eventDate));
        }
        return l.toArray();
    }

    // ---------------- 작은 조립 도우미 ----------------

    private static void add(JPanel card, JComponent c, int gapAbove) {
        if (card.getComponentCount() > 0 && gapAbove > 0) {
            card.add(Box.createVerticalStrut(gapAbove));
        }
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(c);
    }

    /** 이름표(+필수/선택) 위, 입력칸 아래. */
    private static JPanel labeled(String name, boolean required, JComponent field) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.X_AXIS));
        JLabel l = new JLabel(name);
        l.setFont(Theme.bold(13));
        l.setForeground(Theme.INK);
        top.add(l);
        top.add(Box.createHorizontalStrut(6));
        Badge b = required ? Badge.required() : Badge.optional();
        top.add(b);
        top.add(Box.createHorizontalGlue());
        top.setPreferredSize(new Dimension(10, 20));
        top.setMaximumSize(new Dimension(Short.MAX_VALUE, 20));
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(top);
        p.add(Box.createVerticalStrut(6));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(field);
        return p;
    }

    private static void fixHeight(JComponent c, int h) {
        c.setPreferredSize(new Dimension(10, h));
        c.setMinimumSize(new Dimension(10, h));
        c.setMaximumSize(new Dimension(Short.MAX_VALUE, h));
    }

    /** 한 줄 입력칸을 Figma 모양 상자(흰 바탕, 연한 테두리, 포커스 시 초록 테두리)로 감쌈. */
    private static RoundedPanel input(JTextComponent field, int height) {
        RoundedPanel box = new RoundedPanel(new BorderLayout(), Theme.WHITE, Theme.SAND, 10);
        box.setBorder(BorderFactory.createEmptyBorder(0, 15, 0, 15));
        box.add(field, BorderLayout.CENTER);
        focusBorder(field, box);
        fixHeight(box, height);
        return box;
    }

    private static RoundedPanel areaBox(HintArea area, int height) {
        RoundedPanel box = new RoundedPanel(new BorderLayout(), Theme.WHITE, Theme.SAND, 10);
        box.setBorder(BorderFactory.createEmptyBorder(13, 15, 13, 15));
        JScrollPane sp = new JScrollPane(area, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        box.add(sp, BorderLayout.CENTER);
        focusBorder(area, box);
        fixHeight(box, height);
        return box;
    }

    private static void focusBorder(JTextComponent c, RoundedPanel box) {
        c.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                box.border(Theme.GREEN);
            }

            @Override
            public void focusLost(FocusEvent e) {
                box.border(Theme.SAND);
            }
        });
    }
}
