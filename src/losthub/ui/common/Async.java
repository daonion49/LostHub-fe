package losthub.ui.common;

import losthub.api.ApiException;

import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.util.function.Consumer;

/**
 * 서버 통신을 "화면이 멈추지 않게" 뒤에서 처리해 주는 도우미.
 * 사용법:  Async.run(() -> Api.get().getPost(id), post -> 화면에 그리기, e -> 오류 처리);
 * onOk / onFail은 항상 화면 담당 스레드(EDT)에서 실행돼서 안심하고 화면을 고칠 수 있음.
 */
public final class Async {

    private Async() { }

    /** 화면 캡처 같은 테스트에서 결과를 바로 받기 위한 스위치 (평소에는 false). */
    public static boolean synchronous = false;

    public static <T> void run(ApiCall<T> call, Consumer<T> onOk, Consumer<ApiException> onFail) {
        if (synchronous) {
            try {
                onOk.accept(call.call());
            } catch (ApiException e) {
                onFail.accept(e);
            }
            return;
        }
        new SwingWorker<T, Void>() {
            private ApiException error;

            @Override
            protected T doInBackground() {
                try {
                    return call.call();
                } catch (ApiException e) {
                    error = e;
                    return null;
                } catch (RuntimeException e) {
                    error = new ApiException(ApiException.Kind.SERVER, String.valueOf(e.getMessage()));
                    return null;
                }
            }

            @Override
            protected void done() {
                if (error != null) {
                    onFail.accept(error);
                    return;
                }
                try {
                    onOk.accept(get());
                } catch (Exception e) {
                    onFail.accept(new ApiException(ApiException.Kind.SERVER, String.valueOf(e.getMessage())));
                }
            }
        }.execute();
    }

    /** EDT에서 실행되도록 보장. */
    public static void ui(Runnable r) {
        if (SwingUtilities.isEventDispatchThread()) {
            r.run();
        } else {
            SwingUtilities.invokeLater(r);
        }
    }
}
