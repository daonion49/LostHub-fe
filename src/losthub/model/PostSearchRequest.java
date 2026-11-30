package losthub.model;

import java.time.LocalDate;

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
}
