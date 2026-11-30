package losthub.api;

/** 화면들이 공통으로 쓰는 ApiClient 보관함. */
public final class Api {

    private Api() { }

    private static ApiClient client = new FakeApiClient();

    public static ApiClient get() {
        return client;
    }

    /** 실제 서버 구현으로 바꿔 끼울 때 호출. 예: Api.use(new HttpApiClient("https://...")) */
    public static void use(ApiClient c) {
        client = c;
    }
}
