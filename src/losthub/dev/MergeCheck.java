package losthub.dev;

import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import losthub.core.Api;
import losthub.core.Session;
import losthub.model.PostType;
import losthub.ui.AppFrame;
import losthub.ui.Theme;

/**
 * 합친 앱을 목업 모드로 띄워 fe1 화면 → fe2 화면 이동을 차례로 확인하고 PNG 로 저장한다.
 * 사용: java -cp out losthub.dev.MergeCheck shots
 */
public final class MergeCheck {

    private static AppFrame frame;
    private static File dir;

    public static void main(String[] args) throws Exception {
        dir = new File(args.length > 0 ? args[0] : "shots");
        dir.mkdirs();
        System.setProperty("losthub.mock", "true");
        Theme.install();
        losthub.api.Api.use(new losthub.api.CoreBridgeApiClient());

        SwingUtilities.invokeAndWait(() -> frame = new AppFrame());
        SwingUtilities.invokeAndWait(() -> frame.setVisible(true));
        Thread.sleep(500);

        Session.set(Api.get().login("siheun", "password1"));
        step("main", () -> frame.showMain(), 1200);
        step("detail_other", () -> frame.showPostDetail(2), 1500);
        step("detail_mine", () -> frame.showPostDetail(1), 1500);
        step("my_page", () -> frame.showMyPage(), 1500);
        step("form_found", () -> frame.showPostForm(PostType.FOUND), 800);
        step("form_lost", () -> frame.showPostForm(PostType.LOST), 800);
        step("edit", () -> {
            try {
                frame.showPostEdit(Api.get().getPost(1));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }, 1200);
        System.out.println("DONE");
        System.exit(0);
    }

    private static void step(String name, Runnable action, int waitMs) throws Exception {
        SwingUtilities.invokeAndWait(action);
        Thread.sleep(waitMs);
        SwingUtilities.invokeAndWait(() -> shot(name));
        System.out.println("shot " + name);
    }

    private static void shot(String name) {
        Component c = frame.getContentPane();
        BufferedImage img = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        c.paint(g);
        g.dispose();
        try {
            ImageIO.write(img, "png", new File(dir, name + ".png"));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
