package losthub.model;

/** 게시글 유형. 습득물 = 주운 물건, 분실물 = 잃어버린 물건. */
public enum PostType {
    FOUND("습득물"),
    LOST("분실물");

    public final String label;

    PostType(String label) {
        this.label = label;
    }
}
