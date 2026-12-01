package losthub.ui.screen;

import javax.swing.JComponent;
import javax.swing.JPanel;

import losthub.model.Post;
import losthub.model.PostType;
import losthub.ui.Nav;
import losthub.ui.Navigator;
import losthub.ui.Screen;
import losthub.ui.my.MyPagePanel;
import losthub.ui.post.PostDetailPanel;
import losthub.ui.post.PostFormPanel;

/**
 * 팀원(강다언)이 만든 패널을 담당 1 쪽 화면 틀에 끼우는 껍데기.
 *
 * <p>팀원 화면은 {@link JPanel} 이고 이쪽 틀은 {@link Screen} 을 받으므로,
 * 패널을 그대로 감싸 상단 바와 화면 전환에 태운다. 패널 자체는 고치지 않는다.
 */
public final class PanelScreen implements Screen {

    private final JComponent panel;
    private final String title;

    private PanelScreen(JComponent panel, String title) {
        this.panel = panel;
        this.title = title;
    }

    /** MY 페이지(Figma 8번 / UC-06). */
    public static PanelScreen myPage(Nav nav) {
        return new PanelScreen(new MyPagePanel((Navigator) nav), "MY 페이지");
    }

    /** 게시글 상세(Figma 4·9·11번 / UC-04). 작성자면 수정·완료·삭제 버튼이 함께 나온다. */
    public static PanelScreen postDetail(Nav nav, long postId) {
        return new PanelScreen(new PostDetailPanel((Navigator) nav, postId), "게시글");
    }

    /** 게시글 등록(Figma 5·6번 / UC-02). */
    public static PanelScreen postForm(Nav nav, PostType type) {
        PostType chosen = type == null ? PostType.FOUND : type;
        return new PanelScreen(new PostFormPanel((Navigator) nav, chosen),
                chosen == PostType.FOUND ? "습득물 등록" : "분실물 등록");
    }

    /** 내 글 수정. 등록 화면을 그대로 쓴다(UC-02 S1). */
    public static PanelScreen postEdit(Nav nav, Post post) {
        return new PanelScreen(new PostFormPanel((Navigator) nav, post), "글 수정");
    }

    @Override
    public JComponent component() {
        return panel;
    }

    @Override
    public String title() {
        return title;
    }
}
