package app.exteraless.ai.network;

import android.content.ComponentCallbacks2;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.DeadObjectException;
import android.os.RemoteException;
import android.text.TextUtils;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.genai.common.DownloadCallback;
import com.google.mlkit.genai.common.FeatureStatus;
import com.google.mlkit.genai.common.FunctionCall;
import com.google.mlkit.genai.common.GenAiException;
import com.google.mlkit.genai.common.StreamingCallback;
import com.google.mlkit.genai.prompt.Candidate;
import com.google.mlkit.genai.prompt.CountTokensResponse;
import com.google.mlkit.genai.prompt.GenerateContentRequest;
import com.google.mlkit.genai.prompt.GenerateContentResponse;
import com.google.mlkit.genai.prompt.Generation;
import com.google.mlkit.genai.prompt.GenerativeModel;
import com.google.mlkit.genai.prompt.ImagePart;
import com.google.mlkit.genai.prompt.TextPart;
import com.google.mlkit.genai.prompt.java.GenerativeModelFutures;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import app.exteraless.ai.AiConfig;
import app.exteraless.ai.data.Message;
import app.exteraless.ai.data.Role;
import app.exteraless.ai.data.Service;

/**
 * On-device Gemini Nano (nano-v3) client backed by Android AICore / ML Kit GenAI Prompt API.
 * Runs completely locally on supported devices with zero network calls and no API key.
 * All ML Kit classes are isolated inside {@link Api26Backend} and touched only on API 26+.
 */
public final class OnDeviceNanoClient {

    public static final String SCHEME = "ondevice://gemini-nano";
    public static final String DEFAULT_MODEL = "nano-v3";

    public static final int STATUS_UNKNOWN = -1;
    public static final int STATUS_UNAVAILABLE = 0;
    public static final int STATUS_DOWNLOADABLE = 1;
    public static final int STATUS_DOWNLOADING = 2;
    public static final int STATUS_AVAILABLE = 3;

    public static final int DEFAULT_MAX_OUTPUT_TOKENS = 1024;
    public static final int SUMMARY_MAX_OUTPUT_TOKENS = 256;
    public static final int COMPOSE_MAX_OUTPUT_TOKENS = 512;

    private static final int DEFAULT_TOKEN_LIMIT = 4096;
    private static final int MIN_INPUT_BUDGET = 1024;
    private static final int TOKEN_SAFETY_MARGIN = 128;
    private static final int MAX_NANO_HISTORY_TURNS = 6;
    private static final int MAX_IMAGE_SIDE = 512;
    private static final int STREAM_SYMBOLS_LIMIT = 8192;
    private static final long STATUS_TIMEOUT_SECONDS = 10;
    private static final long LIMIT_TIMEOUT_SECONDS = 5;
    private static final long WARMUP_TIMEOUT_SECONDS = 10;
    private static final long GENERATE_TIMEOUT_SECONDS = 90;
    private static final long BUSY_RETRY_DELAY_MS = 500;

    private static final ExecutorService NANO_EXECUTOR =
            Executors.newSingleThreadExecutor(r -> new Thread(r, "ai-nano"));
    private static final ExecutorService NANO_STATUS_EXECUTOR =
            Executors.newSingleThreadExecutor(r -> new Thread(r, "ai-nano-status"));

    private static final AtomicBoolean warmedUp = new AtomicBoolean(false);
    private static final AtomicInteger activeRequests = new AtomicInteger(0);

    private static volatile int cachedStatus = STATUS_UNKNOWN;
    private static volatile String cachedModelName = DEFAULT_MODEL;
    private static volatile String downloadProgress;
    private static volatile int cachedTokenLimit = DEFAULT_TOKEN_LIMIT;
    private static final AtomicBoolean statusRefreshing = new AtomicBoolean(false);
    private static final AtomicBoolean downloadInProgress = new AtomicBoolean(false);
    private static final AtomicBoolean downloadCancelRequested = new AtomicBoolean(false);
    private static final AtomicBoolean downloadCancelNotified = new AtomicBoolean(false);
    private static final AtomicBoolean trimCallbacksRegistered = new AtomicBoolean(false);

    private static final CopyOnWriteArrayList<NanoStateListener> listeners = new CopyOnWriteArrayList<>();

    public interface NanoStateListener {
        void onNanoStateChanged(int status, String modelName, String progress);

        default void onNanoDownloadCompleted(String modelName) {
        }

        default void onNanoDownloadFailed(String error) {
        }

        default void onNanoDownloadCancelled() {
        }
    }

    public interface NanoGenerationCallback extends GenerationCallback {
        default void onError(int code, String message, boolean fallbackEligible) {
            onError(code, message);
        }
    }

    public static final class NanoRequestHandle {
        private final AtomicBoolean cancelled;
        private final AtomicBoolean done = new AtomicBoolean(false);
        private volatile Runnable cancelAction;

        NanoRequestHandle(AtomicBoolean cancelled) {
            this.cancelled = cancelled != null ? cancelled : new AtomicBoolean(false);
        }

        void setCancelAction(Runnable action) {
            this.cancelAction = action;
            if (cancelled.get() && action != null) {
                action.run();
            }
        }

        void markDone() {
            done.set(true);
        }

        public boolean isDone() {
            return done.get();
        }

        public boolean isCancelled() {
            return cancelled.get();
        }

        public void cancel() {
            cancelled.set(true);
            done.set(true);
            Runnable action = cancelAction;
            if (action != null) {
                action.run();
            }
        }
    }

    private OnDeviceNanoClient() {
    }

    public static boolean isOnDevice(Service service) {
        if (service == null) {
            return false;
        }
        String url = service.getUrl();
        if (TextUtils.isEmpty(url)) {
            return false;
        }
        String normalized = url.trim().toLowerCase(Locale.ROOT);
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return SCHEME.equals(normalized);
    }

    public static int getCachedStatus() {
        return cachedStatus;
    }

    public static String getCachedModelName() {
        return cachedModelName;
    }

    public static String getDownloadProgress() {
        return downloadProgress;
    }

    public static boolean isDownloading() {
        if (Build.VERSION.SDK_INT < 26) {
            return false;
        }
        return downloadInProgress.get() || Api26Backend.isDownloadFutureActive() || cachedStatus == STATUS_DOWNLOADING;
    }

    /**
     * Non-blocking cached readiness check used by AiController.canUseAI().
     * Triggers an async status refresh on first call while using persisted state until checked.
     */
    public static boolean isReadyCached() {
        if (Build.VERSION.SDK_INT < 26) {
            cachedStatus = STATUS_UNAVAILABLE;
            return false;
        }
        int status = cachedStatus;
        if (status == STATUS_UNKNOWN) {
            refreshStatus();
            return AiConfig.getNanoAvailableCached();
        }
        return status == STATUS_AVAILABLE;
    }

    /**
     * Returns a localized user-facing reason when Nano is not ready.
     */
    public static String getUnavailableMessage() {
        if (Build.VERSION.SDK_INT < 26) {
            return LocaleController.getString(R.string.OEAiNanoRequiresAndroid8);
        }
        int status = cachedStatus;
        if (status == STATUS_DOWNLOADABLE) {
            return LocaleController.getString(R.string.OEAiNanoNotDownloaded);
        }
        if (status == STATUS_DOWNLOADING) {
            return LocaleController.getString(R.string.OEAiNanoStillDownloading);
        }
        return LocaleController.getString(R.string.OEAiNanoNotSupported);
    }

    public static void addListener(NanoStateListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public static void removeListener(NanoStateListener listener) {
        if (listener != null) {
            listeners.remove(listener);
        }
    }

    private static void notifyStateChanged() {
        final int status = cachedStatus;
        final String model = cachedModelName;
        final String progress = downloadProgress;
        AndroidUtilities.runOnUIThread(() -> {
            for (NanoStateListener listener : listeners) {
                try {
                    listener.onNanoStateChanged(status, model, progress);
                } catch (Throwable ignored) {
                }
            }
        });
    }

    private static void registerTrimCallbacks() {
        if (trimCallbacksRegistered.compareAndSet(false, true) && ApplicationLoader.applicationContext != null) {
            ApplicationLoader.applicationContext.registerComponentCallbacks(new ComponentCallbacks2() {
                @Override
                public void onTrimMemory(int level) {
                    OnDeviceNanoClient.onTrimMemory(level);
                }

                @Override
                public void onConfigurationChanged(Configuration newConfig) {
                }

                @Override
                public void onLowMemory() {
                    OnDeviceNanoClient.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL);
                }
            });
        }
    }

    /**
     * Releases the underlying AICore GenerativeModel and resets cached Binder state.
     */
    public static void close() {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        Api26Backend.close();
    }

    /**
     * Releases idle AICore Binder resources when the system signals memory pressure.
     */
    public static void onTrimMemory(int level) {
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW
                && activeRequests.get() <= 0
                && !isDownloading()) {
            close();
        }
    }

    /**
     * Non-blocking proactive model warmup to reduce time-to-first-token.
     */
    public static void warmup() {
        if (Build.VERSION.SDK_INT < 26 || !isReadyCached()) {
            return;
        }
        if (!warmedUp.compareAndSet(false, true)) {
            return;
        }
        NANO_EXECUTOR.execute(() -> {
            try {
                Api26Backend.warmup();
            } catch (Throwable t) {
                warmedUp.set(false);
                Api26Backend.resetOnDeadObject(t);
                FileLog.e("OnDeviceNanoClient.warmup failed", t);
            }
        });
    }

    public static void refreshStatus() {
        checkStatus(null);
    }

    public static void checkStatus(Utilities.Callback2<Integer, String> callback) {
        if (Build.VERSION.SDK_INT < 26) {
            cachedStatus = STATUS_UNAVAILABLE;
            cachedModelName = DEFAULT_MODEL;
            AiConfig.setNanoAvailableCached(false);
            notifyStateChanged();
            if (callback != null) {
                AndroidUtilities.runOnUIThread(() -> callback.run(STATUS_UNAVAILABLE, DEFAULT_MODEL));
            }
            return;
        }
        if (callback == null && !statusRefreshing.compareAndSet(false, true)) {
            return;
        }
        NANO_STATUS_EXECUTOR.execute(() -> Api26Backend.checkStatus(callback));
    }

    public static void startDownload() {
        if (Build.VERSION.SDK_INT < 26) {
            final String err = LocaleController.getString(R.string.OEAiNanoRequiresAndroid8);
            AndroidUtilities.runOnUIThread(() -> {
                for (NanoStateListener listener : listeners) {
                    listener.onNanoDownloadFailed(err);
                }
            });
            return;
        }
        if (isDownloading()) {
            return;
        }
        downloadInProgress.set(true);
        downloadCancelRequested.set(false);
        downloadCancelNotified.set(false);
        cachedStatus = STATUS_DOWNLOADING;
        downloadProgress = "0%";
        notifyStateChanged();
        NANO_STATUS_EXECUTOR.execute(Api26Backend::startDownload);
    }

    public static void cancelDownload() {
        downloadInProgress.set(false);
        downloadCancelRequested.set(true);
        downloadProgress = null;
        if (Build.VERSION.SDK_INT >= 26) {
            Api26Backend.cancelActiveDownload();
        }
        if (cachedStatus == STATUS_DOWNLOADING) {
            cachedStatus = STATUS_DOWNLOADABLE;
        }
        notifyStateChanged();
        refreshStatus();
        if (downloadCancelNotified.compareAndSet(false, true)) {
            AndroidUtilities.runOnUIThread(() -> {
                for (NanoStateListener listener : listeners) {
                    listener.onNanoDownloadCancelled();
                }
            });
        }
    }

    public static String buildPrompt(Role role, List<Message> messages) {
        StringBuilder sb = new StringBuilder();
        if (role != null && !TextUtils.isEmpty(role.getPrompt())) {
            sb.append(role.getPrompt().trim()).append("\n\n");
        }
        if (messages != null && !messages.isEmpty()) {
            List<Message> trimmed = trimNanoMessages(messages);
            if (trimmed.size() == 1 && !TextUtils.isEmpty(trimmed.get(0).content())) {
                sb.append(trimmed.get(0).content());
            } else {
                for (Message m : trimmed) {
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
                    sb.append(m.content().trim()).append("\n");
                }
                sb.append("Assistant:");
            }
        }
        return sb.toString().trim();
    }

    private static List<Message> trimNanoMessages(List<Message> messages) {
        ArrayList<Message> filtered = new ArrayList<>();
        for (Message m : messages) {
            if (m != null && (!TextUtils.isEmpty(m.content()) || (m.getImageData() != null && m.getImageData().length > 0))) {
                filtered.add(m);
            }
        }
        int maxMessages = MAX_NANO_HISTORY_TURNS * 2 + 1;
        if (filtered.size() > maxMessages) {
            filtered = new ArrayList<>(filtered.subList(filtered.size() - maxMessages, filtered.size()));
        }
        while (filtered.size() > 1 && "assistant".equalsIgnoreCase(filtered.get(0).role())) {
            filtered.remove(0);
        }
        return filtered;
    }

    public static NanoRequestHandle generate(
            Role role,
            List<Message> messages,
            boolean streaming,
            AtomicBoolean cancelled,
            GenerationCallback callback
    ) {
        return generate(role, messages, streaming, DEFAULT_MAX_OUTPUT_TOKENS, cancelled, callback);
    }

    public static NanoRequestHandle generate(
            Role role,
            List<Message> messages,
            boolean streaming,
            int maxOutputTokens,
            AtomicBoolean cancelled,
            GenerationCallback callback
    ) {
        final NanoRequestHandle handle = new NanoRequestHandle(cancelled);
        final List<Message> workingMessages = messages == null ? new ArrayList<>() : trimNanoMessages(messages);
        final byte[] attachedImage = findLatestImage(workingMessages);
        final String initialPrompt = buildPrompt(role, workingMessages);

        if (TextUtils.isEmpty(initialPrompt) && attachedImage == null) {
            notifyError(handle, callback, LocaleController.getString(R.string.OEAiNanoEmptyPrompt), false);
            return handle;
        }
        if (Build.VERSION.SDK_INT < 26) {
            notifyError(handle, callback, LocaleController.getString(R.string.OEAiNanoRequiresAndroid8), true);
            return handle;
        }

        final int effectiveMaxTokens = maxOutputTokens > 0 ? maxOutputTokens : DEFAULT_MAX_OUTPUT_TOKENS;
        final float clampedTemp = Math.max(0.0f, Math.min(1.0f, AiConfig.getTemperature() / 10.0f));

        NANO_EXECUTOR.execute(() -> Api26Backend.generate(
                handle, role, workingMessages, attachedImage, streaming, effectiveMaxTokens, clampedTemp, callback));
        return handle;
    }

    private static byte[] findLatestImage(List<Message> messages) {
        for (int i = messages.size() - 1; i >= 0; i--) {
            Message m = messages.get(i);
            if (m != null && m.getImageData() != null && m.getImageData().length > 0) {
                return m.getImageData();
            }
        }
        return null;
    }

    private static Bitmap decodeDownscaledBitmap(byte[] data, int maxSide) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return null;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = 1;
            while (bounds.outWidth / opts.inSampleSize > maxSide
                    || bounds.outHeight / opts.inSampleSize > maxSide) {
                opts.inSampleSize *= 2;
            }
            Bitmap bmp = BitmapFactory.decodeByteArray(data, 0, data.length, opts);
            if (bmp == null) {
                return null;
            }
            int w = bmp.getWidth();
            int h = bmp.getHeight();
            if (w > maxSide || h > maxSide) {
                float scale = Math.min((float) maxSide / w, (float) maxSide / h);
                int nw = Math.max(1, Math.round(w * scale));
                int nh = Math.max(1, Math.round(h * scale));
                Bitmap scaled = Bitmap.createScaledBitmap(bmp, nw, nh, true);
                if (scaled != bmp) {
                    bmp.recycle();
                }
                return scaled;
            }
            return bmp;
        } catch (Throwable t) {
            FileLog.e("OnDeviceNanoClient.decodeDownscaledBitmap failed", t);
            return null;
        }
    }

    private static boolean hasRunawayRepetition(StringBuilder acc) {
        int len = acc.length();
        if (len < 160) {
            return false;
        }
        String tail = acc.substring(len - 40, len);
        int prev = acc.lastIndexOf(tail, len - 80);
        if (prev < 0) {
            return false;
        }
        int prev2 = acc.lastIndexOf(tail, prev - 40);
        return prev2 >= 0;
    }

    private static void notifyThinking(NanoRequestHandle handle, GenerationCallback callback) {
        if (callback == null || handle.isCancelled()) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (!handle.isCancelled()) {
                callback.onThinking();
            }
        });
    }

    private static void notifyChunk(NanoRequestHandle handle, GenerationCallback callback, String chunk) {
        if (callback == null || handle.isCancelled()) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (!handle.isCancelled()) {
                callback.onChunk(chunk);
            }
        });
    }

    private static void notifyReasoning(NanoRequestHandle handle, GenerationCallback callback, String thought) {
        if (callback == null || handle.isCancelled()) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (!handle.isCancelled()) {
                callback.onReasoning(thought);
            }
        });
    }

    private static void notifyResponse(NanoRequestHandle handle, GenerationCallback callback,
                                       String text) {
        handle.markDone();
        if (callback == null || handle.isCancelled()) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (!handle.isCancelled()) {
                callback.onResponse(text);
            }
        });
    }

    private static void notifyError(NanoRequestHandle handle, GenerationCallback callback,
                                    String msg, boolean fallbackEligible) {
        handle.markDone();
        if (callback == null || handle.isCancelled()) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (!handle.isCancelled()) {
                if (callback instanceof NanoGenerationCallback) {
                    ((NanoGenerationCallback) callback).onError(0, msg, fallbackEligible);
                } else {
                    callback.onError(0, msg);
                }
            }
        });
    }

    /**
     * Isolates all ML Kit GenAI Prompt / Common classes so ART on API 24-25 never verifies them.
     */
    private static final class Api26Backend {

        private static final Object MODEL_LOCK = new Object();
        private static final Object DOWNLOAD_LOCK = new Object();
        private static volatile GenerativeModel rawModel;
        private static volatile GenerativeModelFutures sharedModel;
        private static volatile ListenableFuture<Void> activeDownloadFuture;

        private Api26Backend() {
        }

        static boolean isDownloadFutureActive() {
            ListenableFuture<Void> future = activeDownloadFuture;
            return future != null && !future.isDone();
        }

        static GenerativeModelFutures getModel() {
            registerTrimCallbacks();
            GenerativeModelFutures model = sharedModel;
            if (model == null) {
                synchronized (MODEL_LOCK) {
                    model = sharedModel;
                    if (model == null) {
                        rawModel = Generation.INSTANCE.getClient();
                        sharedModel = GenerativeModelFutures.from(rawModel);
                        warmedUp.set(false);
                        model = sharedModel;
                    }
                }
            }
            return model;
        }

        static void close() {
            synchronized (MODEL_LOCK) {
                GenerativeModel toClose = rawModel;
                rawModel = null;
                sharedModel = null;
                warmedUp.set(false);
                if (toClose != null) {
                    try {
                        toClose.close();
                    } catch (Throwable t) {
                        FileLog.e("OnDeviceNanoClient.close failed", t);
                    }
                }
            }
        }

        static boolean resetOnDeadObject(Throwable t) {
            Throwable cursor = t;
            int depth = 0;
            while (cursor != null && depth < 8) {
                if (cursor instanceof DeadObjectException || cursor instanceof RemoteException) {
                    FileLog.e("OnDeviceNanoClient: Binder died, resetting model", cursor);
                    close();
                    return true;
                }
                cursor = cursor.getCause();
                depth++;
            }
            return false;
        }

        static void warmup() throws Exception {
            getModel().warmup().get(WARMUP_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        }

        static int mapFeatureStatus(int featureStatus) {
            if (featureStatus == FeatureStatus.AVAILABLE) {
                return STATUS_AVAILABLE;
            }
            if (featureStatus == FeatureStatus.DOWNLOADING) {
                return STATUS_DOWNLOADING;
            }
            if (featureStatus == FeatureStatus.DOWNLOADABLE) {
                return STATUS_DOWNLOADABLE;
            }
            return STATUS_UNAVAILABLE;
        }

        static void checkStatus(Utilities.Callback2<Integer, String> callback) {
            int status = STATUS_UNAVAILABLE;
            String modelName = cachedModelName;
            try {
                GenerativeModelFutures model = getModel();
                Integer result = model.checkStatus().get(STATUS_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                if (result != null) {
                    status = mapFeatureStatus(result);
                }
                if (status == STATUS_AVAILABLE) {
                    try {
                        String base = model.getBaseModelName().get(LIMIT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                        if (!TextUtils.isEmpty(base)) {
                            modelName = base;
                        }
                    } catch (Throwable ignored) {
                    }
                    try {
                        Integer limit = model.getTokenLimit().get(LIMIT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                        if (limit != null && limit > 0) {
                            cachedTokenLimit = limit;
                        }
                    } catch (Throwable ignored) {
                    }
                }
            } catch (Throwable t) {
                resetOnDeadObject(t);
                FileLog.e("OnDeviceNanoClient.checkStatus failed", t);
                status = STATUS_UNAVAILABLE;
            } finally {
                statusRefreshing.set(false);
            }
            if ((downloadInProgress.get() || isDownloadFutureActive()) && status != STATUS_AVAILABLE) {
                status = STATUS_DOWNLOADING;
            }
            cachedStatus = status;
            AiConfig.setNanoAvailableCached(status == STATUS_AVAILABLE);
            if (!TextUtils.isEmpty(modelName)) {
                cachedModelName = modelName;
            }
            notifyStateChanged();
            if (callback != null) {
                final int finalStatus = cachedStatus;
                final String finalModel = cachedModelName;
                AndroidUtilities.runOnUIThread(() -> callback.run(finalStatus, finalModel));
            }
        }

        static void startDownload() {
            try {
                GenerativeModelFutures model = getModel();
                final long[] totalBytes = {0L};
                synchronized (DOWNLOAD_LOCK) {
                    if (downloadCancelRequested.get()) {
                        downloadInProgress.set(false);
                        return;
                    }
                    final AtomicReference<ListenableFuture<Void>> holder = new AtomicReference<>();
                    ListenableFuture<Void> future = model.download(new DownloadCallback() {
                        @Override
                        public void onDownloadStarted(long bytesToDownload) {
                            if (downloadCancelRequested.get()) {
                                return;
                            }
                            totalBytes[0] = bytesToDownload;
                            downloadProgress = bytesToDownload > 0
                                    ? String.format(Locale.US, "0 / %.0f MB", bytesToDownload / (1024f * 1024f))
                                    : "0%";
                            cachedStatus = STATUS_DOWNLOADING;
                            notifyStateChanged();
                        }

                        @Override
                        public void onDownloadProgress(long totalBytesDownloaded) {
                            if (downloadCancelRequested.get()) {
                                return;
                            }
                            if (totalBytes[0] > 0) {
                                int pct = (int) Math.min(100, (totalBytesDownloaded * 100L) / totalBytes[0]);
                                downloadProgress = pct + "%";
                            } else {
                                downloadProgress = String.format(Locale.US, "%.1f MB",
                                        totalBytesDownloaded / (1024f * 1024f));
                            }
                            cachedStatus = STATUS_DOWNLOADING;
                            notifyStateChanged();
                        }

                        @Override
                        public void onDownloadCompleted() {
                            downloadInProgress.set(false);
                            clearDownloadFuture(holder.get());
                            downloadProgress = null;
                            cachedStatus = STATUS_AVAILABLE;
                            AiConfig.setNanoAvailableCached(true);
                            notifyStateChanged();
                            refreshStatus();
                            final String name = cachedModelName;
                            AndroidUtilities.runOnUIThread(() -> {
                                for (NanoStateListener listener : listeners) {
                                    listener.onNanoDownloadCompleted(name);
                                }
                            });
                        }

                        @Override
                        public void onDownloadFailed(GenAiException e) {
                            downloadInProgress.set(false);
                            clearDownloadFuture(holder.get());
                            downloadProgress = null;
                            if (cachedStatus == STATUS_DOWNLOADING) {
                                cachedStatus = STATUS_DOWNLOADABLE;
                            }
                            if (downloadCancelRequested.get()
                                    || (e != null && e.getErrorCode() == GenAiException.ErrorCode.CANCELLED)) {
                                refreshStatus();
                                if (downloadCancelNotified.compareAndSet(false, true)) {
                                    AndroidUtilities.runOnUIThread(() -> {
                                        for (NanoStateListener listener : listeners) {
                                            listener.onNanoDownloadCancelled();
                                        }
                                    });
                                }
                                return;
                            }
                            final String err = mapGenAiError(e, LocaleController.getString(R.string.OEAiNanoDownloadFailed));
                            refreshStatus();
                            AndroidUtilities.runOnUIThread(() -> {
                                for (NanoStateListener listener : listeners) {
                                    listener.onNanoDownloadFailed(err);
                                }
                            });
                        }
                    });
                    holder.set(future);
                    if (!future.isDone()) {
                        activeDownloadFuture = future;
                    }
                    if (downloadCancelRequested.get()) {
                        downloadInProgress.set(false);
                        future.cancel(true);
                        clearDownloadFuture(future);
                    }
                }
            } catch (Throwable t) {
                downloadInProgress.set(false);
                synchronized (DOWNLOAD_LOCK) {
                    activeDownloadFuture = null;
                }
                downloadProgress = null;
                if (cachedStatus == STATUS_DOWNLOADING) {
                    cachedStatus = STATUS_DOWNLOADABLE;
                }
                resetOnDeadObject(t);
                FileLog.e("OnDeviceNanoClient.startDownload failed", t);
                final String err = mapThrowableError(t, LocaleController.getString(R.string.OEAiNanoDownloadFailed));
                refreshStatus();
                AndroidUtilities.runOnUIThread(() -> {
                    for (NanoStateListener listener : listeners) {
                        listener.onNanoDownloadFailed(err);
                    }
                });
            }
        }

        private static void clearDownloadFuture(ListenableFuture<Void> target) {
            synchronized (DOWNLOAD_LOCK) {
                if (target == null || activeDownloadFuture == target) {
                    activeDownloadFuture = null;
                }
            }
        }

        static void cancelActiveDownload() {
            ListenableFuture<Void> future;
            synchronized (DOWNLOAD_LOCK) {
                future = activeDownloadFuture;
                activeDownloadFuture = null;
            }
            if (future != null) {
                future.cancel(true);
            }
        }

        static void generate(
                NanoRequestHandle handle,
                Role role,
                List<Message> workingMessages,
                byte[] attachedImage,
                boolean streaming,
                int effectiveMaxTokens,
                float clampedTemp,
                GenerationCallback callback
        ) {
            if (handle.isCancelled()) {
                return;
            }
            activeRequests.incrementAndGet();
            Bitmap decodedBitmap = null;
            try {
                GenerativeModelFutures model = getModel();
                ListenableFuture<Integer> statusFuture = model.checkStatus();
                handle.setCancelAction(() -> statusFuture.cancel(true));
                Integer status = statusFuture.get(STATUS_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                if (handle.isCancelled()) {
                    return;
                }
                int resolvedStatus = status != null ? mapFeatureStatus(status) : STATUS_UNAVAILABLE;
                cachedStatus = resolvedStatus;
                AiConfig.setNanoAvailableCached(resolvedStatus == STATUS_AVAILABLE);
                if (resolvedStatus != STATUS_AVAILABLE) {
                    notifyError(handle, callback, getUnavailableMessage(), true);
                    return;
                }

                int tokenLimit = cachedTokenLimit;
                try {
                    ListenableFuture<Integer> limitFuture = model.getTokenLimit();
                    handle.setCancelAction(() -> limitFuture.cancel(true));
                    Integer queried = limitFuture.get(LIMIT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                    if (queried != null && queried > 0) {
                        tokenLimit = queried;
                        cachedTokenLimit = queried;
                    }
                } catch (Throwable ignored) {
                }
                if (handle.isCancelled()) {
                    return;
                }

                if (attachedImage != null) {
                    decodedBitmap = decodeDownscaledBitmap(attachedImage, MAX_IMAGE_SIDE);
                    if (decodedBitmap == null) {
                        notifyError(handle, callback,
                                LocaleController.getString(R.string.OEAiNanoErrImageUnsupported), true);
                        return;
                    }
                }

                int inputBudget = Math.max(MIN_INPUT_BUDGET, tokenLimit - effectiveMaxTokens - TOKEN_SAFETY_MARGIN);
                List<Message> fitMessages = new ArrayList<>(workingMessages);
                GenerateContentRequest request = buildContentRequest(
                        buildPrompt(role, fitMessages), decodedBitmap, clampedTemp, effectiveMaxTokens);

                // Count tokens and dynamically trim oldest history turns to fit Nano's context window.
                try {
                    while (true) {
                        if (handle.isCancelled()) {
                            return;
                        }
                        ListenableFuture<CountTokensResponse> countFuture = model.countTokens(request);
                        handle.setCancelAction(() -> countFuture.cancel(true));
                        CountTokensResponse countResp = countFuture.get(STATUS_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                        int tokens = countResp != null ? countResp.getTotalTokens() : 0;
                        if (tokens <= inputBudget) {
                            break;
                        }
                        if (fitMessages.size() > 1) {
                            fitMessages.remove(0);
                            while (fitMessages.size() > 1 && "assistant".equalsIgnoreCase(fitMessages.get(0).role())) {
                                fitMessages.remove(0);
                            }
                            request = buildContentRequest(
                                    buildPrompt(role, fitMessages), decodedBitmap, clampedTemp, effectiveMaxTokens);
                        } else {
                            notifyError(handle, callback,
                                    LocaleController.getString(R.string.OEAiNanoErrTooLarge), true);
                            return;
                        }
                    }
                } catch (CancellationException ce) {
                    return;
                } catch (Throwable countErr) {
                    if (isImageUnsupportedError(countErr)) {
                        notifyError(handle, callback,
                                LocaleController.getString(R.string.OEAiNanoErrImageUnsupported), true);
                        return;
                    }
                    FileLog.e("OnDeviceNanoClient.countTokens warning", countErr);
                }

                if (handle.isCancelled()) {
                    return;
                }

                for (int attempt = 0; attempt < 2; attempt++) {
                    final AtomicBoolean emittedVisible = new AtomicBoolean(false);
                    try {
                        executeRequest(model, handle, request, streaming, emittedVisible, callback);
                        return;
                    } catch (CancellationException ce) {
                        return;
                    } catch (Throwable t) {
                        if (attempt == 0 && !emittedVisible.get() && !handle.isCancelled() && isBusyError(t)) {
                            try {
                                Thread.sleep(BUSY_RETRY_DELAY_MS);
                            } catch (InterruptedException ie) {
                                Thread.currentThread().interrupt();
                                return;
                            }
                            if (!handle.isCancelled()) {
                                continue;
                            }
                            return;
                        }
                        throw t;
                    }
                }
            } catch (CancellationException ce) {
                // Request was cancelled; suppress all callbacks.
            } catch (TimeoutException te) {
                if (handle.isCancelled()) {
                    return;
                }
                FileLog.e("OnDeviceNanoClient.generate timed out", te);
                close();
                notifyError(handle, callback, LocaleController.getString(R.string.OEAiFailed), true);
            } catch (Throwable t) {
                resetOnDeadObject(t);
                if (handle.isCancelled()) {
                    return;
                }
                FileLog.e("OnDeviceNanoClient.generate failed", t);
                boolean fallbackEligible = isFallbackEligible(t) || (attachedImage != null && isImageUnsupportedError(t));
                String fallbackMsg = attachedImage != null && isImageUnsupportedError(t)
                        ? LocaleController.getString(R.string.OEAiNanoErrImageUnsupported)
                        : mapThrowableError(t, LocaleController.getString(R.string.OEAiFailed));
                notifyError(handle, callback, fallbackMsg, fallbackEligible);
            } finally {
                handle.markDone();
                activeRequests.decrementAndGet();
                if (decodedBitmap != null && !decodedBitmap.isRecycled()) {
                    decodedBitmap.recycle();
                }
            }
        }

        private static void executeRequest(
                GenerativeModelFutures model,
                NanoRequestHandle handle,
                GenerateContentRequest request,
                boolean streaming,
                AtomicBoolean emittedVisible,
                GenerationCallback callback
        ) throws Exception {
            if (streaming) {
                final ReasoningFilter filter = new ReasoningFilter();
                final StringBuilder acc = new StringBuilder();
                final AtomicBoolean thinkingReported = new AtomicBoolean(false);
                final AtomicBoolean lengthCapped = new AtomicBoolean(false);
                final ListenableFuture<?>[] genRef = new ListenableFuture<?>[1];

                ListenableFuture<GenerateContentResponse> genFuture = model.generateContent(request, new StreamingCallback() {
                    @Override
                    public void onNewText(String text) {
                        if (handle.isCancelled() || lengthCapped.get() || TextUtils.isEmpty(text)) {
                            return;
                        }
                        String visible = filter.filter(text);
                        if (filter.consumeReasoningSignal() && thinkingReported.compareAndSet(false, true)) {
                            notifyThinking(handle, callback);
                        }
                        String thought = filter.consumeReasoning();
                        if (!TextUtils.isEmpty(thought)) {
                            notifyReasoning(handle, callback, thought);
                        }
                        if (TextUtils.isEmpty(visible)) {
                            return;
                        }
                        acc.append(visible);
                        if (acc.length() >= STREAM_SYMBOLS_LIMIT || hasRunawayRepetition(acc)) {
                            lengthCapped.set(true);
                            ListenableFuture<?> f = genRef[0];
                            if (f != null) {
                                f.cancel(true);
                            }
                            return;
                        }
                        emittedVisible.set(true);
                        notifyChunk(handle, callback, visible);
                    }

                    @Override
                    public void onNewThought(String thought) {
                        if (handle.isCancelled() || TextUtils.isEmpty(thought)) {
                            return;
                        }
                        if (thinkingReported.compareAndSet(false, true)) {
                            notifyThinking(handle, callback);
                        }
                        notifyReasoning(handle, callback, thought);
                    }

                    @Override
                    public void onNewFunctionCall(FunctionCall functionCall) {
                    }
                });
                genRef[0] = genFuture;
                handle.setCancelAction(() -> genFuture.cancel(true));

                GenerateContentResponse resp = null;
                try {
                    resp = genFuture.get(GENERATE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                } catch (CancellationException ce) {
                    if (handle.isCancelled() || !lengthCapped.get()) {
                        throw ce;
                    }
                } catch (TimeoutException te) {
                    genFuture.cancel(true);
                    throw te;
                }

                if (handle.isCancelled()) {
                    return;
                }
                String tail = filter.flush();
                if (!TextUtils.isEmpty(tail)) {
                    acc.append(tail);
                    if (!lengthCapped.get()) {
                        emittedVisible.set(true);
                        notifyChunk(handle, callback, tail);
                    }
                }
                String finalText;
                if (acc.length() > 0) {
                    finalText = acc.toString();
                } else {
                    String raw = extractText(resp);
                    ReasoningFilter fallbackFilter = new ReasoningFilter();
                    finalText = fallbackFilter.filter(raw) + fallbackFilter.flush();
                }
                notifyResponse(handle, callback, finalText);
            } else {
                ListenableFuture<GenerateContentResponse> genFuture = model.generateContent(request);
                handle.setCancelAction(() -> genFuture.cancel(true));
                GenerateContentResponse resp;
                try {
                    resp = genFuture.get(GENERATE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                } catch (TimeoutException te) {
                    genFuture.cancel(true);
                    throw te;
                }
                if (handle.isCancelled()) {
                    return;
                }
                String raw = extractText(resp);
                ReasoningFilter filter = new ReasoningFilter();
                String finalText = filter.filter(raw) + filter.flush();
                notifyResponse(handle, callback, finalText);
            }
        }

        private static GenerateContentRequest buildContentRequest(
                String prompt, Bitmap bitmap, float temperature, int maxOutputTokens) {
            String safePrompt = TextUtils.isEmpty(prompt) ? "Describe this image." : prompt;
            GenerateContentRequest.Builder builder = bitmap != null
                    ? new GenerateContentRequest.Builder(new ImagePart(bitmap), new TextPart(safePrompt))
                    : new GenerateContentRequest.Builder(new TextPart(safePrompt));
            builder.setTemperature(temperature);
            builder.setMaxOutputTokens(maxOutputTokens);
            return builder.build();
        }

        private static GenAiException findGenAiException(Throwable t) {
            Throwable cursor = t;
            int depth = 0;
            while (cursor != null && depth < 8) {
                if (cursor instanceof GenAiException) {
                    return (GenAiException) cursor;
                }
                cursor = cursor.getCause();
                depth++;
            }
            return null;
        }

        private static boolean isBusyError(Throwable t) {
            GenAiException gae = findGenAiException(t);
            return gae != null && gae.getErrorCode() == GenAiException.ErrorCode.BUSY;
        }

        private static boolean isImageUnsupportedError(Throwable t) {
            GenAiException gae = findGenAiException(t);
            if (gae != null) {
                int code = gae.getErrorCode();
                return code == GenAiException.ErrorCode.INVALID_INPUT_IMAGE
                        || code == GenAiException.ErrorCode.NOT_SUPPORTED;
            }
            return false;
        }

        private static boolean isFallbackEligible(Throwable t) {
            GenAiException gae = findGenAiException(t);
            if (gae == null) {
                return true;
            }
            int code = gae.getErrorCode();
            switch (code) {
                case GenAiException.ErrorCode.REQUEST_TOO_LARGE:
                case GenAiException.ErrorCode.BUSY:
                case GenAiException.ErrorCode.BACKGROUND_USE_BLOCKED:
                case GenAiException.ErrorCode.PER_APP_BATTERY_USE_QUOTA_EXCEEDED:
                case GenAiException.ErrorCode.NOT_AVAILABLE:
                case GenAiException.ErrorCode.NOT_SUPPORTED:
                case GenAiException.ErrorCode.AICORE_INCOMPATIBLE:
                case GenAiException.ErrorCode.NEEDS_SYSTEM_UPDATE:
                case GenAiException.ErrorCode.INVALID_INPUT_IMAGE:
                    return true;
                default:
                    return false;
            }
        }

        private static String mapThrowableError(Throwable t, String defaultMessage) {
            GenAiException gae = findGenAiException(t);
            if (gae != null) {
                return mapGenAiError(gae, defaultMessage);
            }
            Throwable cause = t != null && t.getCause() != null ? t.getCause() : t;
            if (cause != null && !TextUtils.isEmpty(cause.getMessage())) {
                return cause.getMessage();
            }
            return defaultMessage;
        }

        private static String mapGenAiError(GenAiException e, String defaultMessage) {
            if (e == null) {
                return defaultMessage;
            }
            switch (e.getErrorCode()) {
                case GenAiException.ErrorCode.REQUEST_TOO_LARGE:
                    return LocaleController.getString(R.string.OEAiNanoErrTooLarge);
                case GenAiException.ErrorCode.BUSY:
                    return LocaleController.getString(R.string.OEAiNanoErrBusy);
                case GenAiException.ErrorCode.BACKGROUND_USE_BLOCKED:
                    return LocaleController.getString(R.string.OEAiNanoErrBackground);
                case GenAiException.ErrorCode.PER_APP_BATTERY_USE_QUOTA_EXCEEDED:
                    return LocaleController.getString(R.string.OEAiNanoErrBatteryQuota);
                case GenAiException.ErrorCode.NOT_ENOUGH_DISK_SPACE:
                    return LocaleController.getString(R.string.OEAiNanoErrNoSpace);
                case GenAiException.ErrorCode.INVALID_INPUT_IMAGE:
                    return LocaleController.getString(R.string.OEAiNanoErrImageUnsupported);
                case GenAiException.ErrorCode.NOT_AVAILABLE:
                case GenAiException.ErrorCode.NOT_SUPPORTED:
                case GenAiException.ErrorCode.AICORE_INCOMPATIBLE:
                case GenAiException.ErrorCode.NEEDS_SYSTEM_UPDATE:
                    return LocaleController.getString(R.string.OEAiNanoNotSupported);
                default:
                    return !TextUtils.isEmpty(e.getMessage()) ? e.getMessage() : defaultMessage;
            }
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
}
