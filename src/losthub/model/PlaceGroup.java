package losthub.model;

/**
 * 검색 필터의 장소 선택지. 보고서 11쪽 '검색 필터 선택값' 표를 따른다.
 *
 * <p><b>팀원과 맞춰야 하는 부분</b> — 등록 화면(fe2)은 {@code model/Places.ALL} 의 15종 목록을 쓰고,
 * 이 필터는 보고서의 11종을 쓴다. 두 목록이 다르면 등록한 장소를 필터로 찾지 못한다.
 * 목록을 하나로 정하면 이 파일과 fe2 의 {@code Places} 중 한쪽만 남기면 된다.
 * 자세한 내용은 저장소의 `MERGE_NOTES.md` 참고.
 *
 * <p>게시글에는 장소를 문자열({@code Post.place})로 담는다. 값이 없으면 null(미지정)이다.
 */
public enum PlaceGroup {
    ALL("전체"),
    HUMANITIES("인문·사회"),
    BUSINESS_EDU("경영·사범"),
    ENGINEERING_AI("공과·AI융합"),
    NATURAL_LIFE("자연·생활"),
    AGRICULTURE("농업생명"),
    MEDICAL("의·약·수의"),
    ARTS("예술"),
    LIBRARY("도서관"),
    STUDENT_HALL("학생회관·식당"),
    DORMITORY("기숙사"),
    ETC("기타");

    public final String label;

    PlaceGroup(String label) {
        this.label = label;
    }

    public boolean isAll() {
        return this == ALL;
    }

    /** 서버로 보낼 값. 지금은 라벨 문자열을 그대로 보낸다(fe2 등록 화면과 같은 방식). */
    public String value() {
        return this == ALL ? null : label;
    }

    public static PlaceGroup[] choices() {
        return values();
    }

    /** 게시글의 장소 문자열이 이 선택지와 같은지. */
    public boolean matches(String place) {
        return place != null && label.equals(place.trim());
    }

    @Override
    public String toString() {
        return label;
    }
}
