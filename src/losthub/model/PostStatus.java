package losthub.model;

/** 게시글 상태. 진행 중 → 완료 로만 바뀌고, 되돌릴 수 없음. */
public enum PostStatus {
    ACTIVE("진행 중"),
    COMPLETED("완료");

    public final String label;

    PostStatus(String label) {
        this.label = label;
    }
}
