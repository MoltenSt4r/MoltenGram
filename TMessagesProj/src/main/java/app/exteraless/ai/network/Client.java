package app.exteraless.ai.network;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.text.TextUtils;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import app.exteraless.ai.AiConfig;
import app.exteraless.ai.AiController;
import app.exteraless.ai.data.Message;
import app.exteraless.ai.data.Role;
import app.exteraless.ai.data.Service;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.BufferedSource;
import tw.nekomimi.nekogram.utils.HttpClient;

public class Client {

    private static final MediaType JSON = MediaType.parse("application/json");
    private static final int STREAM_SYMBOLS_LIMIT = 16384;
    private static final int MAX_IMAGE_BYTES = 4 * 1024 * 1024;
    private static final int MAX_IMAGE_SIDE = 2048;
    private static final int MAX_HISTORY_MESSAGES = 32;
    private static final int MAX_HISTORY_SYMBOLS = 24000;
    private static final int MAX_TOOL_ROUNDS = 24;
    private static final String[] REASONING_FIELDS = {"reasoning_content", "reasoning", "reasoning_details", "thinking"};
    private static final List<String> PERPLEXITY_MODELS = Arrays.asList(
            "sonar", "sonar-pro", "sonar-reasoning-pro", "sonar-deep-research");

    private static volatile OkHttpClient sharedHttpClient;

    private final OkHttpClient httpClient;
    private final Service serviceOverride;
    private final Role roleOverride;
    private final ToolHandler toolHandler;
    private final int maxOutputTokens;
    private final boolean allowCloudFallback;
    private final java.util.Set<String> cancelled = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean generating = new AtomicBoolean();
    private final ConcurrentHashMap<String, Call> activeCalls = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, OnDeviceNanoClient.NanoRequestHandle> activeNanoCalls = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicBoolean> requestCancelled = new ConcurrentHashMap<>();

    public static class Builder {

        private Service serviceOverride;
        private Role roleOverride;
        private ToolHandler toolHandler;
        private int maxOutputTokens;
        private boolean allowCloudFallback = true;

        public Builder tools(ToolHandler handler) {
            this.toolHandler = handler;
            return this;
        }

        public Builder serviceOverride(Service service) {
            this.serviceOverride = service;
            return this;
        }

        public Builder roleOverride(Role role) {
            this.roleOverride = role;
            return this;
        }

        public Builder maxOutputTokens(int maxOutputTokens) {
            this.maxOutputTokens = maxOutputTokens;
            return this;
        }

        public Builder allowCloudFallback(boolean allowCloudFallback) {
            this.allowCloudFallback = allowCloudFallback;
            return this;
        }

        public Client build() {
            return new Client(this);
        }
    }

    private Client(Builder builder) {
        this.serviceOverride = builder.serviceOverride;
        this.roleOverride = builder.roleOverride;
        this.toolHandler = builder.toolHandler;
        this.maxOutputTokens = builder.maxOutputTokens;
        this.allowCloudFallback = builder.allowCloudFallback;
        this.httpClient = httpClient();
    }

    private static OkHttpClient httpClient() {
        OkHttpClient client = sharedHttpClient;
        if (client == null) {
            synchronized (Client.class) {
                client = sharedHttpClient;
                if (client == null) {
                    client = HttpClient.INSTANCE.getInstance().newBuilder()
                            .callTimeout(0, TimeUnit.SECONDS)
                            .connectTimeout(30, TimeUnit.SECONDS)
                            .readTimeout(5, TimeUnit.MINUTES)
                            .writeTimeout(30, TimeUnit.SECONDS)
                            .build();
                    sharedHttpClient = client;
                }
            }
        }
        return client;
    }

    private static String effortName(int effort) {
        if (effort == Service.REASONING_LOW) {
            return "low";
        }
        return effort == Service.REASONING_HIGH ? "high" : "medium";
    }

    private static boolean isPerplexity(Service service) {
        if (service == null || TextUtils.isEmpty(service.getUrl())) {
            return false;
        }
        return service.getUrl().toLowerCase(Locale.ROOT).contains("perplexity.ai");
    }

    public void listModels(Utilities.Callback2<List<String>, String> callback) {
        final Service service = service();
        if (service == null || TextUtils.isEmpty(service.getUrl())) {
            AndroidUtilities.runOnUIThread(() -> callback.run(null, "service is not configured"));
            return;
        }
        if (service.isOnDevice()) {
            AndroidUtilities.runOnUIThread(() -> callback.run(
                    Collections.singletonList(OnDeviceNanoClient.getCachedModelName()), null));
            return;
        }
        String base = Service.normalizeUrl(service.getUrl());
        String url = base + (base.endsWith("/") ? "models" : "/models");
        final Request built;
        try {
            Request.Builder request = new Request.Builder().url(url).get();
            if (!TextUtils.isEmpty(service.getKey())) {
                request.addHeader("Authorization", "Bearer " + service.getKey());
            }
            built = request.build();
        } catch (Exception e) {
            AndroidUtilities.runOnUIThread(() -> callback.run(null, "invalid url: " + url));
            return;
        }
        httpClient.newCall(built).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                AndroidUtilities.runOnUIThread(() -> callback.run(null, e.getMessage()));
            }

            @Override
            public void onResponse(Call call, Response response) {
                try (Response closeable = response) {
                    ResponseBody body = closeable.body();
                    if (!closeable.isSuccessful() || body == null) {
                        if ((closeable.code() == 404 || closeable.code() == 405) && isPerplexity(service)) {
                            final ArrayList<String> fallback = new ArrayList<>(PERPLEXITY_MODELS);
                            AndroidUtilities.runOnUIThread(() -> callback.run(fallback, null));
                            return;
                        }
                        final String detail = body == null
                                ? String.valueOf(closeable.code()) : readErrorMessage(body);
                        AndroidUtilities.runOnUIThread(() -> callback.run(null, detail));
                        return;
                    }
                    JSONArray data = new JSONObject(body.string()).optJSONArray("data");
                    final ArrayList<String> models = new ArrayList<>();
                    if (data != null) {
                        for (int a = 0; a < data.length(); a++) {
                            JSONObject item = data.optJSONObject(a);
                            String id = text(item, "id");
                            if (!TextUtils.isEmpty(id)) {
                                models.add(id);
                            }
                        }
                    }
                    AndroidUtilities.runOnUIThread(() -> callback.run(models, null));
                } catch (Exception e) {
                    AndroidUtilities.runOnUIThread(() -> callback.run(null, e.getMessage()));
                }
            }
        });
    }

    public boolean isGenerating() {
        return generating.get();
    }

    private void updateGenerating() {
        if (activeCalls.isEmpty() && activeNanoCalls.isEmpty()) {
            generating.set(false);
        }
    }

    private boolean isRequestCancelled(String requestId) {
        if (requestId == null) {
            return false;
        }
        if (cancelled.contains(requestId)) {
            return true;
        }
        AtomicBoolean flag = requestCancelled.get(requestId);
        return flag != null && flag.get();
    }

    public void cancel(String requestId) {
        if (requestId != null) {
            cancelled.add(requestId);
            AtomicBoolean flag = requestCancelled.get(requestId);
            if (flag != null) {
                flag.set(true);
            }
            Call call = activeCalls.remove(requestId);
            if (call != null) {
                call.cancel();
            }
            OnDeviceNanoClient.NanoRequestHandle nano = activeNanoCalls.remove(requestId);
            if (nano != null) {
                nano.cancel();
            }
        }
        updateGenerating();
    }

    public void cancelAll() {
        cancelled.addAll(activeCalls.keySet());
        cancelled.addAll(activeNanoCalls.keySet());
        cancelled.addAll(requestCancelled.keySet());
        for (AtomicBoolean flag : requestCancelled.values()) {
            flag.set(true);
        }
        for (Call call : activeCalls.values()) {
            call.cancel();
        }
        activeCalls.clear();
        for (OnDeviceNanoClient.NanoRequestHandle nano : activeNanoCalls.values()) {
            nano.cancel();
        }
        activeNanoCalls.clear();
        generating.set(false);
    }

    private Service service() {
        return serviceOverride != null ? serviceOverride : AiConfig.getSelectedService();
    }

    private Role role() {
        if (roleOverride != null) {
            return roleOverride;
        }
        String selected = AiConfig.getSelectedRole();
        for (Role role : AiConfig.getRoles()) {
            if (TextUtils.equals(role.getName(), selected)) {
                return role;
            }
        }
        for (app.exteraless.ai.data.Suggestions suggestion
                : app.exteraless.ai.data.Suggestions.values()) {
            if (TextUtils.equals(suggestion.getRole().getName(), selected)) {
                return suggestion.getRole();
            }
        }
        return null;
    }

    public String getResponse(String prompt, GenerationCallback callback) {
        return getResponse(prompt, false, false, null, callback);
    }

    public String getResponse(String prompt, boolean useHistory, boolean streaming, String imagePath, GenerationCallback callback) {
        final String requestId = UUID.randomUUID().toString();
        requestCancelled.put(requestId, new AtomicBoolean(false));
        Utilities.globalQueue.postRunnable(() -> {
            if (isRequestCancelled(requestId)) {
                finish(requestId);
                return;
            }
            final ImagePayload image = loadImage(imagePath);
            if (isRequestCancelled(requestId)) {
                finish(requestId);
                return;
            }
            final ArrayList<Message> messages = useHistory ? trimHistory(AiConfig.getConversationHistory()) : new ArrayList<>();
            messages.add(image == null ? new Message("user", prompt) : new Message("user", prompt, image.data, image.mimeType));
            generate(requestId, messages, streaming, maxOutputTokens,
                    useHistory ? new HistoryCallback(prompt, callback) : callback);
        });
        return requestId;
    }

    public void stopRequest(String requestId) {
        cancel(requestId);
    }

    public void generate(String requestId, List<Message> messages, GenerationCallback callback) {
        generate(requestId, messages, AiConfig.getResponseStreaming(), maxOutputTokens, callback);
    }

    public void generate(String requestId, List<Message> messages, boolean streaming, GenerationCallback callback) {
        generate(requestId, messages, streaming, maxOutputTokens, callback);
    }

    public void generate(String requestId, List<Message> messages, boolean streaming, int tokenBudget, GenerationCallback callback) {
        final AtomicBoolean cancelFlag = requestCancelled.computeIfAbsent(requestId, k -> new AtomicBoolean(false));
        if (cancelled.contains(requestId) || cancelFlag.get()) {
            cancelFlag.set(true);
            finish(requestId);
            return;
        }
        final Service svc = service();
        final Service fallbackCloud = allowCloudFallback ? AiController.getFallbackCloudService() : null;
        if (svc != null && svc.isOnDevice()) {
            if (toolHandler != null) {
                if (fallbackCloud != null) {
                    notifyFallbackService(requestId, callback, fallbackCloud);
                    generateWithToolsForService(fallbackCloud, requestId, messages, streaming, callback);
                    return;
                }
                List<Message> toolFallback = toolHandler.fallback();
                if (toolFallback == null || toolFallback.isEmpty()) {
                    notifyError(requestId, callback, 0, LocaleController.getString(R.string.OEAiNanoNotSupported));
                    return;
                }
                messages = toolFallback;
            }
            int cachedNanoStatus = OnDeviceNanoClient.getCachedStatus();
            if ((Build.VERSION.SDK_INT < 26
                    || (cachedNanoStatus != OnDeviceNanoClient.STATUS_UNKNOWN && cachedNanoStatus != OnDeviceNanoClient.STATUS_AVAILABLE))
                    && fallbackCloud != null) {
                notifyFallbackService(requestId, callback, fallbackCloud);
                generatePlainForService(fallbackCloud, requestId, messages, streaming, callback);
                return;
            }
            final List<Message> nanoMessages = messages;
            generating.set(true);
            final AtomicBoolean emittedChunks = new AtomicBoolean(false);
            final int effectiveBudget = tokenBudget > 0 ? tokenBudget : this.maxOutputTokens;
            OnDeviceNanoClient.NanoRequestHandle handle = OnDeviceNanoClient.generate(
                    role(), nanoMessages, streaming, effectiveBudget, cancelFlag,
                    new OnDeviceNanoClient.NanoGenerationCallback() {
                        @Override
                        public void onChunk(String chunk) {
                            if (isRequestCancelled(requestId)) {
                                cancel(requestId);
                                return;
                            }
                            emittedChunks.set(true);
                            if (callback != null) {
                                callback.onChunk(chunk);
                            }
                        }

                        @Override
                        public void onThinking() {
                            if (!isRequestCancelled(requestId) && callback != null) {
                                callback.onThinking();
                            }
                        }

                        @Override
                        public void onReasoning(String chunk) {
                            if (!isRequestCancelled(requestId) && callback != null) {
                                callback.onReasoning(chunk);
                            }
                        }

                        @Override
                        public void onResponse(String response) {
                            if (isRequestCancelled(requestId)) {
                                finish(requestId);
                                return;
                            }
                            finish(requestId);
                            if (callback != null) {
                                callback.onResponse(response);
                            }
                        }

                        @Override
                        public void onError(int code, String message) {
                            onError(code, message, false);
                        }

                        @Override
                        public void onError(int code, String message, boolean fallbackEligible) {
                            activeNanoCalls.remove(requestId);
                            if (isRequestCancelled(requestId)) {
                                finish(requestId);
                                return;
                            }
                            if (fallbackEligible && !emittedChunks.get() && fallbackCloud != null) {
                                FileLog.e("AiClient: Nano failed (" + message + "), falling back to cloud " + fallbackCloud.getShortModel());
                                if (callback != null) {
                                    callback.onFallbackService(fallbackCloud);
                                }
                                generatePlainForService(fallbackCloud, requestId, nanoMessages, streaming, callback);
                                return;
                            }
                            finish(requestId);
                            if (callback != null) {
                                callback.onError(code, message);
                            }
                        }
                    });
            if (isRequestCancelled(requestId)) {
                handle.cancel();
                finish(requestId);
            } else {
                activeNanoCalls.put(requestId, handle);
                if (handle.isDone()) {
                    activeNanoCalls.remove(requestId, handle);
                    updateGenerating();
                }
            }
            return;
        }
        if (toolHandler != null) {
            generateWithToolsForService(svc, requestId, messages, streaming, callback);
            return;
        }
        generatePlainForService(svc, requestId, messages, streaming, callback);
    }

    private void generatePlainForService(Service service, String requestId, List<Message> messages,
                                         boolean streaming, GenerationCallback callback) {
        if (isRequestCancelled(requestId)) {
            finish(requestId);
            return;
        }
        if (service == null || TextUtils.isEmpty(service.getUrl())
                || TextUtils.isEmpty(service.getModel())) {
            notifyError(requestId, callback, 0, "service is not configured");
            return;
        }
        if (TextUtils.isEmpty(service.getKey())) {
            notifyError(requestId, callback, 0, "api key is not set");
            return;
        }
        final Request request;
        try {
            request = buildRequest(service, messages, streaming);
        } catch (Exception e) {
            notifyError(requestId, callback, 0, e.getMessage());
            return;
        }
        generating.set(true);
        Call call = httpClient.newCall(request);
        activeCalls.put(requestId, call);
        if (isRequestCancelled(requestId)) {
            activeCalls.remove(requestId, call);
            call.cancel();
            finish(requestId);
            return;
        }
        call.enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                if (call.isCanceled()) {
                    finish(requestId);
                    return;
                }
                notifyError(requestId, callback, 0, e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) {
                try (Response closeable = response) {
                    ResponseBody body = closeable.body();
                    if (!closeable.isSuccessful()) {
                        String detail = body == null ? null : readErrorMessage(body);
                        notifyError(requestId, callback, closeable.code(), detail);
                        return;
                    }
                    if (body == null) {
                        notifyError(requestId, callback, closeable.code(), "empty response");
                        return;
                    }
                    if (streaming) {
                        readStream(requestId, body, callback);
                    } else {
                        readSingle(requestId, body, callback);
                    }
                } catch (Exception e) {
                    if (!call.isCanceled()) {
                        notifyError(requestId, callback, 0, e.getMessage());
                    } else {
                        finish(requestId);
                    }
                }
            }
        });
    }

    private Request buildRequest(Service service, List<Message> messages, boolean streaming)
            throws Exception {
        return request(service, requestBody(service, basePayload(messages), streaming));
    }

    private JSONArray basePayload(List<Message> messages) throws Exception {
        JSONArray payload = new JSONArray();
        Role role = role();
        if (role != null && !TextUtils.isEmpty(role.getPrompt())) {
            payload.put(new JSONObject().put("role", "system").put("content", role.getPrompt()));
        }
        for (Message message : messages) {
            payload.put(encode(message));
        }
        return payload;
    }

    private JSONObject requestBody(Service service, JSONArray payload, boolean streaming) throws Exception {
        JSONObject body = new JSONObject();
        body.put("model", service.getModel());
        body.put("messages", payload);
        body.put("stream", streaming);
        body.put("temperature", AiConfig.getTemperature() / 10.0f);
        int effort = service.getReasoningEffort();
        if (effort > 0) {
            body.put("reasoning_effort", effortName(effort));
        } else if (ModelsCatalog.supportsReasoning(service.getModel()) && !isPerplexity(service)) {
            body.put("reasoning_effort", "none");
        }
        return body;
    }

    private Request request(Service service, JSONObject body) {
        String base = Service.normalizeUrl(service.getUrl());
        String url = base + (base.endsWith("/") ? "chat/completions" : "/chat/completions");
        return new Request.Builder()
                .url(url)
                .addHeader("Content-Type", "application/json")
                .addHeader("Authorization", "Bearer " + service.getKey())
                .addHeader("HTTP-Referer", "https://github.com/MoltenSt4r/MoltenGram")
                .addHeader("X-Title", "MoltenGram")
                .post(RequestBody.create(body.toString(), JSON))
                .build();
    }

    private void generateWithToolsForService(Service service, String requestId, List<Message> messages,
                                             boolean streaming, GenerationCallback callback) {
        if (isRequestCancelled(requestId)) {
            finish(requestId);
            return;
        }
        if (service == null || TextUtils.isEmpty(service.getUrl())
                || TextUtils.isEmpty(service.getModel())) {
            notifyError(requestId, callback, 0, "service is not configured");
            return;
        }
        if (TextUtils.isEmpty(service.getKey())) {
            notifyError(requestId, callback, 0, "api key is not set");
            return;
        }
        generating.set(true);
        final ArrayList<Message> copy = new ArrayList<>(messages);
        new Thread(() -> runTools(requestId, service, copy, streaming, callback), "ai-tools").start();
    }

    private void runTools(String requestId, Service service, List<Message> messages, boolean streaming,
                          GenerationCallback callback) {
        boolean thinkingReported = false;
        try {
            JSONArray payload = basePayload(messages);
            for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {
                if (isRequestCancelled(requestId)) {
                    finish(requestId);
                    return;
                }
                JSONObject body = requestBody(service, payload, false);
                body.put("tools", toolHandler.definitions());
                body.put("tool_choice", round == MAX_TOOL_ROUNDS - 1 ? "none" : "auto");
                Call call = httpClient.newCall(request(service, body));
                activeCalls.put(requestId, call);
                if (isRequestCancelled(requestId)) {
                    activeCalls.remove(requestId, call);
                    call.cancel();
                    finish(requestId);
                    return;
                }
                JSONObject message;
                try (Response response = call.execute()) {
                    ResponseBody responseBody = response.body();
                    if (!response.isSuccessful()) {
                        String detail = responseBody == null ? null : readErrorMessage(responseBody);
                        int code = response.code();
                        if (round == 0 && code >= 400 && code < 500 && code != 401 && code != 403 && code != 429) {
                            List<Message> fallback = toolHandler.fallback();
                            if (fallback != null && !fallback.isEmpty()) {
                                FileLog.e("AiClient: tools rejected (" + code + ", " + detail + "), falling back");
                                activeCalls.remove(requestId);
                                generatePlainForService(service, requestId, fallback, streaming, callback);
                                return;
                            }
                        }
                        notifyError(requestId, callback, code, detail);
                        return;
                    }
                    if (responseBody == null) {
                        notifyError(requestId, callback, response.code(), "empty response");
                        return;
                    }
                    JSONArray choices = new JSONObject(responseBody.string()).optJSONArray("choices");
                    message = choices == null || choices.length() == 0 ? null
                            : choices.getJSONObject(0).optJSONObject("message");
                }
                if (message == null) {
                    notifyError(requestId, callback, 0, "empty response");
                    return;
                }
                String reasoning = reasoningOf(message);
                if (!TextUtils.isEmpty(reasoning)) {
                    if (!thinkingReported) {
                        thinkingReported = true;
                        notifyThinking(requestId, callback);
                    }
                    notifyReasoning(requestId, callback, reasoning.endsWith("\n") ? reasoning : reasoning + "\n");
                }
                JSONArray calls = message.optJSONArray("tool_calls");
                if (calls == null || calls.length() == 0) {
                    String content = text(message, "content");
                    if (content == null) {
                        notifyError(requestId, callback, 0, "empty response");
                        return;
                    }
                    ReasoningFilter filter = new ReasoningFilter();
                    String visible = filter.filter(content) + filter.flush();
                    String thought = filter.consumeReasoning();
                    if (thought != null) {
                        notifyReasoning(requestId, callback, thought);
                    }
                    notifyResponse(requestId, callback, visible);
                    return;
                }
                JSONObject assistant = new JSONObject().put("role", "assistant")
                        .put("content", message.isNull("content") ? JSONObject.NULL : message.opt("content"))
                        .put("tool_calls", calls);
                payload.put(assistant);
                for (int i = 0; i < calls.length(); i++) {
                    JSONObject toolCall = calls.optJSONObject(i);
                    if (toolCall == null) {
                        continue;
                    }
                    JSONObject function = toolCall.optJSONObject("function");
                    String name = function == null ? "" : function.optString("name");
                    JSONObject arguments;
                    try {
                        String raw = function == null ? null : function.optString("arguments", "{}");
                        arguments = TextUtils.isEmpty(raw) ? new JSONObject() : new JSONObject(raw);
                    } catch (Exception e) {
                        arguments = new JSONObject();
                    }
                    if (!thinkingReported) {
                        thinkingReported = true;
                        notifyThinking(requestId, callback);
                    }
                    notifyReasoning(requestId, callback, "\u2192 " + toolHandler.describe(name, arguments) + "\n");
                    String result;
                    try {
                        result = toolHandler.call(name, arguments);
                    } catch (Throwable t) {
                        result = "error: " + t.getMessage();
                    }
                    payload.put(new JSONObject().put("role", "tool")
                            .put("tool_call_id", toolCall.optString("id"))
                            .put("content", result == null ? "" : result));
                }
            }
            notifyError(requestId, callback, 0, "too many tool calls");
        } catch (Exception e) {
            if (isRequestCancelled(requestId)) {
                finish(requestId);
            } else {
                notifyError(requestId, callback, 0, e.getMessage());
            }
        }
    }

    private static JSONObject encode(Message message) throws Exception {
        JSONObject encoded = new JSONObject();
        encoded.put("role", message.role());
        byte[] image = message.getImageData();
        if (image == null || image.length == 0) {
            encoded.put("content", message.content());
            return encoded;
        }
        JSONArray parts = new JSONArray();
        if (!TextUtils.isEmpty(message.content())) {
            parts.put(new JSONObject().put("type", "text").put("text", message.content()));
        }
        String data = "data:" + message.getMimeType() + ";base64,"
                + Base64.encodeToString(image, Base64.NO_WRAP);
        parts.put(new JSONObject().put("type", "image_url")
                .put("image_url", new JSONObject().put("url", data)));
        encoded.put("content", parts);
        return encoded;
    }

    private void readStream(String requestId, ResponseBody body, GenerationCallback callback)
            throws IOException {
        ReasoningFilter filter = new ReasoningFilter();
        StringBuilder full = new StringBuilder();
        boolean reasoningReported = false;
        BufferedSource source = body.source();
        while (!source.exhausted()) {
            String line = source.readUtf8LineStrict();
            if (line == null || !line.startsWith("data:")) {
                continue;
            }
            String data = line.substring(5).trim();
            if (data.isEmpty()) {
                continue;
            }
            if ("[DONE]".equals(data)) {
                break;
            }
            String[] delta = extractDelta(data);
            if (delta == null) {
                continue;
            }
            if (delta[1] != null) {
                if (!reasoningReported) {
                    reasoningReported = true;
                    notifyThinking(requestId, callback);
                }
                notifyReasoning(requestId, callback, delta[1]);
                continue;
            }
            String visible = filter.filter(delta[0]);
            if (filter.consumeReasoningSignal() && !reasoningReported) {
                reasoningReported = true;
                notifyThinking(requestId, callback);
            }
            String thought = filter.consumeReasoning();
            if (thought != null) {
                notifyReasoning(requestId, callback, thought);
            }
            if (visible.isEmpty()) {
                continue;
            }
            full.append(visible);
            notifyChunk(requestId, callback, visible);
            if (full.length() >= STREAM_SYMBOLS_LIMIT) {
                break;
            }
        }
        String tail = filter.flush();
        if (!tail.isEmpty()) {
            full.append(tail);
            notifyChunk(requestId, callback, tail);
        }
        notifyResponse(requestId, callback, full.toString());
    }

    private void readSingle(String requestId, ResponseBody body, GenerationCallback callback)
            throws Exception {
        JSONObject parsed = new JSONObject(body.string());
        JSONArray choices = parsed.optJSONArray("choices");
        String content = null;
        if (choices != null && choices.length() > 0) {
            JSONObject message = choices.getJSONObject(0).optJSONObject("message");
            if (message != null) {
                content = text(message, "content");
            }
        }
        if (content == null) {
            notifyError(requestId, callback, 0, "empty response");
            return;
        }
        ReasoningFilter filter = new ReasoningFilter();
        String visible = filter.filter(content) + filter.flush();
        notifyResponse(requestId, callback, visible);
    }

    private static String text(JSONObject json, String key) {
        if (json == null || json.isNull(key)) {
            return null;
        }
        String value = json.optString(key, null);
        return TextUtils.isEmpty(value) ? null : value;
    }

    private static String[] extractDelta(String data) {
        try {
            JSONArray choices = new JSONObject(data).optJSONArray("choices");
            if (choices == null || choices.length() == 0) {
                return null;
            }
            JSONObject delta = choices.getJSONObject(0).optJSONObject("delta");
            if (delta == null) {
                return null;
            }
            String content = text(delta, "content");
            if (!TextUtils.isEmpty(content)) {
                return new String[]{content, null};
            }
            String reasoning = reasoningOf(delta);
            if (reasoning != null) {
                return new String[]{null, reasoning};
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private static String reasoningOf(JSONObject delta) {
        for (String field : REASONING_FIELDS) {
            Object value = delta.opt(field);
            if (value instanceof String && !((String) value).isEmpty()) {
                return (String) value;
            }
            if (value instanceof JSONObject) {
                String nested = text((JSONObject) value, "content");
                if (!TextUtils.isEmpty(nested)) {
                    return nested;
                }
            }
            if (value instanceof JSONArray) {
                JSONArray items = (JSONArray) value;
                for (int a = 0; a < items.length(); a++) {
                    JSONObject item = items.optJSONObject(a);
                    if (item == null) {
                        continue;
                    }
                    String entry = text(item, "text");
                    if (entry == null) {
                        entry = text(item, "summary");
                    }
                    if (entry != null) {
                        return entry;
                    }
                }
            }
        }
        return null;
    }

    private static String readErrorMessage(ResponseBody body) {
        try {
            String raw = body.string();
            JSONObject error = new JSONObject(raw).optJSONObject("error");
            if (error != null) {
                String message = text(error, "message");
                if (!TextUtils.isEmpty(message)) {
                    return message;
                }
            }
            return raw;
        } catch (Exception e) {
            return null;
        }
    }

    private static ImagePayload loadImage(String path) {
        if (TextUtils.isEmpty(path)) {
            return null;
        }
        final String lower = path.toLowerCase(Locale.ROOT);
        final String mimeType;
        if (lower.endsWith(".png")) {
            mimeType = "image/png";
        } else if (lower.endsWith(".webp")) {
            mimeType = "image/webp";
        } else if (lower.endsWith(".heic") || lower.endsWith(".heif")) {
            mimeType = "image/heic";
        } else if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            mimeType = "image/jpeg";
        } else {
            return null;
        }
        final File file = new File(path);
        if (!file.isFile() || file.length() == 0) {
            return null;
        }
        if (file.length() > MAX_IMAGE_BYTES) {
            return compressImage(path);
        }
        try (FileInputStream in = new FileInputStream(file)) {
            final ByteArrayOutputStream out = new ByteArrayOutputStream((int) file.length());
            final byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new ImagePayload(out.toByteArray(), mimeType);
        } catch (IOException e) {
            FileLog.e(e);
            return null;
        }
    }

    private static ImagePayload compressImage(String path) {
        final BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }
        final BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 1;
        while (bounds.outWidth / options.inSampleSize > MAX_IMAGE_SIDE || bounds.outHeight / options.inSampleSize > MAX_IMAGE_SIDE) {
            options.inSampleSize *= 2;
        }
        final Bitmap bitmap = BitmapFactory.decodeFile(path, options);
        if (bitmap == null) {
            return null;
        }
        try {
            final ByteArrayOutputStream out = new ByteArrayOutputStream();
            for (int quality = 85; quality >= 55; quality -= 10) {
                out.reset();
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out);
                if (out.size() <= MAX_IMAGE_BYTES) {
                    return new ImagePayload(out.toByteArray(), "image/jpeg");
                }
            }
            return null;
        } finally {
            bitmap.recycle();
        }
    }

    public static ArrayList<Message> trimHistory(List<Message> history) {
        final ArrayList<Message> out = new ArrayList<>();
        int length = 0;
        for (int i = history.size() - 1; i >= 0 && out.size() < MAX_HISTORY_MESSAGES; i--) {
            final Message message = history.get(i);
            if (message == null || TextUtils.isEmpty(message.role()) || TextUtils.isEmpty(message.content())) {
                continue;
            }
            length += message.content().length();
            if (length > MAX_HISTORY_SYMBOLS && !out.isEmpty()) {
                break;
            }
            out.add(0, new Message(message.role(), message.content()));
        }
        while (!out.isEmpty() && "assistant".equals(out.get(0).role())) {
            out.remove(0);
        }
        return out;
    }

    private static final class ImagePayload {

        final byte[] data;
        final String mimeType;

        ImagePayload(byte[] data, String mimeType) {
            this.data = data;
            this.mimeType = mimeType;
        }
    }

    private static final class HistoryCallback implements GenerationCallback {

        private final String prompt;
        private final GenerationCallback target;

        HistoryCallback(String prompt, GenerationCallback target) {
            this.prompt = prompt;
            this.target = target;
        }

        @Override
        public void onChunk(String chunk) {
            target.onChunk(chunk);
        }

        @Override
        public void onResponse(String response) {
            final ArrayList<Message> history = AiConfig.getConversationHistory();
            history.add(new Message("user", prompt));
            history.add(new Message("assistant", response));
            AiConfig.saveConversationHistory(trimHistory(history));
            target.onResponse(response);
        }

        @Override
        public void onError(int code, String message) {
            target.onError(code, message);
        }

        @Override
        public void onThinking() {
            target.onThinking();
        }

        @Override
        public void onReasoning(String chunk) {
            target.onReasoning(chunk);
        }

        @Override
        public void onFallbackService(Service service) {
            target.onFallbackService(service);
        }
    }

    private void finish(String requestId) {
        activeCalls.remove(requestId);
        activeNanoCalls.remove(requestId);
        cancelled.remove(requestId);
        requestCancelled.remove(requestId);
        updateGenerating();
    }

    private void notifyFallbackService(String requestId, GenerationCallback callback, Service service) {
        if (callback == null || service == null) {
            return;
        }
        AtomicBoolean flag = requestCancelled.get(requestId);
        if (isRequestCancelled(requestId)) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (flag == null || !flag.get()) {
                callback.onFallbackService(service);
            }
        });
    }

    private void notifyChunk(String requestId, GenerationCallback callback, String chunk) {
        if (callback == null || isRequestCancelled(requestId)) {
            return;
        }
        AtomicBoolean flag = requestCancelled.get(requestId);
        AndroidUtilities.runOnUIThread(() -> {
            if (flag == null || !flag.get()) {
                callback.onChunk(chunk);
            }
        });
    }

    private void notifyThinking(String requestId, GenerationCallback callback) {
        if (callback == null || isRequestCancelled(requestId)) {
            return;
        }
        AtomicBoolean flag = requestCancelled.get(requestId);
        AndroidUtilities.runOnUIThread(() -> {
            if (flag == null || !flag.get()) {
                callback.onThinking();
            }
        });
    }

    private void notifyReasoning(String requestId, GenerationCallback callback, String chunk) {
        if (callback == null || isRequestCancelled(requestId)) {
            return;
        }
        AtomicBoolean flag = requestCancelled.get(requestId);
        AndroidUtilities.runOnUIThread(() -> {
            if (flag == null || !flag.get()) {
                callback.onReasoning(chunk);
            }
        });
    }

    private void notifyResponse(String requestId, GenerationCallback callback, String response) {
        if (isRequestCancelled(requestId)) {
            finish(requestId);
            return;
        }
        AtomicBoolean flag = requestCancelled.get(requestId);
        finish(requestId);
        if (callback == null) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (flag == null || !flag.get()) {
                callback.onResponse(response);
            }
        });
    }

    private void notifyError(String requestId, GenerationCallback callback, int code,
                             String message) {
        if (isRequestCancelled(requestId)) {
            finish(requestId);
            return;
        }
        AtomicBoolean flag = requestCancelled.get(requestId);
        finish(requestId);
        FileLog.e("AiClient: request failed, code " + code + ", " + message);
        if (callback == null) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (flag == null || !flag.get()) {
                callback.onError(code, message);
            }
        });
    }
}
