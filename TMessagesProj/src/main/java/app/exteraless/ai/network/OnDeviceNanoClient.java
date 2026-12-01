package app.exteraless.ai.network;

import android.os.Build;
import android.text.TextUtils;

import com.google.mlkit.genai.common.DownloadCallback;
import com.google.mlkit.genai.common.FeatureStatus;
import com.google.mlkit.genai.common.GenAiException;
import com.google.mlkit.genai.common.StreamingCallback;
import com.google.mlkit.genai.prompt.Candidate;
import com.google.mlkit.genai.prompt.GenerateContentResponse;
import com.google.mlkit.genai.prompt.Generation;
import com.google.mlkit.genai.prompt.java.GenerativeModelFutures;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.Utilities;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import app.exteraless.ai.data.Message;
import app.exteraless.ai.data.Role;
import app.exteraless.ai.data.Service;

/**
 * On-device Gemini Nano (nano-v3) client backed by Android AICore / ML Kit GenAI Prompt API.
 * Runs completely locally on supported devices with zero network calls and no API key.
 */
public final class OnDeviceNanoClient {

    public static final String SCHEME = "ondevice://gemini-nano";
    public static final String DEFAULT_MODEL = "nano-v3";

    private static volatile GenerativeModelFutures sharedModel;

    private OnDeviceNanoClient() {
    }

    public static boolean isOnDevice(Service service) {
        return service != null && SCHEME.equals(service.getUrl());
    }

    private static synchronized GenerativeModelFutures getModel() {
        if (sharedModel == null) {
            sharedModel = GenerativeModelFutures.from(Generation.INSTANCE.getClient());
        }
        return sharedModel;
    }

    public static void checkStatus(Utilities.Callback2<Integer, String> callback) {
        if (callback == null) {
            return;
        }
        if (Build.VERSION.SDK_INT < 26) {
            AndroidUtilities.runOnUIThread(() -> callback.run(FeatureStatus.UNAVAILABLE, DEFAULT_MODEL));
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            int status = FeatureStatus.UNAVAILABLE;
            String modelName = DEFAULT_MODEL;
            try {
                GenerativeModelFutures model = getModel();
                Integer result = model.checkStatus().get();
                if (result != null) {
                    status = result;
                }
                if (status == FeatureStatus.AVAILABLE) {
                    try {
                        String base = model.getBaseModelName().get();
                        if (!TextUtils.isEmpty(base)) {
                            modelName = base;
                        }
                    } catch (Throwable ignored) {
                    }
                }
            } catch (Throwable t) {
                FileLog.e("OnDeviceNanoClient.checkStatus failed", t);
                status = FeatureStatus.UNAVAILABLE;
            }
            final int finalStatus = status;
            final String finalModel = modelName;
            AndroidUtilities.runOnUIThread(() -> callback.run(finalStatus, finalModel));
        });
    }

    public static void downloadModel(
            Utilities.Callback<String> onProgress,
            Runnable onCompleted,
            Utilities.Callback<String> onError
    ) {
        if (Build.VERSION.SDK_INT < 26) {
            if (onError != null) AndroidUtilities.runOnUIThread(() -> onError.run("Requires Android 8.0+"));
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            try {
                GenerativeModelFutures model = getModel();
                final long[] totalBytes = {0L};
                model.download(new DownloadCallback() {
                    @Override
                    public void onDownloadStarted(long bytesToDownload) {
                        totalBytes[0] = bytesToDownload;
                        if (onProgress != null) {
                            String msg = bytesToDownload > 0
                                    ? String.format(java.util.Locale.US, "0 / %.0f MB", bytesToDownload / (1024f * 1024f))
                                    : "0%";
                            AndroidUtilities.runOnUIThread(() -> onProgress.run(msg));
                        }
                    }

                    @Override
                    public void onDownloadProgress(long totalBytesDownloaded) {
                        if (onProgress != null) {
                            String msg;
                            if (totalBytes[0] > 0) {
                                int pct = (int) Math.min(100, (totalBytesDownloaded * 100L) / totalBytes[0]);
                                msg = pct + "%";
                            } else {
                                msg = String.format(java.util.Locale.US, "%.1f MB", totalBytesDownloaded / (1024f * 1024f));
                            }
                            AndroidUtilities.runOnUIThread(() -> onProgress.run(msg));
                        }
                    }

                    @Override
                    public void onDownloadCompleted() {
                        if (onCompleted != null) {
                            AndroidUtilities.runOnUIThread(onCompleted);
                        }
                    }

                    @Override
                    public void onDownloadFailed(GenAiException e) {
                        if (onError != null) {
                            String err = e != null && !TextUtils.isEmpty(e.getMessage())
                                    ? e.getMessage() : "Download failed";
                            AndroidUtilities.runOnUIThread(() -> onError.run(err));
                        }
                    }
                });
            } catch (Throwable t) {
                FileLog.e("OnDeviceNanoClient.downloadModel failed", t);
                if (onError != null) {
                    String err = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
                    AndroidUtilities.runOnUIThread(() -> onError.run(err));
                }
            }
        });
    }

    public static String buildPrompt(Role role, List<Message> messages) {
        StringBuilder sb = new StringBuilder();
        if (role != null && !TextUtils.isEmpty(role.getPrompt())) {
            sb.append(role.getPrompt().trim()).append("\n\n");
        }
        if (messages != null) {
            if (messages.size() == 1 && !TextUtils.isEmpty(messages.get(0).content())) {
                sb.append(messages.get(0).content());
            } else {
                for (Message m : messages) {
                    if (m == null || TextUtils.isEmpty(m.content())) {
                        continue;
                    }
                    String r = m.role();
                    if ("assistant".equalsIgnoreCase(r)) {
                        sb.append("Assistant: ");
                    } else if ("system".equalsIgnoreCase(r)) {
                        sb.append("System: ");
                    } else {
                        sb.append("User: ");
                    }
                    sb.append(m.content()).append("\n");
                }
            }
        }
        return sb.toString().trim();
    }

    public static void generate(
            Role role,
            List<Message> messages,
            boolean streaming,
            AtomicBoolean cancelled,
            GenerationCallback callback
    ) {
        final String prompt = buildPrompt(role, messages);
        if (TextUtils.isEmpty(prompt)) {
            if (callback != null) {
                AndroidUtilities.runOnUIThread(() -> callback.onError(0, "empty prompt"));
            }
            return;
        }
        if (Build.VERSION.SDK_INT < 26) {
            if (callback != null && !cancelled.get()) AndroidUtilities.runOnUIThread(() -> callback.onError(0, "Gemini Nano requires Android 8.0+"));
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            try {
                GenerativeModelFutures model = getModel();
                Integer status = model.checkStatus().get();
                if (status == null || status != FeatureStatus.AVAILABLE) {
                    String msg = status != null && status == FeatureStatus.DOWNLOADABLE
                            ? "Gemini Nano model is not downloaded yet. Open AI Settings to download it."
                            : (status != null && status == FeatureStatus.DOWNLOADING
                            ? "Gemini Nano model is currently downloading..."
                            : "Gemini Nano (AICore) is not supported on this device.");
                    if (callback != null && !cancelled.get()) {
                        AndroidUtilities.runOnUIThread(() -> callback.onError(0, msg));
                    }
                    return;
                }

                if (streaming) {
                    final StringBuilder acc = new StringBuilder();
                    GenerateContentResponse resp = model.generateContent(prompt, new StreamingCallback() {
                        @Override
                        public void onNewText(String text) {
                            if (cancelled.get() || TextUtils.isEmpty(text)) {
                                return;
                            }
                            acc.append(text);
                            if (callback != null) {
                                AndroidUtilities.runOnUIThread(() -> {
                                    if (!cancelled.get()) {
                                        callback.onChunk(text);
                                    }
                                });
                            }
                        }

                        @Override
                        public void onNewThought(String thought) {
                            if (cancelled.get() || TextUtils.isEmpty(thought)) {
                                return;
                            }
                            if (callback != null) {
                                AndroidUtilities.runOnUIThread(() -> {
                                    if (!cancelled.get()) {
                                        callback.onReasoning(thought);
                                    }
                                });
                            }
                        }

                        @Override
                        public void onNewFunctionCall(com.google.mlkit.genai.common.FunctionCall functionCall) {
                        }
                    }).get();

                    if (cancelled.get()) {
                        return;
                    }
                    String finalText = acc.length() > 0 ? acc.toString() : extractText(resp);
                    if (callback != null) {
                        AndroidUtilities.runOnUIThread(() -> {
                            if (!cancelled.get()) {
                                callback.onResponse(finalText);
                            }
                        });
                    }
                } else {
                    GenerateContentResponse resp = model.generateContent(prompt).get();
                    if (cancelled.get()) {
                        return;
                    }
                    String finalText = extractText(resp);
                    if (callback != null) {
                        AndroidUtilities.runOnUIThread(() -> {
                            if (!cancelled.get()) {
                                callback.onResponse(finalText);
                            }
                        });
                    }
                }
            } catch (Throwable t) {
                FileLog.e("OnDeviceNanoClient.generate failed", t);
                if (callback != null && !cancelled.get()) {
                    Throwable cause = t.getCause() != null ? t.getCause() : t;
                    String msg = !TextUtils.isEmpty(cause.getMessage())
                            ? cause.getMessage() : cause.getClass().getSimpleName();
                    AndroidUtilities.runOnUIThread(() -> callback.onError(0, msg));
                }
            }
        });
    }

    private static String extractText(GenerateContentResponse response) {
        if (response == null) {
            return "";
        }
        List<Candidate> candidates = response.getCandidates();
        if (candidates == null || candidates.isEmpty()) {
            return "";
        }
        String text = candidates.get(0).getText();
        return text == null ? "" : text;
    }
}
