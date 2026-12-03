package losthub.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import losthub.core.Json;

/**
 * 게시글 한 건. 필드 이름과 모양은 팀원(강다언)의 fe2 `model/Post` 에 맞췄다 —
 * 공개 필드를 직접 읽고 쓰며, 서버 JSON 키와 1:1로 맞춘다.
 *
 * <p>fe2 에 없던 필드 세 개를 더 두었다. 합칠 때 함께 가져가야 한다.
 * <ul>
 *   <li>{@link #createdAt} — 목록을 등록 시각 최신순으로 정렬하는 데 쓴다(R-11).
 *   <li>{@link #deleted} — 삭제된 글의 채팅을 읽기 전용으로 바꾸는 데 쓴다(R-20, R-24).
 *   <li>{@link #placeDetail} — 세부 위치. 없으면 null.
 * </ul>
 *
 * <p>category·place·eventDate 같은 선택 입력은 값이 없으면 null 이다(fe2 와 같은 약속).
 */
public class Post {

    public long id;
    public PostType type;
    public PostStatus status = PostStatus.ACTIVE;
    public String title;
    public Category category;          // null = 미지정
    public String place;               // null = 미지정
    public String placeDetail;         // null = 미입력 (fe1 추가)
    public LocalDate eventDate;        // 분실·습득한 날짜. null = 미입력
    public String features = "";       // 특징 (선택)
    public String description = "";    // 상세 설명 (선택)
    public long authorId;
    public String authorName;
    public List<String> imageUrls = new ArrayList<>();
    public LocalDateTime createdAt;    // 등록 시각 (fe1 추가)
    public boolean deleted;            // 소프트 삭제 여부 (fe1 추가)

    /** 팀원(fe2) 화면이 쓰는 판단. fe1 화면에서는 status 를 직접 본다. */
    public boolean isCompleted() {
        return status == PostStatus.COMPLETED;
    }

    /** 카드·썸네일에 크게 보여줄 한 글자 (사진이 없을 때 대신 사용). 팀원(fe2) 화면도 쓴다. */
    public String initial() {
        if (title == null || title.isBlank()) {
            return "?";
        }
        return title.trim().substring(0, 1);
    }

    private static final String UNSPECIFIED = "미지정";

    /** 서버 응답(JSON 객체)에서 만든다. */
    public static Post fromJson(Map<String, Object> m) {
        Post p = new Post();
        p.id = Json.num(m, "id", Json.num(m, "postId", 0));
        p.authorId = Json.num(m, "authorId", 0);
        p.authorName = Json.str(m, "authorUsername") != null
                ? Json.str(m, "authorUsername")
                : Json.str(m, "authorName");
        p.type = PostType.from(text(m, "type", "postType"));
        p.title = Json.str(m, "title") != null ? Json.str(m, "title") : Json.str(m, "itemName");
        String category = text(m, "category", "categoryName", "categoryCode", "categoryLabel");
        p.category = UNSPECIFIED.equals(category) ? null : Category.from(category);   // 서버는 빈 값을 "미지정"으로 저장한다.
        String place = text(m, "place", "location", "placeName", "locationName");
        p.place = UNSPECIFIED.equals(place) ? null : place;
        p.placeDetail = Json.str(m, "placeDetail");
        p.eventDate = Json.date(m, "eventDate");
        p.features = orEmpty(Json.str(m, "features"));
        p.description = orEmpty(Json.str(m, "description"));
        p.status = PostStatus.from(Json.str(m, "status"));
        p.deleted = Json.bool(m, "deleted", Json.str(m, "deletedAt") != null);
        p.imageUrls = Json.strings(m, "imageUrls");
        p.createdAt = Json.dateTime(m, "createdAt");
        return p;
    }

    /**
     * 여러 이름 중 먼저 있는 값을 읽는다. 값이 객체면 그 안의 흔한 이름들을 한 번 더 본다.
     *
     * <p>서버가 {@code category} 를 어떤 이름으로 주는지는 구현에 따라 다르다
     * ({@code category}, {@code categoryName}, 또는 {@code {"name": ...}}). 이름 하나만 보면
     * 값을 놓치고, 그러면 카테고리로 거를 때 아무것도 안 나온다.
     */
    private static String text(Map<String, Object> m, String... keys) {
        for (String key : keys) {
            Object raw = m.get(key);
            if (raw instanceof Map) {
                Map<String, Object> inner = Json.asObject(raw);
                for (String innerKey : new String[] {"name", "code", "value", "label", "title"}) {
                    String v = Json.str(inner, innerKey);
                    if (v != null) {
                        return v;
                    }
                }
                continue;
            }
            String v = Json.str(m, key);
            if (v != null) {
                return v;
            }
        }
        return null;
    }

    private static String orEmpty(String v) {
        return v == null ? "" : v;
    }

    // ------------------------------------------------------------------
    // 화면에서 쓰는 도우미
    // ------------------------------------------------------------------

    /** 대표 사진. 없으면 null -> 화면에서 기본 그림을 쓴다(R-13, UC-03 A4). */
    public String thumbnailUrl() {
        return imageUrls == null || imageUrls.isEmpty() ? null : imageUrls.get(0);
    }

    /** 내가 쓴 글인지. 관리 버튼 표시 판단에 쓰고, 서버에서도 다시 검사한다. */
    public boolean isMine(long myUserId) {
        return authorId != 0 && authorId == myUserId;
    }

    /** 채팅을 새로 시작할 수 있는 글인지(R-16, UC-05 E1·E2). */
    public boolean canStartChat(long myUserId) {
        return status == PostStatus.ACTIVE && !deleted && !isMine(myUserId);
    }
}
