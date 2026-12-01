package losthub.model;

import java.util.ArrayList;
import java.util.List;

/**
 * 장소 드롭다운 목록. 등록 화면(fe2)이 쓴다.
 *
 * <p>목록은 {@link PlaceGroup} 한 곳에서만 관리한다. 등록 화면과 검색 필터가 서로 다른 목록을
 * 쓰면 등록한 장소를 필터로 찾지 못하므로, 여기서는 {@code PlaceGroup} 의 라벨을 그대로 가져온다.
 * 보고서 11쪽 '검색 필터 선택값'의 11종을 쓰기로 팀에서 정했다(2026-12-01).
 *
 * <p>서버에는 라벨 문자열을 그대로 보낸다.
 */
public final class Places {

    private Places() {
    }

    /** 등록 화면 드롭다운에 쓰는 장소 목록(검색 필터와 같은 11종). */
    public static final String[] ALL = labels();

    private static String[] labels() {
        List<String> out = new ArrayList<>();
        for (PlaceGroup group : PlaceGroup.values()) {
            if (group != PlaceGroup.ALL) {      // '전체'는 검색 필터의 선택 상태라 제외
                out.add(group.label);
            }
        }
        return out.toArray(new String[0]);
    }
}
