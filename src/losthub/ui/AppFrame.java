package losthub.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

import losthub.core.Api;
import losthub.core.ApiException;
import losthub.core.Session;
import losthub.model.ChatRoomInfo;
import losthub.model.Post;
import losthub.model.PostType;
import losthub.ui.my.MyPagePanel;
import losthub.ui.post.PostDetailPanel;
import losthub.ui.post.PostFormPanel;
import losthub.ui.screen.ChatScreen;
import losthub.ui.screen.LoginScreen;
import losthub.ui.screen.MainScreen;
import losthub.ui.screen.SearchScreen;
import losthub.ui.screen.SignUpScreen;

/**
 * 공통 화면 틀. 상단 바 하나를 두고 가운데 화면만 카드로 바꿔 끼운다.
 *
 * <p>모든 서비스 화면은 로그인 후에만 열리고, 세션이 없으면 로그인 화면으로 돌린다(R-03).
 */
public final class AppFrame extends JFrame implements Nav, Navigator {

    private static final long serialVersionUID = 1L;

    private static final String LOGIN = "login";
    private static final String SIGN_UP = "signUp";
    private static final String MAIN = "main";
    private static final String SEARCH = "search";
    private static final String CHAT = "chat";
    private static final String DETAIL = "detail";
    private static final String MY_PAGE = "myPage";
    private static final String POST_FORM = "postForm";

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final TopBar topBar = new TopBar(this);
    private final Map<String, Screen> screens = new LinkedHashMap<>();

    private Screen showing;
    private String showingKey;
    private final java.util.Deque<String> history = new java.util.ArrayDeque<>();
    private boolean goingBack;

    public AppFrame() {
        super("LostHub — 캠퍼스 분실물 찾기");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 680));
        setSize(new Dimension(1180, 780));
        setLocationRelativeTo(null);

        content.setBackground(Theme.BG);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.add(topBar, BorderLayout.NORTH);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);

        register(LOGIN, new LoginScreen(this));
        register(SIGN_UP, new SignUpScreen(this));
        register(MAIN, new MainScreen(this));
        register(SEARCH, new SearchScreen(this));
        register(CHAT, new ChatScreen(this));

        showLogin();
    }

    private void register(String key, Screen screen) {
        screens.put(key, screen);
        content.add(screen.component(), key);
    }

    /** 같은 자리의 화면을 새로 만든 것으로 바꿔 끼운다(이전 내용이 남지 않도록). */
    private void replace(String key, Screen screen) {
        Screen previous = screens.remove(key);
        if (previous != null) {
            content.remove(previous.component());
        }
        register(key, screen);
    }

    private void show(String key) {
        Screen next = screens.get(key);
        if (next == null) {
            return;
        }
        if (showing != null && showing != next) {
            showing.onHide();
            if (showingKey != null && !goingBack && !POST_FORM.equals(showingKey)) {
                history.push(showingKey);       // goBack() 에서 쓴다 (등록·수정 화면은 기록하지 않는다)
            }
        }
        showing = next;
        showingKey = key;
        topBar.setVisible(next.showsTopBar());
        topBar.refresh(next.title());
        cards.show(content, key);
        next.onShow();
        content.revalidate();
        content.repaint();
    }

    /** 로그인이 필요한 화면으로 가기 전 검사(R-03, UC-01 E3). */
    private boolean requireLogin() {
        if (Session.isLoggedIn()) {
            return true;
        }
        Dialogs.error(this, "로그인 후 이용할 수 있습니다.");
        showLogin();
        return false;
    }

    // ------------------------------------------------------------------
    // Nav
    // ------------------------------------------------------------------

    @Override
    public void showLogin() {
        show(LOGIN);
    }

    @Override
    public void showSignUp() {
        show(SIGN_UP);
    }

    @Override
    public void showMain() {
        if (requireLogin()) {
            show(MAIN);
        }
    }

    @Override
    public void showSearch(String keyword) {
        if (!requireLogin()) {
            return;
        }
        ((SearchScreen) screens.get(SEARCH)).setKeyword(keyword);
        show(SEARCH);
    }

    @Override
    public void showPostDetail(long postId) {
        if (!requireLogin()) {
            return;
        }
        // 상세 화면은 글마다 새로 만든다(이전 글 내용이 남지 않도록). fe2 의 상세 화면을 쓴다.
        replace(DETAIL, new PanelScreen(new PostDetailPanel(this, postId), "게시글"));
        show(DETAIL);
    }

    @Override
    public void showChatList() {
        if (requireLogin()) {
            ((ChatScreen) screens.get(CHAT)).selectRoom(null);
            show(CHAT);
        }
    }

    @Override
    public void openChatRoom(ChatRoomInfo room) {
        if (requireLogin()) {
            ((ChatScreen) screens.get(CHAT)).selectRoom(room);
            show(CHAT);
        }
    }

    @Override
    public void showMyPage() {
        if (requireLogin()) {
            replace(MY_PAGE, new PanelScreen(new MyPagePanel(this), "MY 페이지"));
            show(MY_PAGE);
        }
    }

    @Override
    public void showPostForm(PostType type) {
        if (requireLogin()) {
            String title = type == PostType.LOST ? "분실물 등록" : "습득물 등록";
            replace(POST_FORM, new PanelScreen(new PostFormPanel(this, type), title));
            show(POST_FORM);
        }
    }

    @Override
    public void showPostEdit(Post post) {
        if (requireLogin()) {
            replace(POST_FORM, new PanelScreen(new PostFormPanel(this, post), "글 수정"));
            show(POST_FORM);
        }
    }

    @Override
    public void goBack() {
        while (!history.isEmpty()) {
            String key = history.pop();
            if (!key.equals(showingKey) && screens.containsKey(key)) {
                goingBack = true;       // 뒤로 가는 동안에는 기록을 쌓지 않는다
                try {
                    show(key);
                } finally {
                    goingBack = false;
                }
                return;
            }
        }
        showMain();
    }

    // ------------------------------------------------------------------
    // Navigator (fe2 화면이 부르는 약속). 나머지 메서드는 Nav 쪽과 같은 이름이라 그대로 쓴다.
    // ------------------------------------------------------------------

    @Override
    public void goHome() {
        showMain();
    }

    /** 상세 화면의 「채팅으로 문의하기」. 방을 열고(또는 기존 방을 찾고) 채팅 화면으로 간다. */
    @Override
    public void openChatForPost(long postId) {
        if (!requireLogin()) {
            return;
        }
        Async.run(() -> Api.get().openChat(postId), this::openChatRoom,
                err -> handleApiError(this, err));
    }

    @Override
    public void logout() {
        Api.get().logout();          // 서버 세션 무효화(목업에서는 소켓 정리)
        Session.clear();             // 클라이언트 세션 ID 삭제(UC-01 S2)
        showLogin();
    }

    @Override
    public void handleApiError(Component owner, ApiException error) {
        if (error.isUnauthorized()) {
            Session.clear();
            Dialogs.sessionExpired(owner == null ? this : owner);
            showLogin();
            return;
        }
        Dialogs.error(owner == null ? this : owner, error.getMessage());
    }
}
