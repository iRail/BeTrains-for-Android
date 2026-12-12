package tof.cv.mpp;

import android.app.Application;
import android.util.Log;

public class MyApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Dynamic (wallpaper) colours are intentionally not applied: the app uses
        // its own static M3 scheme (see values/colors.xml).

        // Catch the known Ion/AndroidAsync "double connect callback" SSL race
        // condition.
        // Ion 3.1.0 is unmaintained and this bug cannot be fixed upstream.
        final Thread.UncaughtExceptionHandler defaultHandler = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            if (throwable instanceof AssertionError
                    && throwable.getMessage() != null
                    && throwable.getMessage().contains("double connect callback")) {
                Log.e("MyApplication", "Caught known Ion SSL bug, ignoring", throwable);
                return; // swallow — the request simply fails silently
            }
            // Forward everything else (including to Crashlytics)
            if (defaultHandler != null) {
                defaultHandler.uncaughtException(thread, throwable);
            }
        });
    }
}
