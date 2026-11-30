package losthub.ui;

import java.awt.Component;

import losthub.core.ApiException;
import losthub.model.ChatRoomInfo;
import losthub.model.PostType;

/**
 * 화면 전환 창구. 각 화면은 다른 화면을 직접 만들지 않고 이 인터페이스만 부른다.
 * 구현은 {@link AppFrame}.
 */
public interface Nav {

    /** 로그인 화면(비로그인 상태의 시작점, R-03). */
    void showLogin();

    void showSignUp();

    /** 메인 화면(진행 중인 최근 글 목록). */
    void showMain();

    /**
     * 검색 결과 화면.
     *
     * @param keyword 검색어. 없으면 null
     */
    void showSearch(String keyword);

    /** 게시글 상세 화면. */
    void showPostDetail(long postId);

    /** 대화 목록 + 채팅방 화면. */
    void showChatList();

    /** 특정 채팅방을 연 상태로 채팅 화면을 띄운다. */
    void openChatRoom(ChatRoomInfo room);

    /** MY 페이지(팀원 담당 화면). */
    void showMyPage();

    /** 게시글 등록 화면(팀원 담당 화면). */
    void showPostForm(PostType type);

    /**
     * 내 글 수정. 등록 화면을 그대로 재사용한다(팀원 담당 화면).
     * fe2 의 {@code Navigator.showPostEdit} 과 같은 자리다.
     */
    void showPostEdit(losthub.model.Post post);

    /** 바로 이전 화면으로 (← 뒤로). fe2 의 {@code Navigator.goBack} 과 같은 자리다. */
    void goBack();

    /** 로그아웃하고 로그인 화면으로 돌아간다(UC-01 S2). */
    void logout();

    /**
     * 서버 오류를 공통으로 처리한다. 세션 만료면 안내 후 로그인 화면으로 보낸다(R-03, UC-01 E4).
     */
    void handleApiError(Component owner, ApiException error);
}
