package losthub.api;

import losthub.model.Post;
import losthub.model.PostForm;

import java.awt.image.BufferedImage;
import java.util.List;

/**
 * 서버와 이야기하는 창구. 화면은 이 인터페이스만 부르고, 지금은 FakeApiClient가 대신 답함.
 * 서버가 준비되면 같은 메서드를 가진 실제 구현으로 Api.use(...)에서 바꿔 끼우면 됨.
 *
 * 모든 메서드는 서버를 기다리느라 오래 걸릴 수 있으니 화면에서는 반드시 Async.run(...)으로 부를 것.
 *
 * 서버 담당에게 요청할 항목 (담당 2 화면 기준):
 *  - 게시글 상세 조회, 등록(사진 포함), 수정, 완료 처리, 삭제
 *  - 내가 등록한 게시글 목록
 *  - 내가 연락한 게시글 목록 (채팅방이 있는 게시글)
 *  - 사진 조회 (URL로 이미지 받기)
 */
public interface ApiClient {

    Post getPost(long postId) throws ApiException;

    Post createPost(PostForm form) throws ApiException;

    Post updatePost(long postId, PostForm form) throws ApiException;

    void completePost(long postId) throws ApiException;

    void deletePost(long postId) throws ApiException;

    List<Post> getMyPosts() throws ApiException;

    List<Post> getContactedPosts() throws ApiException;

    /** 사진 한 장 받아오기. 사진이 없거나 못 읽으면 null. */
    BufferedImage fetchImage(String url) throws ApiException;
}
