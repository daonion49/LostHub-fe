package losthub.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 게시글 한 건 (서버 응답과 1:1로 맞출 데이터 상자).
 * 필드 이름은 서버 JSON 키와 같게 맞추면 Gson 같은 라이브러리로 바로 변환됨.
 */
public class Post {
    public long id;
    public PostType type;
    public PostStatus status = PostStatus.ACTIVE;
    public String title;
    public Category category;          // 미지정이면 null
    public String place;               // 미지정이면 null
    public LocalDate eventDate;        // 분실·습득한 날짜
    public String features = "";       // 특징 (선택)
    public String description = "";    // 상세 설명 (선택)
    public long authorId;
    public String authorName;
    public List<String> imageUrls = new ArrayList<>();

    public boolean isCompleted() {
        return status == PostStatus.COMPLETED;
    }

    /** 카드·썸네일에 크게 보여줄 한 글자 (사진이 없을 때 대신 사용). */
    public String initial() {
        if (title == null || title.isBlank()) {
            return "?";
        }
        return title.trim().substring(0, 1);
    }
}
