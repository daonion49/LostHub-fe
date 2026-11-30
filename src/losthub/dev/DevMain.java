package losthub.dev;

import losthub.api.Api;
import losthub.api.Session;
import losthub.model.Post;
import losthub.model.PostType;
import losthub.ui.Navigator;
import losthub.ui.common.Popup;
import losthub.ui.common.Popups;
import losthub.ui.common.RoundedButton;
import losthub.ui.common.Theme;
import losthub.ui.my.MyPagePanel;
import losthub.ui.post.PostDetailPanel;
import losthub.ui.post.PostFormPanel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Supplier;

/**
 * 담당 2 화면을 혼자서 돌려 보는 "임시 틀". (담당 1의 MainFrame이 완성되면 이 파일은 필요 없음)
 * 위쪽에 간단한 상단 바, 가운데에 현재 화면, "목록으로"는 이전 화면 되돌아가기로 동작함.
 *
 * 실행:  ./run.sh   (또는 run.bat)
 */
public class DevMain implements Navigator {

    private final JFrame frame = new JFrame("LostHub (담당 2 화면 개발용)");
    private final JPanel body = new JPanel(new BorderLayout());
    private final Deque<Supplier<JComponent>> back = new ArrayDeque<>();
    private Supplier<JComponent> current;

    public static void main(String[] args) {
        Theme.install();
        SwingUtilities.invokeLater(() -> new DevMain().start());
    }

    private void start() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        frame.add(topBar(), BorderLayout.NORTH);
        body.setBackground(Theme.BG);
        frame.add(body, BorderLayout.CENTER);
        frame.setSize(1280, 800);
        frame.setLocationRelativeTo(null);
        goHome();
        frame.setVisible(true);
    }

    // ---------------- Navigator ----------------

    private void go(Supplier<JComponent> screen, boolean remember) {
        if (remember && current != null) {
            back.push(current);
        }
        current = screen;
        show(screen.get());
    }

    private void show(JComponent c) {
        body.removeAll();
        body.add(c, BorderLayout.CENTER);
        body.revalidate();
        body.repaint();
    }

    @Override
    public void goHome() {
        back.clear();
        current = null;
        go(this::homeStub, false);
    }

    @Override
    public void goBack() {
        if (back.isEmpty()) {
            goHome();
            return;
        }
        current = back.pop();
        show(current.get()); // 이전 화면을 새로 만들어서 최신 내용으로 보여줌
    }

    @Override
    public void showLogin() {
        Popup.show(frame, Popup.Spec.info("(담당 1) 로그인 화면", "여기서 로그인 화면으로 넘어가야 해요."));
    }

    @Override
    public void logout() {
        Popup.show(frame, Popup.Spec.info("(담당 1) 로그아웃", "세션을 지우고 로그인 화면으로 가야 해요."));
    }

    @Override
    public void showPostDetail(long postId) {
        go(() -> new PostDetailPanel(this, postId), true);
    }

    @Override
    public void showPostForm(PostType type) {
        go(() -> new PostFormPanel(this, type), true);
    }

    @Override
    public void showPostEdit(Post post) {
        go(() -> new PostFormPanel(this, post), true);
    }

    @Override
    public void showMyPage() {
        go(() -> new MyPagePanel(this), true);
    }

    @Override
    public void openChatForPost(long postId) {
        Popup.show(frame, Popup.Spec.info("(담당 1) 채팅 화면", "글 번호 " + postId + "의 채팅방으로 들어가야 해요."));
    }

    // ---------------- 임시 화면들 ----------------

    private JComponent topBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.GREEN);
        bar.setPreferredSize(new Dimension(10, 64));
        JLabel logo = new JLabel(Theme.APP_NAME);
        logo.setFont(Theme.bold(22));
        logo.setForeground(Theme.BG);
        logo.setBorder(BorderFactory.createEmptyBorder(0, 40, 0, 0));
        bar.add(logo, BorderLayout.WEST);

        JPanel menu = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 16));
        menu.setOpaque(false);
        menu.add(navLabel("홈", e -> goHome()));
        menu.add(navLabel("채팅", e -> openChatForPost(0)));
        menu.add(navLabel("MY", e -> showMyPage()));
        JLabel who = new JLabel(Session.userName() + " 님");
        who.setFont(Theme.regular(13));
        who.setForeground(Theme.SAND);
        menu.add(who);
        bar.add(menu, BorderLayout.EAST);
        return bar;
    }

    private JComponent navLabel(String text, java.awt.event.ActionListener l) {
        RoundedButton b = new RoundedButton(text, RoundedButton.Style.OUTLINE, 14).radius(18).size(64, 34);
        b.addActionListener(l);
        return b;
    }

    /** 담당 1의 메인 화면이 올 자리. 담당 2 화면으로 들어가는 길을 임시로 열어 둠. */
    private JComponent homeStub() {
        JPanel p = new JPanel();
        p.setBackground(Theme.BG);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(40, 40, 40, 40));
        p.add(title("담당 2 화면 바로가기 (임시 홈)"));
        p.add(Box.createVerticalStrut(16));
        p.add(row(
                btn("습득물 등록", () -> showPostForm(PostType.FOUND)),
                btn("분실물 등록", () -> showPostForm(PostType.LOST)),
                btn("MY 페이지", this::showMyPage)));
        p.add(Box.createVerticalStrut(12));
        p.add(row(
                btn("남의 글 상세 (4)", () -> showPostDetail(1)),
                btn("내 글 상세 (9)", () -> showPostDetail(2)),
                btn("완료된 글 상세 (11)", () -> showPostDetail(5))));
        p.add(Box.createVerticalStrut(24));
        p.add(title("팝업 확인"));
        p.add(Box.createVerticalStrut(12));
        p.add(row(
                btn("완료 처리 확인", () -> Popups.confirmComplete(frame)),
                btn("삭제 확인", () -> Popups.confirmDelete(frame)),
                btn("물품명 누락", () -> Popups.titleMissing(frame)),
                btn("사진 제한", () -> Popups.photoLimit(frame)),
                btn("서버 연결 실패", () -> Popups.serverUnreachable(frame))));
        p.add(Box.createVerticalStrut(24));
        p.add(title("서버 실패 흉내 (다음 한 번만 실패)"));
        p.add(Box.createVerticalStrut(12));
        p.add(row(
                btn("연결 실패", () -> fail(losthub.api.ApiException.Kind.NETWORK)),
                btn("로그인 만료", () -> fail(losthub.api.ApiException.Kind.SESSION_EXPIRED)),
                btn("글 없음", () -> fail(losthub.api.ApiException.Kind.NOT_FOUND))));
        return p;
    }

    private void fail(losthub.api.ApiException.Kind kind) {
        if (Api.get() instanceof losthub.api.FakeApiClient) {
            ((losthub.api.FakeApiClient) Api.get()).failNext(kind);
            Popup.show(frame, Popup.Spec.info("준비됐어요", "이제 상세·등록·MY 중 아무 화면이나 열면 한 번 실패해요."));
        }
    }

    private static JLabel title(String t) {
        JLabel l = new JLabel(t);
        l.setFont(Theme.bold(18));
        l.setForeground(Theme.INK);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private static JPanel row(JComponent... items) {
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        r.setOpaque(false);
        r.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (JComponent c : items) {
            r.add(c);
        }
        r.setMaximumSize(new Dimension(Short.MAX_VALUE, 50));
        return r;
    }

    private static JComponent btn(String text, Runnable action) {
        RoundedButton b = new RoundedButton(text, RoundedButton.Style.OUTLINE, 14).radius(12).size(150, 44);
        b.addActionListener(e -> action.run());
        return b;
    }
}
