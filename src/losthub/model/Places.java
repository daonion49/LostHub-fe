package losthub.model;

import java.util.ArrayList;
import java.util.List;

/**
 * 장소 드롭다운 목록. 검색 필터({@link PlaceGroup})와 같은 목록을 써서, 등록한 장소를 필터로 찾을 수 있게 함.
 * 목록이 바뀌면 {@link PlaceGroup} 한 곳만 고치면 됨. 서버에는 문자열 그대로 보냄.
 */
public final class Places {

    private Places() { }

    /** 등록·수정 화면 드롭다운에 보여 줄 목록 (「전체」는 검색 전용이라 뺌). */
    public static final String[] ALL = build();

    private static String[] build() {
        List<String> out = new ArrayList<>();
        for (PlaceGroup g : PlaceGroup.values()) {
            if (!g.isAll()) {
                out.add(g.label);
            }
        }
        return out.toArray(new String[0]);
    }
}
