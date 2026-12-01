package losthub.dev;

import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import losthub.core.Api;
import losthub.core.Session;
import losthub.ui.AppFrame;
import losthub.ui.Theme;

/**
 * 화면을 차례로 띄우면서 PNG 로 저장한다. 보고서에 넣을 화면 캡처와, 바뀐 화면 확인에 쓴다.
 *
 * <pre>
 *   java -cp out losthub.dev.ShotTool shots
 * </pre>
 *
 * <p>목업 모드에서만 의미가 있다. 실행 중 예외가 나면 그대로 출력된다.
 */
public final class ShotTool {

    /** 비동기로 불러오는 목록·대화가 그려질 때까지 기다리는 시간. */
    private static final long WAIT_MS = 1400;

    private ShotTool() {
    }

    public static void main(String[] args) throws Exception {
        File outDir = new File(args.length > 0 ? args[0] : "shots");
        if (!outDir.exists() && !outDir.mkdirs()) {
            System.out.println("폴더를 만들지 못했습니다: " + outDir.getAbsolutePath());
            return;
        }

        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        Theme.install();
        // 앱과 같은 조건으로 찍는다 — 팀원 화면도 같은 서버 모듈을 보게 한다.
        losthub.api.Api.use(new losthub.api.ApiBridge());

        AppFrame[] holder = new AppFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new AppFrame();
            holder[0].setVisible(true);
        });
        AppFrame frame = holder[0];

        shoot(frame, outDir, "01-login");

        SwingUtilities.invokeAndWait(frame::showSignUp);
        shoot(frame, outDir, "02-signup");

        Session.set(Api.get().login("siheun", "password1"));
        SwingUtilities.invokeAndWait(frame::showMain);
        shoot(frame, outDir, "03-main");

        SwingUtilities.invokeAndWait(() -> frame.showSearch("에어팟"));
        shoot(frame, outDir, "04-search-keyword");

        SwingUtilities.invokeAndWait(() -> frame.showSearch(null));
        shoot(frame, outDir, "05-search-all");

        SwingUtilities.invokeAndWait(() -> frame.showPostDetail(1));
        shoot(frame, outDir, "06-detail");

        SwingUtilities.invokeAndWait(frame::showChatList);
        shoot(frame, outDir, "07-chat-list");

        SwingUtilities.invokeAndWait(() -> {
            try {
                frame.openChatRoom(Api.get().getChatRooms().get(0));
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        shoot(frame, outDir, "08-chat-room");

        SwingUtilities.invokeAndWait(frame::showMyPage);
        shoot(frame, outDir, "09-mypage");

        SwingUtilities.invokeAndWait(frame::dispose);
        System.out.println("완료");
        System.exit(0);
    }

    /** 화면이 다 그려질 시간을 준 뒤 창을 그려 저장한다. */
    private static void shoot(AppFrame frame, File dir, String name) throws Exception {
        Thread.sleep(WAIT_MS);
        SwingUtilities.invokeAndWait(() -> {
            BufferedImage img = new BufferedImage(
                    frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_RGB);
            frame.paint(img.getGraphics());
            File file = new File(dir, name + ".png");
            try {
                ImageIO.write(img, "png", file);
                System.out.println("저장: " + file.getPath());
            } catch (Exception e) {
                System.out.println("저장 실패: " + file.getPath() + " — " + e.getMessage());
            }
        });
    }
}
