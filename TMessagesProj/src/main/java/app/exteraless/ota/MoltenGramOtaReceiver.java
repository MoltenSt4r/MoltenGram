package app.exteraless.ota;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

public class MoltenGramOtaReceiver extends BroadcastReceiver {

    public static final String ACTION_CHECK_UPDATES = "app.exteraless.ota.ACTION_CHECK_UPDATES";
    public static final String ACTION_PAUSE_DOWNLOAD = "app.exteraless.ota.ACTION_PAUSE_DOWNLOAD";
    public static final String ACTION_RESUME_DOWNLOAD = "app.exteraless.ota.ACTION_RESUME_DOWNLOAD";
    public static final String ACTION_CANCEL_DOWNLOAD = "app.exteraless.ota.ACTION_CANCEL_DOWNLOAD";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }
        String action = intent.getAction();
        FileLog.d("MoltenGramOtaReceiver: onReceive " + action);
        try {
            ApplicationLoader.postInitApplication();
            MoltenGramOtaManager ota = MoltenGramOtaManager.getInstance();
            if (ACTION_PAUSE_DOWNLOAD.equals(action)) {
                ota.pauseDownload();
                return;
            }
            if (ACTION_RESUME_DOWNLOAD.equals(action)) {
                ota.resumeDownload();
                return;
            }
            if (ACTION_CANCEL_DOWNLOAD.equals(action)) {
                ota.cancelDownload();
                return;
            }
            ota.schedulePeriodicCheck();
            if (ota.isOtaEnabled()) {
                ota.checkUpdatesInBackground(true);
            }
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }
}
