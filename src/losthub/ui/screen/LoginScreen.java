package losthub.ui.screen;

import java.awt.BorderLayout;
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
import losthub.ui.comp.FlatButton;
import losthub.ui.comp.HintPasswordField;
import losthub.ui.comp.HintTextField;

/**
 * 로그인 화면. 보고서 24쪽 시안 / UC-01 기본 경로.
 *
 * <p>성공하면 세션을 메모리에 담고 메인으로 간다. 실패하면 안내창을 띄운다(UC-01 E1, 팝업 ①).
 */
public final class LoginScreen implements Screen {

    private final Nav nav;
    private final JPanel root = new JPanel(new GridBagLayout());

    private final HintTextField username = new HintTextField("아이디", 18);
    private final HintPasswordField password = new HintPasswordField("비밀번호", 18);
    private final FlatButton loginButton = FlatButton.primary("로그인");
    private final JLabel message = Theme.label(" ", Theme.SMALL, Theme.DANGER);

    public LoginScreen(Nav nav) {
        this.nav = nav;
        root.setBackground(Theme.BG);

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = 0;
        root.add(card(), gc);

        username.addActionListener(e -> password.requestFocusInWindow());
        password.addActionListener(e -> attemptLogin());
        loginButton.addActionListener(e -> attemptLogin());
    }

    private JComponent card() {
        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        Theme.asCard(box, 32);

        JLabel logo = Theme.label("LostHub", Theme.TITLE.deriveFont(30f), Theme.PRIMARY);
        JLabel tagline = Theme.sub("캠퍼스 분실물 찾기");

        username.withHeight(42);
        password.withHeight(42);
        loginButton.withHeight(44);
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        FlatButton toSignUp = FlatButton.ghost("회원가입");
        toSignUp.addActionListener(e -> nav.showSignUp());

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(Theme.sub("아직 계정이 없으신가요?"), BorderLayout.WEST);
        bottom.add(toSignUp, BorderLayout.EAST);
        bottom.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        Theme.alignLeft(logo, tagline, username, password, loginButton, message, bottom);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);

        box.add(logo);
        box.add(Box.createVerticalStrut(6));
        box.add(tagline);
        box.add(Box.createVerticalStrut(26));
        box.add(Theme.label("아이디", Theme.SMALL, Theme.TEXT_SUB));
        box.add(Box.createVerticalStrut(5));
        box.add(username);
        box.add(Box.createVerticalStrut(14));
        box.add(Theme.label("비밀번호", Theme.SMALL, Theme.TEXT_SUB));
        box.add(Box.createVerticalStrut(5));
        box.add(password);
        box.add(Box.createVerticalStrut(10));
        box.add(message);
        box.add(Box.createVerticalStrut(10));
        box.add(loginButton);
        box.add(Box.createVerticalStrut(16));
        box.add(bottom);

        if (Api.isMockMode()) {
            JLabel hint = Theme.label(MockApiClient.DEMO_HINT, Theme.TINY, Theme.TEXT_FAINT);
            hint.setAlignmentX(Component.LEFT_ALIGNMENT);
            box.add(Box.createVerticalStrut(14));
            box.add(hint);
        }
        // 내용에 맞춰 높이를 잡고, 너비는 최소 420px 로 둔다.
        Dimension pref = box.getPreferredSize();
        box.setPreferredSize(new Dimension(Math.max(420, pref.width), pref.height));
        return box;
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
