package losthub.model;

/** 처리 상태. 보고서 51쪽: PostStatus 는 ACTIVE 와 COMPLETED 를 구분한다. */
public enum PostStatus {
    ACTIVE("진행 중"),
    COMPLETED("완료");

    private final String label;

    PostStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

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
}
