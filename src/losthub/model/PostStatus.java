package losthub.model;

/**
 * 게시글 상태. 진행 중 → 완료 로만 바뀌고, 되돌릴 수 없다(R-21).
 *
 * <p>라벨을 공개 필드 {@code label} 로 두는 모양은 팀원(강다언)의 fe2 와 같다.
 */
public enum PostStatus {
    ACTIVE("진행 중"),
    COMPLETED("완료");

    public final String label;

    PostStatus(String label) {
        this.label = label;
    }

    /** 서버 값에서 변환한다. 알 수 없으면 진행 중으로 본다. */
    public static PostStatus from(String raw) {
        if (raw == null) {
            return ACTIVE;
        }
        String v = raw.trim().toUpperCase();
        for (PostStatus s : values()) {
            if (s.name().equals(v) || s.label.equals(raw.trim())) {
                return s;
            }
        }
        return ACTIVE;
    }

    @Override
    public String toString() {
        return label;
    }
}
