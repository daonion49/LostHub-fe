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

        losthub.api.Api.use(new losthub.api.CoreBridgeApiClient());   // fe2 화면 → fe1 서버 창구

        System.out.println("[LostHub] 접속 대상: " + Api.get().describeTarget());

        SwingUtilities.invokeLater(() -> new AppFrame().setVisible(true));
    }

    private static void applyLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // 기본 모양으로 그대로 진행한다.
        }
    }
}
