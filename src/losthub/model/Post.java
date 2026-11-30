package losthub.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import losthub.core.Json;

/**
 * 게시글(PostResponse). 보고서 50쪽 요청·응답 데이터 표를 따른다.
 *
 * <p>category·location·eventDate 같은 선택 입력은 값이 없을 수 있으므로 표시할 때 처리한다(51쪽).
 */
public final class Post {

    private final long postId;
    private final long authorId;
    private final String authorName;
    private final PostType type;
    private final String itemName;
    private final Category category;
    private final PlaceGroup location;
    private final String placeDetail;
    private final LocalDate eventDate;
    private final String features;
    private final String description;
    private final PostStatus status;
    private final boolean deleted;
    private final List<String> imageUrls;
    private final LocalDateTime createdAt;

    private Post(Builder b) {
        this.postId = b.postId;
        this.authorId = b.authorId;
        this.authorName = b.authorName;
        this.type = b.type == null ? PostType.FOUND : b.type;
        this.itemName = b.itemName == null ? "" : b.itemName;
        this.category = b.category == null ? Category.UNSPECIFIED : b.category;
        this.location = b.location == null ? PlaceGroup.UNSPECIFIED : b.location;
        this.placeDetail = b.placeDetail;
        this.eventDate = b.eventDate;
        this.features = b.features;
        this.description = b.description;
        this.status = b.status == null ? PostStatus.ACTIVE : b.status;
        this.deleted = b.deleted;
        this.imageUrls = b.imageUrls == null
                ? Collections.<String>emptyList()
                : Collections.unmodifiableList(new ArrayList<>(b.imageUrls));
        this.createdAt = b.createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** 서버 응답(JSON 객체)에서 만든다. */
    public static Post fromJson(Map<String, Object> m) {
        return builder()
                .postId(Json.num(m, "postId", 0))
                .authorId(Json.num(m, "authorId", 0))
                .authorName(Json.str(m, "authorUsername") != null
                        ? Json.str(m, "authorUsername")
                        : Json.str(m, "authorName"))
                .type(PostType.from(Json.str(m, "type")))
                .itemName(Json.str(m, "itemName"))
                .category(Category.from(Json.str(m, "category")))
                .location(PlaceGroup.from(Json.str(m, "location")))
                .placeDetail(Json.str(m, "placeDetail"))
                .eventDate(parseDate(Json.str(m, "eventDate")))
                .features(Json.str(m, "features"))
                .description(Json.str(m, "description"))
                .status(PostStatus.from(Json.str(m, "status")))
                .deleted(Json.bool(m, "deleted", Json.str(m, "deletedAt") != null))
                .imageUrls(Json.strings(m, "imageUrls"))
                .createdAt(parseDateTime(Json.str(m, "createdAt")))
                .build();
    }

    private static LocalDate parseDate(String raw) {
        if (raw == null) {
            return null;
        }
        try {
            return LocalDate.parse(raw.length() > 10 ? raw.substring(0, 10) : raw);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static LocalDateTime parseDateTime(String raw) {
        if (raw == null) {
            return null;
        }
        try {
            return LocalDateTime.parse(raw.replace(' ', 'T').substring(0, Math.min(19, raw.length())));
        } catch (RuntimeException e) {
            LocalDate d = parseDate(raw);
            return d == null ? null : d.atStartOfDay();
        }
    }

    public long postId() {
        return postId;
    }

    public long authorId() {
        return authorId;
    }

    /** 작성자 아이디. 서버가 주지 않으면 null. */
    public String authorName() {
        return authorName;
    }

    public PostType type() {
        return type;
    }

    public String itemName() {
        return itemName;
    }

    public Category category() {
        return category;
    }

    public PlaceGroup location() {
        return location;
    }

    public String placeDetail() {
        return placeDetail;
    }

    /** 실제 분실·습득 날짜. 사용자가 비워둘 수 있으므로 null 일 수 있다(R-07). */
    public LocalDate eventDate() {
        return eventDate;
    }

    public String features() {
        return features;
    }

    public String description() {
        return description;
    }

    public PostStatus status() {
        return status;
    }

    public boolean isDeleted() {
        return deleted;
    }

    /** 첨부 사진 주소(최대 3장). */
    public List<String> imageUrls() {
        return imageUrls;
    }

    public LocalDateTime createdAt() {
        return createdAt;
    }

    /** 대표 사진. 없으면 null -> 화면에서 기본 이미지를 쓴다(R-13, A4). */
    public String thumbnailUrl() {
        return imageUrls.isEmpty() ? null : imageUrls.get(0);
    }

    /** 카드에 쓰는 '장소 · 날짜' 한 줄. 선택 입력이 비면 '미지정/미입력'으로 보여 준다. */
    public String placeAndDateLine() {
        StringBuilder sb = new StringBuilder();
        sb.append(location == PlaceGroup.UNSPECIFIED ? "미지정" : location.label());
        if (placeDetail != null && !placeDetail.isEmpty()) {
            sb.append(' ').append(placeDetail);
        }
        sb.append("  ·  ");
        sb.append(eventDate == null ? "날짜 미입력" : eventDate.toString());
        return sb.toString();
    }

    /** 카드에 쓰는 특징 요약(R-13). */
    public String featureSummary(int maxChars) {
        String base = features != null ? features : description;
        if (base == null || base.trim().isEmpty()) {
            return "특징 미입력";
        }
        String one = base.replaceAll("\\s+", " ").trim();
        return one.length() <= maxChars ? one : one.substring(0, maxChars) + "…";
    }

    /** 내가 쓴 글인지. 관리 버튼 표시 판단에 쓰고, 서버에서도 다시 검사한다(보고서 51쪽). */
    public boolean isMine(long myUserId) {
        return authorId != 0 && authorId == myUserId;
    }

    /** 채팅을 새로 시작할 수 있는 글인지(R-16, UC-05 E1·E2). */
    public boolean canStartChat(long myUserId) {
        return status == PostStatus.ACTIVE && !deleted && !isMine(myUserId);
    }

    public static final class Builder {
        private long postId;
        private long authorId;
        private String authorName;
        private PostType type;
        private String itemName;
        private Category category;
        private PlaceGroup location;
        private String placeDetail;
        private LocalDate eventDate;
        private String features;
        private String description;
        private PostStatus status;
        private boolean deleted;
        private List<String> imageUrls;
        private LocalDateTime createdAt;

        public Builder postId(long v) {
            this.postId = v;
            return this;
        }

        public Builder authorId(long v) {
            this.authorId = v;
            return this;
        }

        public Builder authorName(String v) {
            this.authorName = v;
            return this;
        }

        public Builder type(PostType v) {
            this.type = v;
            return this;
        }

        public Builder itemName(String v) {
            this.itemName = v;
            return this;
        }

        public Builder category(Category v) {
            this.category = v;
            return this;
        }

        public Builder location(PlaceGroup v) {
            this.location = v;
            return this;
        }

        public Builder placeDetail(String v) {
            this.placeDetail = v;
            return this;
        }

        public Builder eventDate(LocalDate v) {
            this.eventDate = v;
            return this;
        }

        public Builder features(String v) {
            this.features = v;
            return this;
        }

        public Builder description(String v) {
            this.description = v;
            return this;
        }

        public Builder status(PostStatus v) {
            this.status = v;
            return this;
        }

        public Builder deleted(boolean v) {
            this.deleted = v;
            return this;
        }

        public Builder imageUrls(List<String> v) {
            this.imageUrls = v;
            return this;
        }

        public Builder createdAt(LocalDateTime v) {
            this.createdAt = v;
            return this;
        }

        public Post build() {
            return new Post(this);
        }
    }
}
