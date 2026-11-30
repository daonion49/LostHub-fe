package losthub.model;

/**
 * 카테고리 6종. 상수와 라벨은 팀원(강다언)의 fe2 `model/Category` 와 똑같다.
 *
 * <p>게시글의 카테고리가 비어 있으면(미지정) {@code Post.category} 는 null 이다(fe2 와 같은 약속).
 * 검색 화면에서 '전체'를 고른 상태만 여기 {@link #ALL} 로 둔다 — 이건 저장되는 값이 아니라
 * 필터의 선택 상태다.
 */
public enum Category {
    ELECTRONICS("전자기기"),
    CARD_ID("카드·신분증"),
    WALLET_BAG("지갑·가방"),
    CLOTHES("의류"),
    BOOK_STATIONERY("서적·문구"),
    ETC("기타"),
    /** 검색 필터에서만 쓰는 '조건 없음'. 게시글에 저장되지 않는다. */
    ALL("전체");

    public final String label;

    Category(String label) {
        this.label = label;
    }

    /** 서버에 보낼 코드. '전체'는 조건을 걸지 않으므로 null. */
    public String code() {
        return this == ALL ? null : name();
    }

    public boolean isAll() {
        return this == ALL;
    }

    /** 필터 화면과 카테고리 칩에 쓰는 선택지(전체가 맨 앞). */
    public static Category[] choices() {
        return new Category[] {ALL, ELECTRONICS, CARD_ID, WALLET_BAG, CLOTHES, BOOK_STATIONERY, ETC};
    }

    /** 서버 값에서 변환한다. 값이 없으면 null(미지정). */
    public static Category from(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        String v = raw.trim();
        for (Category c : values()) {
            if (v.equalsIgnoreCase(c.name()) || v.equals(c.label)) {
                return c;
            }
        }
        return ETC;
    }

    @Override
    public String toString() {
        return label;
    }
}
