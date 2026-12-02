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
import losthub.model.PostType;
import losthub.ui.screen.ChatScreen;
import losthub.ui.screen.LoginScreen;
import losthub.ui.screen.MainScreen;
import losthub.ui.screen.PanelScreen;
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
    private final ChatNotifier notifier = new ChatNotifier(this, topBar);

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

        notifier.start();   // 새 채팅 메시지 알림
        showLogin();
    }

    private void register(String key, Screen screen) {
        screens.put(key, screen);
        content.add(screen.component(), key);
    }

    private void show(String key) {
        Screen next = screens.get(key);
        if (next == null) {
            return;
        }
        if (showing != null && showing != next) {
            showing.onHide();
            // 등록·수정 화면은 기록하지 않는다. 등록을 마치고 상세에서 뒤로 가면
            // 이미 제출한 등록 화면이 아니라 그 앞 화면으로 돌아가야 한다.
            if (showingKey != null && !goingBack && !POST_FORM.equals(showingKey)) {
                history.push(showingKey);       // goBack() 에서 쓴다
            }
        }
        showing = next;
        showingKey = key;
        topBar.setVisible(next.showsTopBar());
        topBar.refresh(next.title());
        cards.show(content, key);
        if (CHAT.equals(key)) {
            notifier.markSeen();    // 채팅 화면에 들어오면 새 메시지 표시를 지운다
        }
        next.onShow();
        content.revalidate();
        content.repaint();
    }

    /** 지금 채팅 화면을 보고 있는지(알림 판단에 쓴다). */
    boolean isChatShowing() {
        return CHAT.equals(showingKey);
    }

    /** 로그인이 필요한 화면으로 가기 전 검사(R-03, UC-01 E3). */
    private boolean requireLogin() {
        if (Session.isLoggedIn()) {
            return true;
        }
        losthub.ui.common.Popups.sessionExpired(this);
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
        // 상세 화면은 글마다 새로 만든다(이전 글 내용이 남지 않도록).
        // 팀원(강다언)의 상세 패널을 쓴다 — 작성자용 수정·완료·삭제까지 들어 있다
        // (Figma 4·9·10·11번 / R-21~R-24, R-27).
        swap(DETAIL, PanelScreen.postDetail(this, postId));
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
        // 로그인한 뒤에 만들어야 목록을 불러올 수 있다(R-03).
        if (requireLogin()) {
            swap(MY_PAGE, PanelScreen.myPage(this));
        }
    }

    @Override
    public void showPostForm(PostType type) {
        if (requireLogin()) {
            swap(POST_FORM, PanelScreen.postForm(this, type));
        }
    }

    @Override
    public void showPostEdit(losthub.model.Post post) {
        // 수정도 팀원의 등록 화면을 그대로 쓴다(fe2 PostFormPanel).
        if (requireLogin()) {
            swap(POST_FORM, PanelScreen.postEdit(this, post));
        }
    }

    // --- fe2 Navigator 에만 있는 메서드 -------------------------------

    @Override
    public void goHome() {
        showMain();
    }

    @Override
    public void openChatForPost(long postId) {
        if (!requireLogin()) {
            return;
        }
        Async.run(
                () -> Api.get().openChat(postId),
                this::openChatRoom,
                error -> handleApiError(this, error));
    }

    /** 같은 자리에 화면을 새로 끼운다(등록·수정·상세처럼 값이 바뀌는 화면). */
    private void swap(String key, Screen screen) {
        Screen previous = screens.remove(key);
        if (previous != null) {
            content.remove(previous.component());
        }
        register(key, screen);
        show(key);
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

    @Override
    public void logout() {
        Api.get().logout();          // 서버 세션 무효화(목업에서는 소켓 정리)
        Session.clear();             // 클라이언트 세션 ID 삭제(UC-01 S2)
        showLogin();
    }

    @Override
    public void handleApiError(Component owner, ApiException error) {
        Component parent = owner == null ? this : owner;
        if (error.isUnauthorized()) {       // 팝업 ⑩
            Session.clear();
            losthub.ui.common.Popups.sessionExpired(parent);
            showLogin();
            return;
        }
        if ("POST_NOT_FOUND".equals(error.code()) || "POST_DELETED".equals(error.code())) {
            losthub.ui.common.Popups.postNotFound(parent);      // 팝업 ⑪
            return;
        }
        if (error.isNetworkFailure()) {     // 팝업 ⑨
            losthub.ui.common.Popups.serverUnreachable(parent);
            return;
        }
        losthub.ui.common.Popup.show(parent, losthub.ui.common.Popup.Spec.info(
                "문제가 생겼어요", error.getMessage()));
    }
}
