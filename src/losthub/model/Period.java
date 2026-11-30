package losthub.model;

import java.time.LocalDate;

/**
 * 기간 필터 선택값. 보고서 11쪽: 전체 / 오늘 / 최근 7일 / 최근 30일.
 *
 * <p>기간은 등록 시각이 아니라 실제 분실·습득 날짜(eventDate)를 기준으로 한다(R-10).
 */
public enum Period {
    ALL("전체", -1),
    TODAY("오늘", 0),
    LAST_7("최근 7일", 6),
    LAST_30("최근 30일", 29);

    public final String label;
    private final int daysBack;

    Period(String label, int daysBack) {
        this.label = label;
        this.daysBack = daysBack;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }

    public boolean isAll() {
        return this == ALL;
    }

    /** 검색 조건의 시작 날짜. '전체'면 null. */
    public LocalDate startDate(LocalDate today) {
        return isAll() ? null : today.minusDays(daysBack);
    }

    /** 검색 조건의 끝 날짜. '전체'면 null. */
    public LocalDate endDate(LocalDate today) {
        return isAll() ? null : today;
    }

    public static Period[] choices() {
        return values();
    }
}
