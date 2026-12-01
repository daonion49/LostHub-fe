package losthub.dev;

/*
 * 팀원(강다언)의 fe2 점검 도구. 합치면서 이름만 바꿨다
 * (fe1 에도 같은 이름의 ShotTool 가 있어서).
 */

import losthub.api.Api;
import losthub.api.Session;
import losthub.model.Post;
import losthub.model.PostType;
import losthub.ui.Navigator;
import losthub.ui.common.Async;
import losthub.ui.common.Popup;
import losthub.ui.common.Popups;
import losthub.ui.common.Theme;
import losthub.ui.my.MyPagePanel;
import losthub.ui.post.PostDetailPanel;
import losthub.ui.post.PostFormPanel;

import javax.imageio.ImageIO;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.image.BufferedImage;
import java.io.File;

/** 개발 확인용: 화면을 PNG로 저장해서 Figma 캡처와 나란히 비교함. (화면 없이 Xvfb에서 실행) */
public class PostShotTool {

    public static void main(String[] args) throws Exception {
        String outDir = args.length > 0 ? args[0] : "shots";
        new File(outDir).mkdirs();
        Theme.install();
        Async.synchronous = true;
        SwingUtilities.invokeAndWait(() -> {
            try {
                run(outDir);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        System.exit(0);
    }

    static final Navigator NAV = new Navigator() {
        public void goHome() { }
        public void goBack() { }
        public void showLogin() { }
        public void logout() { }
        public void showPostDetail(long id) { }
        public void showPostForm(PostType t) { }
        public void showPostEdit(Post p) { }
        public void showMyPage() { }
        public void openChatForPost(long id) { }
    };

    static void run(String dir) throws Exception {
        shot(dir, "s04_detail_other", 1280, 800, new PostDetailPanel(NAV, 1L));
        shot(dir, "s09_detail_mine", 1280, 800, new PostDetailPanel(NAV, 2L));
        shot(dir, "s11_detail_done", 1280, 800, new PostDetailPanel(NAV, 5L));
        shot(dir, "s05_form_found", 1280, 966, new PostFormPanel(NAV, PostType.FOUND));
        shot(dir, "s06_form_lost", 1280, 966, new PostFormPanel(NAV, PostType.LOST));
        shot(dir, "s08_my", 1280, 800, new MyPagePanel(NAV));
        // 10: 완료 확인 창 (상세 위에 어두운 막 + 카드)
        BufferedImage base = render(new PostDetailPanel(NAV, 2L), 1280, 800);
        overlay(dir, "s10_confirm", base, Popups.confirmComplete());
        // 15: 팝업 11종 모음
        gallery(dir, "s15_popups");
        // 수정 화면 (내 글 2번)
        shot(dir, "s_edit_mine", 1280, 966, new PostFormPanel(NAV, Api.get().getPost(2L)));
    }

    static BufferedImage render(JComponent c, int w, int h) {
        JFrame f = new JFrame();
        JPanel top = new JPanel();
        top.setBackground(Theme.GREEN);
        top.setPreferredSize(new Dimension(10, 64));
        JLabel logo = new JLabel("LostHub");
        logo.setFont(Theme.bold(22));
        logo.setForeground(Theme.BG);
        top.setLayout(new BorderLayout());
        logo.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 40, 0, 0));
        top.add(logo, BorderLayout.WEST);
        f.setLayout(new BorderLayout());
        f.add(top, BorderLayout.NORTH);
        f.add(c, BorderLayout.CENTER);
        f.setUndecorated(true);
        f.setSize(w, h);
        f.setVisible(true);
        f.validate();
        // 글자 줄바꿈 재계산(폭 이벤트)을 한 번 더 반영
        f.setSize(w + 1, h);
        f.setSize(w, h);
        f.validate();
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        f.getContentPane().paint(g);
        g.dispose();
        f.dispose();
        return img;
    }

    static void shot(String dir, String name, int w, int h, JComponent c) throws Exception {
        ImageIO.write(render(c, w, h), "png", new File(dir, name + ".png"));
    }

    static void overlay(String dir, String name, BufferedImage base, Popup.Spec spec) throws Exception {
        Graphics2D g = base.createGraphics();
        g.setColor(new Color(0, 0, 0, 115));
        g.fillRect(0, 0, base.getWidth(), base.getHeight());
        JComponent card = Popup.buildCard(spec, i -> { });
        JFrame f = new JFrame();
        f.setUndecorated(true);
        f.add(card);
        f.pack();
        f.setVisible(true);
        f.validate();
        BufferedImage cardImg = new BufferedImage(card.getWidth(), card.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D cg = cardImg.createGraphics();
        card.paint(cg);
        cg.dispose();
        f.dispose();
        g.drawImage(cardImg, (base.getWidth() - cardImg.getWidth()) / 2, (base.getHeight() - cardImg.getHeight()) / 2, null);
        g.dispose();
        ImageIO.write(base, "png", new File(dir, name + ".png"));
    }

    static void gallery(String dir, String name) throws Exception {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Theme.BG);
        GridBagConstraints gc = new GridBagConstraints();
        gc.anchor = GridBagConstraints.NORTHWEST;
        gc.insets = new java.awt.Insets(10, 10, 10, 10);
        int i = 0;
        for (Popup.Spec s : Popups.all()) {
            gc.gridx = i % 3;
            gc.gridy = i / 3;
            p.add(Popup.buildCard(s, k -> { }), gc);
            i++;
        }
        shot(dir, name, 1660, 1200, p);
    }
}
