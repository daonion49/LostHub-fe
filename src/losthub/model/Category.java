package losthub.model;

/**
 * 카테고리 선택값. 보고서 11쪽 검색 필터 선택값 표를 따른다.
 *
 * <p>ALL 은 화면에서만 쓰는 '전체'(필터 미지정)이고, UNSPECIFIED 는 등록 시 기본값인 '미지정'이다.
 */
public enum Category {
    ALL("전체", null),
    ELECTRONICS("전자기기", "ELECTRONICS"),
    CARD_ID("카드·신분증", "CARD_ID"),
    WALLET_BAG("지갑·가방", "WALLET_BAG"),
    CLOTHES("의류", "CLOTHES"),
    BOOK_STATIONERY("서적·문구", "BOOK_STATIONERY"),
    ETC("기타", "ETC"),
    UNSPECIFIED("미지정", "UNSPECIFIED");

    private final String label;
    private final String code;

    Category(String label, String code) {
        this.label = label;
        this.code = code;
    }

    public String label() {
        return label;
    }

    /** 서버에 보낼 코드. '전체'는 조건을 걸지 않으므로 null. */
    public String code() {
        return code;
    }

    public boolean isAll() {
        return this == ALL;
    }

    /** 필터 화면과 카테고리 칩에 쓰는 선택지(전체 + 실제 분류). */
    public static Category[] choices() {
        return new Category[] {ALL, ELECTRONICS, CARD_ID, WALLET_BAG, CLOTHES, BOOK_STATIONERY, ETC};
    }

    /** 서버 값에서 변환한다. 값이 없으면 UNSPECIFIED(미지정)로 본다. */
    public static Category from(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return UNSPECIFIED;
        }
        String v = raw.trim();
        for (Category c : values()) {
            if (v.equalsIgnoreCase(c.code) || v.equals(c.label)) {
                return c;
            }
        }
        return ETC;
    }
}
