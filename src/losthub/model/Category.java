package losthub.model;

/** 카테고리 6종. (결정: 전자기기 / 카드·신분증 / 지갑·가방 / 의류 / 서적·문구 / 기타) */
public enum Category {
    ELECTRONICS("전자기기"),
    CARD_ID("카드·신분증"),
    WALLET_BAG("지갑·가방"),
    CLOTHES("의류"),
    BOOK_STATIONERY("서적·문구"),
    ETC("기타");

    public final String label;

    Category(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
