package losthub.dev;

import java.util.List;
import java.util.Map;

import losthub.core.Api;
import losthub.core.ApiClient;
import losthub.core.ApiException;
import losthub.core.Json;
import losthub.core.Session;
import losthub.model.Category;
import losthub.model.ChatRoomInfo;
import losthub.model.Message;
import losthub.model.Period;
import losthub.model.Post;
import losthub.model.PostSearchRequest;
import losthub.model.PostStatus;
import losthub.model.PostType;

/**
 * 담당 1(황시은) 파트의 규칙을 목업으로 확인하는 점검 실행기.
 *
 * <pre>
 *   java -cp out losthub.dev.SelfTest
 * </pre>
 *
 * <p>검색·필터·정렬(R-09~R-11, R-15), 채팅 생성과 읽기 전용(R-16~R-20),
 * 회원 입력 규칙(R-01~R-03)을 확인한다. 화면을 띄우지 않으므로 빠르다.
 */
public final class SelfTest {

    private static int failures;

    private SelfTest() {
    }

    public static void main(String[] args) throws Exception {
        ApiClient api = Api.get();
        System.out.println("대상: " + api.describeTarget());

        checkAuth(api);
        checkSearch(api);
        checkDetail(api);
        checkChat(api);
        checkEtc(api);

        System.out.println();
        if (failures == 0) {
            System.out.println("모든 점검 통과");
        } else {
            System.out.println(failures + "건 실패");
            System.exit(1);
        }
    }

    /** R-01~R-03 회원 인증. */
    private static void checkAuth(ApiClient api) throws Exception {
        Session.clear();
        try {
            api.searchPosts(PostSearchRequest.empty());
            fail("비로그인 검색이 통과했다");
        } catch (ApiException e) {
            check("비로그인 요청 거부", e.isUnauthorized());
        }
        try {
            api.login("siheun", "wrong");
            fail("틀린 비밀번호로 로그인되었다");
        } catch (ApiException e) {
            check("로그인 실패 안내", e.getMessage().contains("일치하지"));
        }
        try {
            api.signUp("siheun", "password1");
            fail("중복 아이디로 가입되었다");
        } catch (ApiException e) {
            check("아이디 중복 안내", "DUPLICATE_USERNAME".equals(e.code()));
        }
        try {
            api.signUp("ab", "password1");
            fail("짧은 아이디로 가입되었다");
        } catch (ApiException e) {
            check("아이디 형식 검사", e.statusCode() == 400);
        }
        try {
            api.signUp("newuser", "short");
            fail("짧은 비밀번호로 가입되었다");
        } catch (ApiException e) {
            check("비밀번호 형식 검사", e.statusCode() == 400);
        }
        api.signUp("NewUser_1", "password9");
        Session fresh = api.login("NEWUSER_1", "password9");
        check("아이디 대소문자 정규화", "newuser_1".equals(fresh.username()));

        Session.set(api.login("siheun", "password1"));
        check("로그인 세션 보관", Session.isLoggedIn() && Session.currentUserId() == 1);
    }

    /** R-09~R-11, R-15 목록과 검색. */
    private static void checkSearch(ApiClient api) throws Exception {
        List<Post> all = api.searchPosts(PostSearchRequest.empty());
        check("완료·삭제 글 제외",
                all.stream().noneMatch(p -> p.deleted || p.status != PostStatus.ACTIVE));
        check("등록 시각 최신순 정렬", isSortedDesc(all));
        System.out.println("  (진행 중 글 " + all.size() + "건)");

        List<Post> keyword = api.searchPosts(PostSearchRequest.empty().keyword("  에어팟   "));
        check("키워드 검색(앞뒤 공백 정리)",
                keyword.size() == 1 && keyword.get(0).title.contains("에어팟"));
        check("상세 설명도 검색 대상",
                api.searchPosts(PostSearchRequest.empty().keyword("열람실")).size() == 1);

        check("구분 필터", api.searchPosts(PostSearchRequest.empty().type(PostType.FOUND))
                .stream().allMatch(p -> p.type == PostType.FOUND));
        check("카테고리 필터", api.searchPosts(PostSearchRequest.empty().category(Category.ELECTRONICS))
                .stream().allMatch(p -> p.category == Category.ELECTRONICS));
        check("기간 필터는 날짜 없는 글을 제외",
                api.searchPosts(PostSearchRequest.empty().period(Period.TODAY))
                        .stream().allMatch(p -> p.eventDate != null));

        PostSearchRequest filters = PostSearchRequest.empty()
                .type(PostType.LOST).category(Category.WALLET_BAG).period(Period.LAST_7);
        check("걸린 필터 개수", filters.activeFilterCount() == 3);
        filters.resetFilters();
        check("필터 한 번에 초기화", filters.hasNoFilter());
    }

    /** R-14, UC-04 E1 상세 조회. */
    private static void checkDetail(ApiClient api) throws Exception {
        check("상세 조회", api.getPost(1).title.equals("에어팟 프로 2"));
        try {
            api.getPost(8);
            fail("삭제된 글 상세가 열렸다");
        } catch (ApiException e) {
            check("삭제된 글 상세 제한", e.statusCode() == 404);
        }
    }

    /** R-16~R-20 채팅. */
    private static void checkChat(ApiClient api) throws Exception {
        long me = Session.currentUserId();
        check("내 글에는 채팅 불가", !api.getPost(4).canStartChat(me));
        try {
            api.openChat(4);
            fail("내 글에 채팅방이 생겼다");
        } catch (ApiException e) {
            check("내 글 채팅 거부", "OWN_POST".equals(e.code()));
        }

        ChatRoomInfo room = api.openChat(1);
        check("같은 글은 기존 방 재사용", room.chatRoomId == api.openChat(1).chatRoomId);

        int before = api.getMessages(room.chatRoomId).size();
        Message sent = api.sendMessage(room.chatRoomId, "  점검 메시지  ");
        check("메시지 저장", api.getMessages(room.chatRoomId).size() == before + 1);
        check("앞뒤 공백 정리", sent.content.equals("점검 메시지"));
        check("보낸 사람 표시", sent.isMine(me));
        try {
            api.sendMessage(room.chatRoomId, "   ");
            fail("빈 메시지가 전송되었다");
        } catch (ApiException e) {
            check("빈 메시지 차단", "BLANK_MESSAGE".equals(e.code()));
        }

        List<ChatRoomInfo> rooms = api.getChatRooms();
        ChatRoomInfo completed = rooms.stream()
                .filter(r -> r.postStatus == PostStatus.COMPLETED).findFirst().orElse(null);
        ChatRoomInfo deleted = rooms.stream()
                .filter(r -> r.postDeleted).findFirst().orElse(null);
        check("완료 글 채팅 읽기 전용", completed != null && completed.isReadOnly());
        check("삭제 글 채팅 읽기 전용", deleted != null && deleted.isReadOnly());
        check("완료 글 과거 대화는 조회 가능", api.getMessages(completed.chatRoomId).size() == 3);
        check("완료 글 전송 차단", sendRejected(api, completed.chatRoomId));
        check("삭제 글 전송 차단", sendRejected(api, deleted.chatRoomId));
    }

    /** 사진과 JSON. */
    private static void checkEtc(ApiClient api) throws Exception {
        check("사진 받기", api.fetchImage("mock://image/airpods").length > 100);

        String json = Json.write(Map.of("a", 1, "b", "따옴표\"와\n줄바꿈"));
        Map<String, Object> back = Json.asObject(Json.parse(json));
        check("JSON 왕복", "따옴표\"와\n줄바꿈".equals(back.get("b")));
    }

    private static boolean sendRejected(ApiClient api, long chatRoomId) {
        try {
            api.sendMessage(chatRoomId, "보내볼까요");
            return false;
        } catch (ApiException e) {
            return "READ_ONLY".equals(e.code());
        }
    }

    private static boolean isSortedDesc(List<Post> posts) {
        for (int i = 1; i < posts.size(); i++) {
            if (posts.get(i - 1).createdAt.isBefore(posts.get(i).createdAt)) {
                return false;
            }
        }
        return true;
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "  PASS  " : "  FAIL  ") + name);
        if (!ok) {
            failures++;
        }
    }

    private static void fail(String name) {
        check(name, false);
    }
}
