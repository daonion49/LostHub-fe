package losthub.api;

import losthub.model.Category;
import losthub.model.Post;
import losthub.model.PostForm;
import losthub.model.PostStatus;
import losthub.model.PostType;

import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 서버 없이 화면을 만들어 보기 위한 가짜 구현. 데이터는 메모리에만 있고, 프로그램을 끄면 사라짐.
 * 처음 들어 있는 글은 Figma 화면 4·8·9·11에 나온 예시와 같음.
 */
public class FakeApiClient implements ApiClient {

    private final Map<Long, Post> posts = new LinkedHashMap<>();
    private final List<Long> contactedIds = new ArrayList<>();
    private long nextId = 100;

    /** 테스트용: 다음 호출 한 번을 일부러 실패시켜서 팝업을 확인할 수 있음. */
    private ApiException.Kind failNext;

    public FakeApiClient() {
        LocalDate d = LocalDate.of(2026, 11, 18);

        // 1: 남이 쓴 글 (Figma 4)
        add(1, 민준(), PostType.FOUND, "에어팟 프로 (흰색)", Category.ELECTRONICS, "공과·AI융합", d,
                "흰색 · 케이스에 별 스티커", "점심시간쯤 벤치에서 주웠어요. 지금은 제가 보관 중이고, 주인이면 채팅으로 연락 주세요.", 3);
        // 2~5: 내가 쓴 글 (Figma 8, 9, 11)
        long me = Session.userId();
        Post p2 = add(2, me, PostType.FOUND, "에어팟 프로 (흰색)", Category.ELECTRONICS, "공과·AI융합", d,
                "흰색 · 케이스에 별 스티커", "점심시간쯤 벤치에서 주웠어요. 지금은 제가 보관 중이고, 주인이면 채팅으로 연락 주세요.", 3);
        p2.authorName = "다언";
        add(3, me, PostType.LOST, "검정 장지갑", Category.WALLET_BAG, "중앙도서관", d.minusDays(1),
                "검정 · 카드 3장 들어 있음", "3층 열람실에서 잃어버린 것 같아요.", 0).authorName = "다언";
        add(4, me, PostType.LOST, "파란 텀블러", Category.ETC, "인문대학", d.minusDays(2),
                "파란색 · 스티커 2개", "", 0).authorName = "다언";
        Post done = add(5, me, PostType.FOUND, "장우산 (검정)", Category.ETC, "자연과학대학", d.minusDays(3),
                "검정 · 나무 손잡이", "정문 앞 우산꽂이 옆에 있었어요.", 0);
        done.authorName = "다언";
        done.status = PostStatus.COMPLETED;
        // 6~8: 내가 연락한 글 (남이 쓴 글)
        add(6, 민준(), PostType.LOST, "갈색 가죽 카드지갑", Category.CARD_ID, "학생회관", d.minusDays(4),
                "갈색 · 이니셜 K", "", 1);
        add(7, 민준(), PostType.FOUND, "학생증 (공과대학)", Category.CARD_ID, "공과·AI융합", d.minusDays(5),
                "", "공대 1호관 앞에서 주웠어요.", 0);
        add(8, 민준(), PostType.FOUND, "무선 마우스", Category.ELECTRONICS, "중앙도서관", d.minusDays(6),
                "검정 · 로지텍", "", 0);
        contactedIds.add(6L);
        contactedIds.add(7L);
        contactedIds.add(8L);
    }

    private static long 민준() {
        return 2;
    }

    private Post add(long id, long authorId, PostType type, String title, Category cat, String place,
                     LocalDate date, String features, String desc, int imageCount) {
        Post p = new Post();
        p.id = id;
        p.type = type;
        p.title = title;
        p.category = cat;
        p.place = place;
        p.eventDate = date;
        p.features = features;
        p.description = desc;
        p.authorId = authorId;
        p.authorName = authorId == 2 ? "민준" : "다언";
        for (int i = 0; i < imageCount; i++) {
            p.imageUrls.add("fake://image/" + id + "/" + i);
        }
        posts.put(id, p);
        return p;
    }

    public void failNext(ApiException.Kind kind) {
        this.failNext = kind;
    }

    private void maybeFail() throws ApiException {
        if (failNext != null) {
            ApiException.Kind k = failNext;
            failNext = null;
            throw new ApiException(k, "테스트용 실패: " + k);
        }
    }

    private Post find(long id) throws ApiException {
        Post p = posts.get(id);
        if (p == null) {
            throw new ApiException(ApiException.Kind.NOT_FOUND, "게시글을 찾을 수 없어요");
        }
        return p;
    }

    @Override
    public Post getPost(long postId) throws ApiException {
        maybeFail();
        return copy(find(postId));
    }

    @Override
    public Post createPost(PostForm f) throws ApiException {
        maybeFail();
        Post p = new Post();
        p.id = nextId++;
        apply(p, f);
        p.authorId = Session.userId();
        p.authorName = Session.userName();
        posts.put(p.id, p);
        return copy(p);
    }

    @Override
    public Post updatePost(long postId, PostForm f) throws ApiException {
        maybeFail();
        Post p = find(postId);
        if (p.isCompleted()) {
            throw new ApiException(ApiException.Kind.INVALID, "완료된 글은 수정할 수 없어요");
        }
        PostType keep = p.type; // 습득/분실 구분은 바꿀 수 없음
        apply(p, f);
        p.type = keep;
        return copy(p);
    }

    private void apply(Post p, PostForm f) {
        p.type = f.type;
        p.title = f.title;
        p.category = f.category;
        p.place = f.place;
        p.eventDate = f.eventDate;
        p.features = f.features == null ? "" : f.features;
        p.description = f.description == null ? "" : f.description;
        p.imageUrls = new ArrayList<>(f.keptImageUrls);
        for (int i = 0; i < f.newImages.size(); i++) {
            p.imageUrls.add("fake://image/" + p.id + "/new" + i + "/" + f.newImages.get(i).getName());
        }
    }

    @Override
    public void completePost(long postId) throws ApiException {
        maybeFail();
        find(postId).status = PostStatus.COMPLETED;
    }

    @Override
    public void deletePost(long postId) throws ApiException {
        maybeFail();
        find(postId);
        posts.remove(postId);
        contactedIds.remove(postId);
    }

    @Override
    public List<Post> getMyPosts() throws ApiException {
        maybeFail();
        return posts.values().stream()
                .filter(p -> p.authorId == Session.userId())
                .map(FakeApiClient::copy)
                .collect(Collectors.toList());
    }

    @Override
    public List<Post> getContactedPosts() throws ApiException {
        maybeFail();
        List<Post> out = new ArrayList<>();
        for (Long id : contactedIds) {
            Post p = posts.get(id);
            if (p != null) {
                out.add(copy(p));
            }
        }
        return out;
    }

    @Override
    public BufferedImage fetchImage(String url) {
        return null; // 가짜 서버에는 실제 사진이 없어서, 화면이 글자 자리표시자를 보여줌
    }

    private static Post copy(Post s) {
        Post p = new Post();
        p.id = s.id;
        p.type = s.type;
        p.status = s.status;
        p.title = s.title;
        p.category = s.category;
        p.place = s.place;
        p.eventDate = s.eventDate;
        p.features = s.features;
        p.description = s.description;
        p.authorId = s.authorId;
        p.authorName = s.authorName;
        p.imageUrls = new ArrayList<>(s.imageUrls);
        return p;
    }
}
