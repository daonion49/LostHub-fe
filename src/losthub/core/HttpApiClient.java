package losthub.core;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import losthub.model.ChatRoomInfo;
import losthub.model.Message;
import losthub.model.Post;
import losthub.model.PostSearchRequest;

/**
 * 실제 서버와 HTTPS 로 통신하는 {@link ApiClient}. JDK 내장 {@code java.net.http} 만 쓴다.
 *
 * <p>로그인 뒤의 모든 요청에는 세션 ID 를 헤더로 실어 보낸다(보고서 7쪽 인증 공통 규칙).
 */
public final class HttpApiClient implements ApiClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(15);

    private final String baseUrl;
    private final HttpClient http;

    public HttpApiClient(String baseUrl) {
        this.baseUrl = baseUrl;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public String baseUrl() {
        return baseUrl;
    }

    @Override
    public String describeTarget() {
        return baseUrl;
    }

    // ------------------------------------------------------------------
    // F-01 회원 인증
    // ------------------------------------------------------------------

    @Override
    public void signUp(String username, String password) throws ApiException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", AuthRules.normalize(username));
        body.put("password", password);
        send(request(Endpoints.SIGN_UP).POST(json(body)).build());
    }

    @Override
    public Session login(String username, String password) throws ApiException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", AuthRules.normalize(username));
        body.put("password", password);
        String raw = send(request(Endpoints.LOGIN).POST(json(body)).build());
        Session session = Session.fromJson(Json.asObject(Json.parse(raw)));
        if (session.sessionId() == null) {
            throw new ApiException("서버가 세션 정보를 주지 않았습니다.");
        }
        return session;
    }

    @Override
    public void logout() {
        try {
            send(request(Endpoints.LOGOUT).POST(HttpRequest.BodyPublishers.noBody()).build());
        } catch (ApiException ignored) {
            // 서버 세션 무효화에 실패해도 클라이언트 세션은 지운다(UC-01 S2).
        }
    }

    // ------------------------------------------------------------------
    // F-02 게시글 조회
    // ------------------------------------------------------------------

    @Override
    public List<Post> searchPosts(PostSearchRequest req) throws ApiException {
        StringBuilder q = new StringBuilder(Endpoints.POSTS);
        q.append('?');
        appendParam(q, "keyword", req.keyword());
        appendParam(q, "type", req.type() == null ? null : req.type().name());
        appendParam(q, "category", req.category().code());
        appendParam(q, "location", req.location().value());
        LocalDate from = req.startDate();
        LocalDate to = req.endDate();
        appendParam(q, "startDate", from == null ? null : from.toString());
        appendParam(q, "endDate", to == null ? null : to.toString());

        String raw = send(request(q.toString()).GET().build());
        List<Post> posts = new ArrayList<>();
        for (Object o : itemsOf(Json.parse(raw))) {
            posts.add(Post.fromJson(Json.asObject(o)));
        }
        return posts;
    }

    @Override
    public Post getPost(long postId) throws ApiException {
        String raw = send(request(Endpoints.post(postId)).GET().build());
        return Post.fromJson(Json.asObject(Json.parse(raw)));
    }

    // ------------------------------------------------------------------
    // F-02 게시글 쓰기
    // ------------------------------------------------------------------

    @Override
    public Post createPost(Post draft, List<java.io.File> imageFiles) throws ApiException {
        String raw = send(request(Endpoints.POSTS).POST(json(toBody(draft))).build());
        Post saved = Post.fromJson(Json.asObject(Json.parse(raw)));
        uploadImages(saved.id, imageFiles);
        return saved;
    }

    @Override
    public Post updatePost(long postId, Post draft, List<String> keptImageUrls,
                           List<java.io.File> newImages) throws ApiException {
        Map<String, Object> body = toBody(draft);
        body.put("keptImageUrls", keptImageUrls == null ? new ArrayList<String>() : keptImageUrls);
        String raw = send(request(Endpoints.post(postId))
                .method("PUT", json(body)).build());
        Post saved = Post.fromJson(Json.asObject(Json.parse(raw)));
        uploadImages(postId, newImages);
        return saved;
    }

    @Override
    public void completePost(long postId) throws ApiException {
        send(request(Endpoints.post(postId) + "/complete")
                .POST(HttpRequest.BodyPublishers.noBody()).build());
    }

    @Override
    public void deletePost(long postId) throws ApiException {
        send(request(Endpoints.post(postId)).DELETE().build());
    }

    @Override
    public List<Post> getMyPosts() throws ApiException {
        return postList(Endpoints.POSTS + "/mine");
    }

    @Override
    public List<Post> getContactedPosts() throws ApiException {
        return postList(Endpoints.POSTS + "/contacted");
    }

    private List<Post> postList(String path) throws ApiException {
        String raw = send(request(path).GET().build());
        List<Post> posts = new ArrayList<>();
        for (Object o : itemsOf(Json.parse(raw))) {
            posts.add(Post.fromJson(Json.asObject(o)));
        }
        return posts;
    }

    /** 등록·수정 요청 본문(PostRequest). */
    private static Map<String, Object> toBody(Post draft) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", draft.type == null ? null : draft.type.name());
        body.put("itemName", draft.title);
        body.put("title", draft.title);
        body.put("category", draft.category == null ? null : draft.category.name());
        body.put("place", draft.place);
        body.put("placeDetail", draft.placeDetail);
        body.put("eventDate", draft.eventDate == null ? null : draft.eventDate.toString());
        body.put("features", draft.features);
        body.put("description", draft.description);
        return body;
    }

    /**
     * 사진 업로드. 서버가 정한 업로드 방식(multipart)이 확정되면 여기만 채우면 된다.
     * 지금은 보내지 않고, 사진 없이 글만 저장된다.
     */
    private void uploadImages(long postId, List<java.io.File> files) throws ApiException {
        if (files == null || files.isEmpty()) {
            return;
        }
        throw new ApiException("사진 업로드는 서버와 방식을 정한 뒤 연결합니다. (MERGE_NOTES.md 참고)");
    }

    // ------------------------------------------------------------------
    // F-04 채팅
    // ------------------------------------------------------------------

    @Override
    public ChatRoomInfo openChat(long postId) throws ApiException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("postId", postId);
        String raw = send(request(Endpoints.CHAT_ROOMS).POST(json(body)).build());
        return ChatRoomInfo.fromJson(Json.asObject(Json.parse(raw)));
    }

    @Override
    public List<ChatRoomInfo> getChatRooms() throws ApiException {
        String raw = send(request(Endpoints.CHAT_ROOMS).GET().build());
        List<ChatRoomInfo> rooms = new ArrayList<>();
        for (Object o : itemsOf(Json.parse(raw))) {
            rooms.add(ChatRoomInfo.fromJson(Json.asObject(o)));
        }
        return rooms;
    }

    @Override
    public List<Message> getMessages(long chatRoomId) throws ApiException {
        String raw = send(request(Endpoints.messages(chatRoomId)).GET().build());
        List<Message> messages = new ArrayList<>();
        for (Object o : itemsOf(Json.parse(raw))) {
            messages.add(Message.fromJson(Json.asObject(o)));
        }
        return messages;
    }

    @Override
    public Message sendMessage(long chatRoomId, String content) throws ApiException {
        if (Message.isBlank(content)) {
            throw new ApiException("빈 메시지는 보낼 수 없습니다.");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("chatRoomId", chatRoomId);
        body.put("content", content);
        String raw = send(request(Endpoints.messages(chatRoomId)).POST(json(body)).build());
        return Message.fromJson(Json.asObject(Json.parse(raw)));
    }

    // ------------------------------------------------------------------
    // F-03 사진
    // ------------------------------------------------------------------

    @Override
    public byte[] fetchImage(String url) throws ApiException {
        if (url == null || url.trim().isEmpty()) {
            throw new ApiException("이미지 주소가 없습니다.");
        }
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(absolute(url)))
                    .timeout(TIMEOUT)
                    .GET()
                    .build();
            HttpResponse<byte[]> res = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (res.statusCode() / 100 != 2) {
                throw new ApiException(res.statusCode(), null, "이미지를 불러오지 못했습니다.", null);
            }
            return res.body();
        } catch (IOException e) {
            throw new ApiException("이미지를 불러오지 못했습니다.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("이미지 불러오기가 중단되었습니다.", e);
        }
    }

    // ------------------------------------------------------------------
    // F-05 실시간 연결
    // ------------------------------------------------------------------

    @Override
    public ChatSocket openSocket(ChatSocket.Listener listener) {
        return new WebSocketChatSocket(http, socketUri(), listener);
    }

    private URI socketUri() {
        String url = baseUrl;
        if (url.startsWith("https://")) {
            url = "wss://" + url.substring("https://".length());
        } else if (url.startsWith("http://")) {
            url = "ws://" + url.substring("http://".length());
        }
        return URI.create(url + Endpoints.CHAT_SOCKET);
    }

    // ------------------------------------------------------------------
    // 공통
    // ------------------------------------------------------------------

    private HttpRequest.Builder request(String path) {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(TIMEOUT)
                .header("Accept", "application/json");
        String sessionId = Session.currentId();
        if (sessionId != null) {
            b.header(Endpoints.SESSION_HEADER, sessionId);
        }
        return b;
    }

    private static HttpRequest.BodyPublisher json(Map<String, Object> body) {
        return HttpRequest.BodyPublishers.ofString(Json.write(body), StandardCharsets.UTF_8);
    }

    /** 요청을 보내고 본문을 돌려준다. 2xx 가 아니면 {@link ApiException}. */
    private String send(HttpRequest request) throws ApiException {
        HttpRequest withType = HttpRequest.newBuilder(request, (k, v) -> true)
                .header("Content-Type", "application/json; charset=utf-8")
                .build();
        try {
            HttpResponse<String> res = http.send(withType, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (res.statusCode() / 100 == 2) {
                return res.body();
            }
            throw toException(res.statusCode(), res.body());
        } catch (IOException e) {
            throw new ApiException("서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("요청이 중단되었습니다.", e);
        }
    }

    private static ApiException toException(int status, String body) {
        String message = null;
        String code = null;
        if (body != null && !body.trim().isEmpty()) {
            try {
                Map<String, Object> m = Json.asObject(Json.parse(body));
                message = Json.str(m, "message");
                code = Json.str(m, "code");
                if (message == null) {
                    message = Json.str(m, "error");
                }
            } catch (RuntimeException ignored) {
                message = body.length() > 200 ? body.substring(0, 200) : body;
            }
        }
        if (message == null) {
            message = defaultMessage(status);
        }
        return new ApiException(status, code, message, null);
    }

    private static String defaultMessage(int status) {
        switch (status) {
            case 400:
                return "입력한 내용을 다시 확인해 주세요.";
            case 401:
            case 403:
                return "세션이 만료되었습니다. 다시 로그인해 주세요.";
            case 404:
                return "요청한 내용을 찾을 수 없습니다.";
            case 409:
                return "이미 사용 중인 값입니다.";
            default:
                return "요청을 처리하지 못했습니다. (오류 " + status + ")";
        }
    }

    /** 응답이 배열이면 그대로, {"items":[...]} 또는 {"data":[...]} 꼴이면 그 안을 쓴다. */
    private static List<Object> itemsOf(Object parsed) {
        if (parsed instanceof List) {
            return Json.asArray(parsed);
        }
        Map<String, Object> m = Json.asObject(parsed);
        for (String key : new String[] {"items", "data", "content", "posts", "rooms", "messages"}) {
            if (m.get(key) instanceof List) {
                return Json.asArray(m.get(key));
            }
        }
        return new ArrayList<>();
    }

    private void appendParam(StringBuilder sb, String name, String value) {
        if (value == null || value.isEmpty()) {
            return;
        }
        if (sb.charAt(sb.length() - 1) != '?') {
            sb.append('&');
        }
        sb.append(name).append('=').append(URLEncoder.encode(value, StandardCharsets.UTF_8));
    }

    /** 상대 경로로 온 이미지 주소를 서버 주소 기준으로 바꾼다. */
    private String absolute(String url) {
        if (url.startsWith("http://") || url.startsWith("https://")) {
            return url;
        }
        return baseUrl + (url.startsWith("/") ? url : "/" + url);
    }
}
