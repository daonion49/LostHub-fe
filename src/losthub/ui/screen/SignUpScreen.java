package losthub.ui.screen;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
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
import losthub.ui.comp.Avatar;
import losthub.ui.comp.FlatButton;
import losthub.ui.comp.HintPasswordField;
import losthub.ui.comp.HintTextField;

/**
 * 회원가입 화면. Figma '1 회원가입' 시안 / UC-01 S1. 로그인 화면과 같은 카드 모양을 쓴다.
 *
 * <p>아이디 4~20자(영문·숫자·밑줄), 비밀번호 공백 없는 8~20자 규칙을 안내하고 미리 검사한다(R-01).
 * 중복 아이디는 서버가 판단하고 안내창으로 알린다(팝업 ②③).
 */
public final class SignUpScreen implements Screen {

    private final Nav nav;
    private final JPanel root = new JPanel(new GridBagLayout());

    private final HintTextField username = new HintTextField("영문·숫자·밑줄 4~20자", 18);
    private final HintPasswordField password = new HintPasswordField("공백 없는 8~20자", 18);
    private final HintPasswordField confirm = new HintPasswordField("비밀번호를 다시 입력하세요", 18);
    private final FlatButton submit = FlatButton.primary("가입하기");
    private final JLabel message = Theme.label(" ", Theme.SMALL, Theme.DANGER);

    public SignUpScreen(Nav nav) {
        this.nav = nav;
        root.setBackground(Theme.BG);
        root.add(card(), new GridBagConstraints());

        username.addActionListener(e -> password.requestFocusInWindow());
        password.addActionListener(e -> confirm.requestFocusInWindow());
        confirm.addActionListener(e -> attemptSignUp());
        submit.addActionListener(e -> attemptSignUp());
    }

    private JComponent card() {
        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        Theme.asCard(box, 30);

        Avatar logo = Avatar.logo(52);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = Theme.label("회원가입", Theme.TITLE.deriveFont(24f), Theme.PRIMARY);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel tagline = Theme.label("LostHub 를 쓰려면 먼저 가입해 주세요", Theme.SMALL, Theme.TEXT_SUB);
        tagline.setAlignmentX(Component.CENTER_ALIGNMENT);

        username.withHeight(42);
        password.withHeight(42);
        confirm.withHeight(42);
        submit.withHeight(44);
        submit.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        submit.setAlignmentX(Component.CENTER_ALIGNMENT);
        message.setAlignmentX(Component.CENTER_ALIGNMENT);

        box.add(logo);
        box.add(Box.createVerticalStrut(12));
        box.add(title);
        box.add(Box.createVerticalStrut(6));
        box.add(tagline);
        box.add(Box.createVerticalStrut(22));
        box.add(field("아이디", username, AuthRules.ID_HINT));
        box.add(Box.createVerticalStrut(12));
        box.add(field("비밀번호", password, AuthRules.PW_HINT));
        box.add(Box.createVerticalStrut(12));
        box.add(field("비밀번호 확인", confirm, null));
        box.add(Box.createVerticalStrut(10));
        box.add(message);
        box.add(Box.createVerticalStrut(8));
        box.add(submit);
        box.add(Box.createVerticalStrut(14));
        box.add(loginLine());

        Dimension pref = box.getPreferredSize();
        box.setPreferredSize(new Dimension(Math.max(360, pref.width), pref.height));
        return box;
    }

    /** 라벨 + 입력칸 + (있으면) 규칙 안내 한 묶음. */
    private static JComponent field(String name, JComponent input, String rule) {
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JLabel label = Theme.label(name, Theme.font(Font.BOLD, 12), Theme.TEXT);
        Theme.alignLeft(label, input);
        box.add(label);
        box.add(Box.createVerticalStrut(6));
        box.add(input);
        if (rule != null) {
            JLabel hint = Theme.label(rule, Theme.TINY, Theme.TEXT_FAINT);
            hint.setAlignmentX(Component.LEFT_ALIGNMENT);
            box.add(Box.createVerticalStrut(4));
            box.add(hint);
        }
        box.setAlignmentX(Component.CENTER_ALIGNMENT);
        return box;
    }

    private JComponent loginLine() {
        JPanel row = new JPanel();
        row.setOpaque(false);
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));

        FlatButton go = FlatButton.ghost("로그인");
        go.setBorder(Theme.pad(0, 6, 0, 0));
        go.addActionListener(e -> nav.showLogin());

        row.add(Box.createHorizontalGlue());
        row.add(Theme.label("이미 계정이 있나요?", Theme.SMALL, Theme.TEXT_SUB));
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
            losthub.ui.common.Popups.signupFormat(root);        // 팝업 ③
            return;
        }

        message.setText(" ");
        setBusy(true);
        Async.runVoid(
                () -> Api.get().signUp(id, pw),
                () -> {
                    setBusy(false);
                    losthub.ui.common.Popup.show(root, losthub.ui.common.Popup.Spec.info(
                            "가입이 끝났어요", "이제 로그인해 주세요."));
                    nav.showLogin();
                },
                failure -> {
                    setBusy(false);
                    if ("DUPLICATE_USERNAME".equals(failure.code())) {
                        losthub.ui.common.Popups.idDuplicate(root);     // 팝업 ②
                    } else {
                        losthub.ui.common.Popups.signupFormat(root);    // 팝업 ③
                    }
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
