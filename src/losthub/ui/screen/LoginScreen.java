package losthub.ui.screen;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import losthub.core.Api;
import losthub.core.MockApiClient;
import losthub.core.Session;
import losthub.ui.Async;
import losthub.ui.Nav;
import losthub.ui.Screen;
import losthub.ui.Theme;
import losthub.ui.comp.Avatar;
import losthub.ui.comp.FlatButton;
import losthub.ui.comp.HintPasswordField;
import losthub.ui.comp.HintTextField;

/**
 * 로그인 화면. Figma '1 로그인' 시안 / UC-01 기본 경로.
 *
 * <p>가운데 흰 카드 안에 녹색 로고 원, 제목, 부제, 라벨이 붙은 입력칸 두 개,
 * 노란 로그인 버튼, 맨 아래 회원가입 줄을 둔다.
 * 실패하면 안내창을 띄운다(UC-01 E1, 팝업 ①).
 */
public final class LoginScreen implements Screen {

    private final Nav nav;
    private final JPanel root = new JPanel(new GridBagLayout());

    private final HintTextField username = new HintTextField("아이디를 입력하세요", 18);
    private final HintPasswordField password = new HintPasswordField("비밀번호를 입력하세요", 18);
    private final FlatButton loginButton = FlatButton.primary("로그인");
    private final JLabel message = Theme.label(" ", Theme.SMALL, Theme.DANGER);

    public LoginScreen(Nav nav) {
        this.nav = nav;
        root.setBackground(Theme.BG);
        root.add(card(), new GridBagConstraints());

        username.addActionListener(e -> password.requestFocusInWindow());
        password.addActionListener(e -> attemptLogin());
        loginButton.addActionListener(e -> attemptLogin());
    }

    private JComponent card() {
        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        Theme.asCard(box, 30);

        Avatar logo = Avatar.logo(52);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = Theme.label("LostHub", Theme.TITLE.deriveFont(26f), Theme.PRIMARY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel tagline = Theme.label("캠퍼스 분실물, 한 곳에서 찾고 돌려받아요", Theme.SMALL, Theme.TEXT_SUB);
        tagline.setAlignmentX(Component.CENTER_ALIGNMENT);

        username.withHeight(42);
        password.withHeight(42);
        loginButton.withHeight(44);
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        loginButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        message.setAlignmentX(Component.CENTER_ALIGNMENT);

        box.add(logo);
        box.add(Box.createVerticalStrut(12));
        box.add(title);
        box.add(Box.createVerticalStrut(6));
        box.add(tagline);
        box.add(Box.createVerticalStrut(24));
        box.add(field("아이디", username));
        box.add(Box.createVerticalStrut(14));
        box.add(field("비밀번호", password));
        box.add(Box.createVerticalStrut(10));
        box.add(message);
        box.add(Box.createVerticalStrut(8));
        box.add(loginButton);
        box.add(Box.createVerticalStrut(14));
        box.add(signUpLine());

        if (Api.isMockMode()) {
            JLabel hint = Theme.label(MockApiClient.DEMO_HINT, Theme.TINY, Theme.TEXT_FAINT);
            hint.setAlignmentX(Component.CENTER_ALIGNMENT);
            box.add(Box.createVerticalStrut(12));
            box.add(hint);
        }

        Dimension pref = box.getPreferredSize();
        box.setPreferredSize(new Dimension(Math.max(360, pref.width), pref.height));
        return box;
    }

    /** 라벨 + 입력칸 한 묶음. */
    private static JComponent field(String name, JComponent input) {
        JLabel label = Theme.label(name, Theme.font(java.awt.Font.BOLD, 12), Theme.TEXT);
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        Theme.alignLeft(label, input);
        box.add(label);
        box.add(Box.createVerticalStrut(6));
        box.add(input);
        box.setAlignmentX(Component.CENTER_ALIGNMENT);
        return box;
    }

    /** 맨 아래 '아직 계정이 없나요? 회원가입' 한 줄. */
    private JComponent signUpLine() {
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));

        JLabel ask = Theme.label("아직 계정이 없나요?", Theme.SMALL, Theme.TEXT_SUB);
        FlatButton go = FlatButton.ghost("회원가입");
        go.setBorder(Theme.pad(0, 6, 0, 0));
        go.addActionListener(e -> nav.showSignUp());

        row.add(Box.createHorizontalGlue());
        row.add(ask);
        row.add(go);
        row.add(Box.createHorizontalGlue());
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        return row;
    }

    @Override
    public JComponent component() {
        return root;
    }

    @Override
    public boolean showsTopBar() {
        return false;       // 로그인 전에는 상단 바를 띄우지 않는다.
    }

    @Override
    public void onShow() {
        password.setText("");
        message.setText(" ");
        setBusy(false);
        username.requestFocusInWindow();
    }

    private void attemptLogin() {
        String id = username.value();
        String pw = password.value();
        if (id == null || pw.isEmpty()) {
            message.setText("아이디와 비밀번호를 입력해 주세요.");
            return;
        }
        message.setText(" ");
        setBusy(true);
        Async.run(
                () -> Api.get().login(id, pw),
                session -> {
                    Session.set(session);       // 세션 ID 는 메모리에만 둔다
                    // 팀원 화면도 같은 사용자를 보도록 fe2 세션을 맞춘다.
                    losthub.api.Session.set(session.userId(), session.username(), session.sessionId());
                    setBusy(false);
                    password.setText("");
                    nav.showMain();
                },
                error -> {
                    setBusy(false);
                    message.setText(error.getMessage());
                    password.setText("");
                    password.requestFocusInWindow();
                });
    }

    private void setBusy(boolean busy) {
        loginButton.setEnabled(!busy);
        loginButton.setText(busy ? "로그인 중…" : "로그인");
        username.setEnabled(!busy);
        password.setEnabled(!busy);
    }
}
