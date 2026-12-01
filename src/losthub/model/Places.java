package losthub.model;

/**
 * 장소 드롭다운 목록 (단과대 단위로 묶음).
 * TODO(팀 확인): 실제 목록이 정해지면 여기만 고치면 됨. 서버에는 문자열 그대로 보냄.
 */
public final class Places {

    private Places() { }

    public static final String[] ALL = {
        "공과·AI융합",
        "자연과학대학",
        "인문대학",
        "사회과학대학",
        "경영대학",
        "농업생명과학대학",
        "사범대학",
        "생활과학대학",
        "예술대학",
        "중앙도서관",
        "학생회관",
        "기숙사",
        "체육관",
        "정문·후문",
        "기타"
    };
}
