package losthub.api;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;

import javax.imageio.ImageIO;

import losthub.model.Post;
import losthub.model.PostForm;

/**
 * fe2 화면이 부르는 {@link ApiClient} 를 fe1 의 {@code core.Api} 로 이어 주는 다리.
 *
 * <p>fe2 화면은 이 클래스만 보고, 실제로는 fe1 의 목업/HTTP 구현이 답함.
 * 예외 종류(fe1 상태 코드)를 fe2 팝업 종류(NETWORK·SESSION_EXPIRED·NOT_FOUND)로 바꿔 줌.
 * 합친 뒤 fe2 쪽 api 패키지를 정리하면 이 클래스도 함께 없앨 수 있음.
 */
public final class CoreBridgeApiClient implements ApiClient {

    private losthub.core.ApiClient core() {
        return losthub.core.Api.get();
    }

    @Override
    public Post getPost(long postId) throws ApiException {
        try {
            return core().getPost(postId);
        } catch (losthub.core.ApiException e) {
            throw convert(e);
        }
    }

    @Override
    public Post createPost(PostForm form) throws ApiException {
        try {
            return core().createPost(form);
        } catch (losthub.core.ApiException e) {
            throw convert(e);
        }
    }

    @Override
    public Post updatePost(long postId, PostForm form) throws ApiException {
        try {
            return core().updatePost(postId, form);
        } catch (losthub.core.ApiException e) {
            throw convert(e);
        }
    }

    @Override
    public void completePost(long postId) throws ApiException {
        try {
            core().completePost(postId);
        } catch (losthub.core.ApiException e) {
            throw convert(e);
        }
    }

    @Override
    public void deletePost(long postId) throws ApiException {
        try {
            core().deletePost(postId);
        } catch (losthub.core.ApiException e) {
            throw convert(e);
        }
    }

    @Override
    public List<Post> getMyPosts() throws ApiException {
        try {
            return core().getMyPosts();
        } catch (losthub.core.ApiException e) {
            throw convert(e);
        }
    }

    @Override
    public List<Post> getContactedPosts() throws ApiException {
        try {
            return core().getContactedPosts();
        } catch (losthub.core.ApiException e) {
            throw convert(e);
        }
    }

    @Override
    public BufferedImage fetchImage(String url) throws ApiException {
        try {
            byte[] bytes = core().fetchImage(url);
            if (bytes == null || bytes.length == 0) {
                return null;
            }
            return ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (losthub.core.ApiException e) {
            throw convert(e);
        } catch (IOException e) {
            return null;                    // 사진을 못 읽으면 화면이 기본 그림을 씀
        }
    }

    /** fe1 예외를 fe2 팝업 종류로 바꿈. */
    private static ApiException convert(losthub.core.ApiException e) {
        String msg = e.getMessage();
        if (e.isUnauthorized()) {
            losthub.core.Session.clear();   // 만료된 세션은 지우고 로그인 화면으로 보냄
            return new ApiException(ApiException.Kind.SESSION_EXPIRED, msg);
        }
        if (e.isNetworkFailure()) {
            return new ApiException(ApiException.Kind.NETWORK, msg);
        }
        if (e.statusCode() == 404) {
            return new ApiException(ApiException.Kind.NOT_FOUND, msg);
        }
        if (e.statusCode() == 400) {
            return new ApiException(ApiException.Kind.INVALID, msg);
        }
        return new ApiException(ApiException.Kind.SERVER, msg);
    }
}
