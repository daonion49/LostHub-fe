package losthub.ui.common;

import losthub.api.ApiException;

/** 서버에 부탁하는 일 하나. */
@FunctionalInterface
public interface ApiCall<T> {
    T call() throws ApiException;
}
