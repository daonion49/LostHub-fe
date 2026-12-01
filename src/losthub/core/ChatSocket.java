package losthub.core;

import losthub.model.Message;

/**
 * 실시간 채팅 연결. 보고서 47쪽 F-05(ChatWebSocketHandler) 의 클라이언트 쪽 짝이다.
 *
 * <p>연결할 때 세션을 함께 보내 서버가 검증한다(R-03).
 */
public interface ChatSocket {

    /** 연결한다. 이미 연결돼 있으면 아무 일도 하지 않는다. */
    void connect();

    /** 방을 열 때 부른다. 방마다 따로 연결하는 서버를 위한 자리(목업은 할 일이 없다). */
    default void joinRoom(long chatRoomId) {
    }

    /**
     * 메시지를 보낸다. 공백만 있는 메시지는 보내지 않는다(R-17).
     *
     * @return 보냈으면 true. 연결이 없어서 보내지 못했으면 false.
     */
    boolean send(long chatRoomId, String content);

    /** 연결을 닫는다. */
    void close();

    boolean isOpen();

    /** 연결 상태와 받은 메시지를 화면에 알리는 창구. 호출은 화면 스레드(EDT)에서 일어난다. */
    interface Listener {

        /** 새 메시지를 받았을 때. */
        void onMessage(Message message);

        /**
         * 연결 상태가 바뀌었을 때.
         *
         * @param open   연결됨 여부
         * @param notice 사용자에게 보여 줄 안내. 없으면 null
         */
        void onStateChanged(boolean open, String notice);
    }
}
