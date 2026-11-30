package losthub.model;

/** 게시글 유형. 보고서 51쪽: PostType 은 LOST 와 FOUND 를 구분한다. */
public enum PostType {
    FOUND("습득물"),
    LOST("분실물");

    private final String label;

    PostType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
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
}
