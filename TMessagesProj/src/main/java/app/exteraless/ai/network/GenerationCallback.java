package app.exteraless.ai.network;

import app.exteraless.ai.data.Service;

public interface GenerationCallback {

    void onChunk(String chunk);

    void onResponse(String response);

    void onError(int code, String message);

    default void onThinking() {
    }

    default void onReasoning(String chunk) {
    }

    default void onFallbackService(Service service) {
    }
}
