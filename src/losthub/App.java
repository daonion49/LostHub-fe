package losthub;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import losthub.core.Api;
import losthub.ui.AppFrame;
import losthub.ui.Theme;

/**
 * 프로그램 시작점.
 *
 * <p>실행 설정
 * <pre>
 *   java -cp out losthub.App                                   # 목업 모드(서버 없이 화면 확인)
 *   java -Dlosthub.server=https://주소 -cp out losthub.App      # 실제 서버에 접속
 * </pre>
 */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        applyLookAndFeel();
        Theme.install();

        // 팀원(강다언) 화면도 같은 서버 모듈을 보도록 다리를 끼운다.
        losthub.api.Api.use(new losthub.api.ApiBridge());

        String build = buildStamp();
        System.out.println("[LostHub] 빌드: " + build);
        System.out.println("[LostHub] 접속 대상: " + Api.get().describeTarget());

        SwingUtilities.invokeLater(() -> {
            AppFrame frame = new AppFrame();
            // 어느 빌드를 돌리고 있는지 제목에 적어 둔다 — 옛 jar 를 실행해 놓고
            // 고친 게 왜 반영 안 되냐고 헤매는 일을 막는다.
            frame.setTitle(frame.getTitle() + "   [" + build + "]");
            frame.setVisible(true);
        });
    }

    /** jar 에 찍어 둔 빌드 시각. out 폴더에서 바로 돌리면 '개발 빌드'. */
    private static String buildStamp() {
        try (java.io.InputStream in = App.class.getResourceAsStream("/META-INF/MANIFEST.MF")) {
            if (in != null) {
                String v = new java.util.jar.Manifest(in).getMainAttributes().getValue("Build-Time");
                if (v != null && !v.isBlank()) {
                    return v;
                }
            }
        } catch (Exception ignored) {
            // 읽지 못하면 그냥 개발 빌드로 본다.
        }
        return "개발 빌드";
    }

    private static void applyLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // 기본 모양으로 그대로 진행한다.
        }
    }
}
