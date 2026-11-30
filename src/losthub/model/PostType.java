package losthub.model;

/**
 * 게시글 유형. 습득물 = 주운 물건, 분실물 = 잃어버린 물건.
 *
 * <p>라벨을 공개 필드 {@code label} 로 두는 모양은 팀원(강다언)의 fe2 와 같다.
 */
public enum PostType {
    FOUND("습득물"),
    LOST("분실물");

    public final String label;

    PostType(String label) {
        this.label = label;
    }

    /** 서버 값(문자열)에서 변환한다. 알 수 없으면 null. */
    public static PostType from(String raw) {
        if (raw == null) {
            return null;
        }
        String v = raw.trim().toUpperCase();
        for (PostType t : values()) {
            if (t.name().equals(v) || t.label.equals(raw.trim())) {
                return t;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return label;
    }
}
