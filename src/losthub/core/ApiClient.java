package losthub.core;

import java.util.List;

import losthub.model.ChatRoomInfo;
import losthub.model.Message;
import losthub.model.Post;
import losthub.model.PostSearchRequest;

/**
 * 서버 통신 모듈. 보고서 41~47쪽 기능 명세(F-01·F-02·F-04·F-05)의 클라이언트 쪽 짝이다.
 *
 * <p>구현은 두 가지다.
 * <ul>
 *   <li>{@link HttpApiClient} — 실제 서버에 HTTPS 로 요청한다.
 *   <li>{@link MockApiClient} — 서버 없이 메모리 안의 가짜 데이터로 답한다(화면 확인용).
 * </ul>
 *
 * <p>모든 메서드는 화면 스레드(EDT)가 아닌 곳에서 부르는 것을 전제로 한다.
 * 화면에서는 {@link losthub.ui.Async} 를 통해 호출한다.
 */
public interface ApiClient {

    // --- F-01 회원 인증 -------------------------------------------------

    /** 회원가입. 아이디 중복·형식 오류는 {@link ApiException} 으로 알린다(UC-01 E2). */
    void signUp(String username, String password) throws ApiException;

    /** 로그인. 성공하면 세션 정보를 돌려준다(sessionId, userId, username). */
    Session login(String username, String password) throws ApiException;

    /** 로그아웃. 서버 세션을 무효화한다. 실패해도 클라이언트 세션은 지운다. */
    void logout();

    // --- F-02 게시글 조회 -----------------------------------------------

    /** 조건에 맞는 진행 중·미삭제 글을 등록 시각 최신순으로 조회한다(R-09~R-11, R-15). */
    List<Post> searchPosts(PostSearchRequest request) throws ApiException;

    /** 게시글 상세 조회(R-14). 삭제된 글은 서버가 거부한다(UC-04 E1). */
    Post getPost(long postId) throws ApiException;

    // --- F-02 게시글 쓰기 (팀원 화면이 쓴다) ------------------------------

    /** 게시글 등록(R-04·R-05). 사진은 {@code imageFiles} 로 함께 보낸다. */
    Post createPost(Post draft, java.util.List<java.io.File> imageFiles) throws ApiException;

    /** 게시글 수정. 작성자 본인과 수정 가능 상태는 서버가 다시 검사한다(UC-02 S1). */
    Post updatePost(long postId, Post draft, java.util.List<String> keptImageUrls,
                    java.util.List<java.io.File> newImages) throws ApiException;

    /** 완료 처리(R-21·R-22). 되돌릴 수 없다. */
    void completePost(long postId) throws ApiException;

    /** 소프트 삭제(R-24). 기존 채팅은 읽기 전용으로 남는다. */
    void deletePost(long postId) throws ApiException;

    /** 내가 등록한 글(R-25). */
    java.util.List<Post> getMyPosts() throws ApiException;

    /** 내가 문의한 글(R-26). */
    java.util.List<Post> getContactedPosts() throws ApiException;

    // --- F-04 채팅 ------------------------------------------------------

    /** 게시글 기준으로 채팅방을 연다. 기존 방이 있으면 그 방을 돌려준다(R-16). */
    ChatRoomInfo openChat(long postId) throws ApiException;

    /** 내가 참여 중인 채팅방 목록(R-19). */
    List<ChatRoomInfo> getChatRooms() throws ApiException;

    /** 채팅방의 과거 대화 내역(R-19). */
    List<Message> getMessages(long chatRoomId) throws ApiException;

    /**
     * 메시지 전송. WebSocket 이 끊긴 동안 쓰는 대체 경로다.
     * 빈 메시지는 보내기 전에 막고(R-17), 완료·삭제된 글이면 서버가 거부한다(R-20).
     */
    Message sendMessage(long chatRoomId, String content) throws ApiException;

    // --- F-03 사진 조회 -------------------------------------------------

    /**
     * 글 하나의 사진 주소 목록.
     *
     * <p>목록 조회는 글마다 사진을 캐묻지 않고 글만 먼저 돌려준다(그래야 목록이 바로 뜬다).
     * 카드가 화면에 걸린 뒤 이 메서드로 사진을 따로 받아 채운다.
     */
    java.util.List<String> imageUrls(long postId) throws ApiException;

    /** 사진 내려받기. 실패하면 화면에서 기본 이미지를 쓴다(UC-03 A4). */
    byte[] fetchImage(String url) throws ApiException;

    // --- F-05 실시간 연결 -----------------------------------------------

    /** 실시간 채팅 연결을 만든다. 아직 연결하지는 않는다. */
    ChatSocket openSocket(ChatSocket.Listener listener);

    /** 화면 상단에 표시할 연결 대상 설명(예: "목업 모드" 또는 서버 주소). */
    String describeTarget();
}
