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
import losthub.core.AuthRules;
import losthub.ui.Async;
import losthub.ui.Dialogs;
import losthub.ui.Nav;
import losthub.ui.Screen;
import losthub.ui.Theme;
import losthub.ui.comp.FlatButton;
import losthub.ui.comp.HintPasswordField;
import losthub.ui.comp.HintTextField;

/**
 * 회원가입 화면. 보고서 25쪽 시안 / UC-01 S1.
 *
 * <p>아이디 4~20자(영문·숫자·밑줄), 비밀번호 공백 없는 8~20자 규칙을 안내하고 미리 검사한다(R-01).
 * 중복 아이디는 서버가 판단하고 안내창으로 알린다(팝업 ②③).
 */
public final class SignUpScreen implements Screen {

    private final Nav nav;
    private final JPanel root = new JPanel(new GridBagLayout());

    private final HintTextField username = new HintTextField("영문·숫자·밑줄 4~20자", 18);
    private final HintPasswordField password = new HintPasswordField("공백 없는 8~20자", 18);
    private final HintPasswordField confirm = new HintPasswordField("비밀번호 다시 입력", 18);
    private final FlatButton submit = FlatButton.primary("가입하기");
    private final JLabel message = Theme.label(" ", Theme.SMALL, Theme.DANGER);

    public SignUpScreen(Nav nav) {
        this.nav = nav;
        root.setBackground(Theme.BG);

        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.gridy = 0;
        root.add(card(), gc);

        username.addActionListener(e -> password.requestFocusInWindow());
        password.addActionListener(e -> confirm.requestFocusInWindow());
        confirm.addActionListener(e -> attemptSignUp());
        submit.addActionListener(e -> attemptSignUp());
    }

    private JComponent card() {
        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        Theme.asCard(box, 32);

        username.withHeight(42);
        password.withHeight(42);
        confirm.withHeight(42);
        submit.withHeight(44);
        submit.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        FlatButton back = FlatButton.ghost("로그인으로");
        back.addActionListener(e -> nav.showLogin());

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(Theme.sub("이미 계정이 있으신가요?"), BorderLayout.WEST);
        bottom.add(back, BorderLayout.EAST);
        bottom.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JLabel title = Theme.title("회원가입");
        JLabel rule1 = Theme.label(AuthRules.ID_HINT, Theme.TINY, Theme.TEXT_FAINT);
        JLabel rule2 = Theme.label(AuthRules.PW_HINT, Theme.TINY, Theme.TEXT_FAINT);

        Theme.alignLeft(title, username, password, confirm, submit, message, bottom, rule1, rule2);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        box.add(title);
        box.add(Box.createVerticalStrut(6));
        box.add(rule1);
        box.add(rule2);
        box.add(Box.createVerticalStrut(22));
        box.add(Theme.label("아이디", Theme.SMALL, Theme.TEXT_SUB));
        box.add(Box.createVerticalStrut(5));
        box.add(username);
        box.add(Box.createVerticalStrut(12));
        box.add(Theme.label("비밀번호", Theme.SMALL, Theme.TEXT_SUB));
        box.add(Box.createVerticalStrut(5));
        box.add(password);
        box.add(Box.createVerticalStrut(12));
        box.add(Theme.label("비밀번호 확인", Theme.SMALL, Theme.TEXT_SUB));
        box.add(Box.createVerticalStrut(5));
        box.add(confirm);
        box.add(Box.createVerticalStrut(10));
        box.add(message);
        box.add(Box.createVerticalStrut(8));
        box.add(submit);
        box.add(Box.createVerticalStrut(14));
        box.add(bottom);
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
        return false;
    }

    @Override
    public void onShow() {
        username.setText("");
        password.setText("");
        confirm.setText("");
        message.setText(" ");
        setBusy(false);
        username.requestFocusInWindow();
    }

    private void attemptSignUp() {
        String id = username.value();
        String pw = password.value();
        String pw2 = confirm.value();

        String error = AuthRules.checkUsername(id);
        if (error == null) {
            error = AuthRules.checkPassword(pw);
        }
        if (error == null) {
            error = AuthRules.checkPasswordConfirm(pw, pw2);
        }
        if (error != null) {
            message.setText(error);
            return;
        }

        message.setText(" ");
        setBusy(true);
        Async.runVoid(
                () -> Api.get().signUp(id, pw),
                () -> {
                    setBusy(false);
                    Dialogs.info(root, "가입이 완료되었습니다. 로그인해 주세요.");
                    nav.showLogin();
                },
                failure -> {
                    setBusy(false);
                    message.setText(failure.getMessage());
                });
    }

    private void setBusy(boolean busy) {
        submit.setEnabled(!busy);
        submit.setText(busy ? "가입 중…" : "가입하기");
        username.setEnabled(!busy);
        password.setEnabled(!busy);
        confirm.setEnabled(!busy);
    }
}
