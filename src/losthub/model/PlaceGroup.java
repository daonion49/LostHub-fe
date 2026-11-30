package losthub.model;

/** 장소 대분류 선택값. 보고서 11쪽 검색 필터 선택값 표를 따른다. */
public enum PlaceGroup {
    ALL("전체", null),
    HUMANITIES("인문·사회", "HUMANITIES"),
    BUSINESS_EDU("경영·사범", "BUSINESS_EDU"),
    ENGINEERING_AI("공과·AI융합", "ENGINEERING_AI"),
    NATURAL_LIFE("자연·생활", "NATURAL_LIFE"),
    AGRICULTURE("농업생명", "AGRICULTURE"),
    MEDICAL("의·약·수의", "MEDICAL"),
    ARTS("예술", "ARTS"),
    LIBRARY("도서관", "LIBRARY"),
    STUDENT_HALL("학생회관·식당", "STUDENT_HALL"),
    DORMITORY("기숙사", "DORMITORY"),
    ETC("기타", "ETC"),
    UNSPECIFIED("미지정", "UNSPECIFIED");

    private final String label;
    private final String code;

    PlaceGroup(String label, String code) {
        this.label = label;
        this.code = code;
    }

    public String label() {
        return label;
    }

    public String code() {
        return code;
    }

    public boolean isAll() {
        return this == ALL;
    }

    public static PlaceGroup[] choices() {
        return new PlaceGroup[] {
            ALL, HUMANITIES, BUSINESS_EDU, ENGINEERING_AI, NATURAL_LIFE, AGRICULTURE,
            MEDICAL, ARTS, LIBRARY, STUDENT_HALL, DORMITORY, ETC
        };
    }

    public static PlaceGroup from(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return UNSPECIFIED;
        }
        String v = raw.trim();
        for (PlaceGroup p : values()) {
            if (v.equalsIgnoreCase(p.code) || v.equals(p.label)) {
                return p;
            }
        }
        return ETC;
    }
}
