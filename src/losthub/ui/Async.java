package losthub.ui;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import javax.swing.SwingUtilities;

import losthub.core.ApiException;

/**
 * 서버 요청을 화면 스레드(EDT) 밖에서 돌리고 결과만 화면으로 가져온다.
 *
 * <p>Swing 은 화면 갱신을 EDT 에서만 해야 하고, 네트워크 요청을 EDT 에서 하면 창이 멈춘다.
 */
public final class Async {

    private static final ExecutorService POOL = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "losthub-api");
        t.setDaemon(true);
        return t;
    });

    private Async() {
    }

    /**
     * 백그라운드에서 {@code work} 를 돌리고, 성공하면 {@code onSuccess}, 실패하면 {@code onError}
     * 를 EDT 에서 부른다.
     */
    public static <T> void run(Callable<T> work, Consumer<T> onSuccess, Consumer<ApiException> onError) {
        POOL.submit(() -> {
            try {
                T result = work.call();
                SwingUtilities.invokeLater(() -> onSuccess.accept(result));
            } catch (ApiException e) {
                SwingUtilities.invokeLater(() -> onError.accept(e));
            } catch (Exception e) {
                ApiException wrapped = new ApiException("요청을 처리하지 못했습니다: " + e.getMessage(), e);
                SwingUtilities.invokeLater(() -> onError.accept(wrapped));
            }
        });
    }

    /** 결과가 필요 없는 작업. */
    public static void runVoid(ThrowingRunnable work, Runnable onSuccess, Consumer<ApiException> onError) {
        run(() -> {
            work.run();
            return Boolean.TRUE;
        }, ignored -> onSuccess.run(), onError);
    }

    /** 결과도 오류 처리도 필요 없는 작업(예: 로그아웃 통보). */
    public static void fireAndForget(ThrowingRunnable work) {
        POOL.submit(() -> {
            try {
                work.run();
            } catch (Exception ignored) {
                // 실패해도 화면 흐름을 막지 않는다.
            }
        });
    }

    @FunctionalInterface
    public interface ThrowingRunnable {
        void run() throws Exception;
    }
}
