package losthub.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 검색 조건(PostSearchRequest). 보고서 50쪽: keyword, type, category, location, startDate, endDate.
 *
 * <p>화면에서는 '구분·카테고리·장소·기간' 선택값을 들고 있다가 질의할 때 이 객체로 바꾼다.
 */
public final class PostSearchRequest {

    private String keyword;
    private PostType type;          // null = 전체
    private Category category = Category.ALL;
    private PlaceGroup location = PlaceGroup.ALL;
    private Period period = Period.ALL;

    public static PostSearchRequest empty() {
        return new PostSearchRequest();
    }

    /** 선택한 필터를 한 번에 초기화한다(R-10). 검색어는 남긴다. */
    public PostSearchRequest resetFilters() {
        this.type = null;
        this.category = Category.ALL;
        this.location = PlaceGroup.ALL;
        this.period = Period.ALL;
        return this;
    }

    public PostSearchRequest copy() {
        PostSearchRequest c = new PostSearchRequest();
        c.keyword = keyword;
        c.type = type;
        c.category = category;
        c.location = location;
        c.period = period;
        return c;
    }

    /** 앞뒤·중복 공백을 정리한 검색어(UC-03 S1). 비면 null. */
    public String keyword() {
        if (keyword == null) {
            return null;
        }
        String cleaned = keyword.replaceAll("\\s+", " ").trim();
        return cleaned.isEmpty() ? null : cleaned;
    }

    public PostSearchRequest keyword(String v) {
        this.keyword = v;
        return this;
    }

    public PostType type() {
        return type;
    }

    public PostSearchRequest type(PostType v) {
        this.type = v;
        return this;
    }

    public Category category() {
        return category == null ? Category.ALL : category;
    }

    public PostSearchRequest category(Category v) {
        this.category = v;
        return this;
    }

    public PlaceGroup location() {
        return location == null ? PlaceGroup.ALL : location;
    }

    public PostSearchRequest location(PlaceGroup v) {
        this.location = v;
        return this;
    }

    public Period period() {
        return period == null ? Period.ALL : period;
    }

    public PostSearchRequest period(Period v) {
        this.period = v;
        return this;
    }

    public LocalDate startDate() {
        return period().startDate(LocalDate.now());
    }

    public LocalDate endDate() {
        return period().endDate(LocalDate.now());
    }

    /** 필터가 하나도 걸려 있지 않은지. 화면의 '초기화' 버튼 활성화 판단에 쓴다. */
    public boolean hasNoFilter() {
        return type == null && category().isAll() && location().isAll() && period().isAll();
    }

    /** 걸려 있는 필터 개수. 필터 버튼 옆 표시에 쓴다. */
    public int activeFilterCount() {
        int n = 0;
        if (type != null) {
            n++;
        }
        if (!category().isAll()) {
            n++;
        }
        if (!location().isAll()) {
            n++;
        }
        if (!period().isAll()) {
            n++;
        }
        return n;
    }

    // ------------------------------------------------------------------
    // 목업 모드에서 쓰는 로컬 필터 (서버 규칙과 같은 기준으로 맞춰 둔다)
    // ------------------------------------------------------------------

    /**
     * 조건에 맞는 글만 남기고 등록 시각 최신순으로 정렬한다.
     *
     * <p>완료·삭제 글은 제외(R-15)하고, 기간을 지정하면 날짜가 없는 글은 제외한다(UC-03 A3).
     */
    public List<Post> filterAndSort(List<Post> source) {
        String kw = keyword() == null ? null : keyword().toLowerCase();
        LocalDate from = startDate();
        LocalDate to = endDate();

        List<Post> out = new ArrayList<>();
        for (Post p : source) {
            if (p.isDeleted() || p.status() != PostStatus.ACTIVE) {
                continue;
            }
            if (type != null && p.type() != type) {
                continue;
            }
            if (!category().isAll() && p.category() != category()) {
                continue;
            }
            if (!location().isAll() && p.location() != location()) {
                continue;
            }
            if (from != null) {
                if (p.eventDate() == null
                        || p.eventDate().isBefore(from)
                        || p.eventDate().isAfter(to)) {
                    continue;
                }
            }
            if (kw != null && !matchesKeyword(p, kw)) {
                continue;
            }
            out.add(p);
        }
        out.sort(Comparator.comparing(
                (Post p) -> p.createdAt() == null ? LocalDateTime.MIN : p.createdAt()).reversed());
        return out;
    }

    /** 물품명·특징·상세 설명을 대소문자 구분 없이 부분 일치로 본다(R-09). */
    private static boolean matchesKeyword(Post p, String lowerKeyword) {
        return contains(p.itemName(), lowerKeyword)
                || contains(p.features(), lowerKeyword)
                || contains(p.description(), lowerKeyword);
    }

    private static boolean contains(String field, String lowerKeyword) {
        return field != null && field.toLowerCase().contains(lowerKeyword);
    }
}
