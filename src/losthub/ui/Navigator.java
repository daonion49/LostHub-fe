package losthub.ui;

import losthub.model.Post;
import losthub.model.PostType;

/**
 * 화면 사이를 오가는 약속. 화면은 "다른 화면을 직접 만들지 않고" 이 인터페이스로 부탁만 함.
 * 실제 구현(화면 전환 장치)은 담당 1의 MainFrame/Router가 맡고, 개발 중에는 dev/DevMain이 대신함.
 */
public interface Navigator {

    void goHome();

    /** 바로 이전 화면으로 (← 목록으로). */
    void goBack();

    void showLogin();

    void logout();

    void showPostDetail(long postId);

    /** 새 글 쓰기 (습득물 또는 분실물). */
    void showPostForm(PostType type);

    /** 내 글 수정 (등록 화면을 그대로 재사용). */
    void showPostEdit(Post post);

    void showMyPage();

    /** 이 글에 대한 채팅방으로 들어가기. 채팅 화면은 담당 1 쪽임. */
    void openChatForPost(long postId);
}
