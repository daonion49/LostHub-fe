package losthub.ui;

import javax.swing.JComponent;

/**
 * fe2 의 JPanel 화면을 fe1 의 {@link Screen} 틀에 끼워 주는 얇은 포장.
 * 상단 바 제목만 정해 줌.
 */
public final class PanelScreen implements Screen {

    private final JComponent panel;
    private final String title;

    public PanelScreen(JComponent panel, String title) {
        this.panel = panel;
        this.title = title;
    }

    @Override
    public JComponent component() {
        return panel;
    }

    @Override
    public String title() {
        return title;
    }
}
