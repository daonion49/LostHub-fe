package losthub.api;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import losthub.model.Post;
import losthub.model.PostForm;

/**
 * 팀원(강다언) 화면이 쓰는 {@link ApiClient} 를 담당 1 쪽 서버 모듈
 * ({@link losthub.core.Api})로 넘겨 주는 다리.
 *
 * <p>합치기 전에는 두 파트가 각자 가짜 서버를 들고 있어서, 메인에서 본 글과
 * MY 페이지에서 본 글이 서로 달랐다. 이 다리를 끼우면 두 파트가 같은 데이터를 본다.
 *
 * <p>{@code App} 이 시작할 때 {@code Api.use(new ApiBridge())} 로 한 번 끼운다.
 */
public final class ApiBridge implements ApiClient {

    private static losthub.core.ApiClient server() {
        return losthub.core.Api.get();
    }

    @Override
    public Post getPost(long postId) throws ApiException {
        try {
            return server().getPost(postId);
        } catch (losthub.core.ApiException e) {
            throw translate(e);
        }
    }

    @Override
    public Post createPost(PostForm form) throws ApiException {
        try {
            return server().createPost(toPost(form), form.newImages);
        } catch (losthub.core.ApiException e) {
            throw translate(e);
        }
    }

    @Override
    public Post updatePost(long postId, PostForm form) throws ApiException {
        try {
            return server().updatePost(postId, toPost(form), form.keptImageUrls, form.newImages);
        } catch (losthub.core.ApiException e) {
            throw translate(e);
        }
    }

    @Override
    public void completePost(long postId) throws ApiException {
        try {
            server().completePost(postId);
        } catch (losthub.core.ApiException e) {
            throw translate(e);
        }
    }

    @Override
    public void deletePost(long postId) throws ApiException {
        try {
            server().deletePost(postId);
        } catch (losthub.core.ApiException e) {
            throw translate(e);
        }
    }

    @Override
    public List<Post> getMyPosts() throws ApiException {
        try {
            return server().getMyPosts();
        } catch (losthub.core.ApiException e) {
            throw translate(e);
        }
    }

    @Override
    public List<Post> getContactedPosts() throws ApiException {
        try {
            return server().getContactedPosts();
        } catch (losthub.core.ApiException e) {
            throw translate(e);
        }
    }

    @Override
    public BufferedImage fetchImage(String url) throws ApiException {
        if (url == null || url.isBlank()) {
            return null;
        }
        try {
            byte[] bytes = server().fetchImage(url);
            return ImageIO.read(new ByteArrayInputStream(bytes));
        } catch (losthub.core.ApiException e) {
            throw translate(e);
        } catch (Exception e) {
            return null;        // 못 읽으면 화면이 기본 그림을 쓴다(UC-03 A4)
        }
    }

    /** 등록·수정 입력을 게시글 한 건으로 옮긴다. */
    private static Post toPost(PostForm form) {
        Post p = new Post();
        p.type = form.type;
        p.title = form.title;
        p.category = form.category;
        p.place = form.place;
        p.eventDate = form.eventDate;
        p.features = form.features;
        p.description = form.description;
        p.imageUrls = new ArrayList<>(form.keptImageUrls);
        return p;
    }

    /** 담당 1 쪽 예외를 팀원 화면이 아는 예외로 바꾼다. 코드와 문구는 그대로 옮긴다. */
    private static ApiException translate(losthub.core.ApiException e) {
        String code = e.code();
        if (e.isUnauthorized()) {
            return new ApiException(ApiException.Kind.SESSION_EXPIRED, e.getMessage());
        }
        if ("POST_NOT_FOUND".equals(code) || "POST_DELETED".equals(code)) {
            return new ApiException(ApiException.Kind.NOT_FOUND, e.getMessage());
        }
        if (e.isNetworkFailure()) {
            return new ApiException(ApiException.Kind.NETWORK, e.getMessage());
        }
        return new ApiException(ApiException.Kind.SERVER, e.getMessage());
    }
}
