package com.limvo.fileobserver;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.support.test.InstrumentationRegistry;
import android.support.test.runner.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class MonitorWiringTest {
    @Test public void launcherAndBothMonitorServicesAreRegistered() throws Exception {
        Context app = InstrumentationRegistry.getTargetContext();
        PackageManager packages = app.getPackageManager();
        Intent launcher = packages.getLaunchIntentForPackage("com.limvo.fileobserver");
        assertNotNull(launcher);
        assertEquals(LaunchActivity.class.getName(), launcher.getComponent().getClassName());
        for (Class<?> type : new Class<?>[]{FileObserverService.class, AppMonitoringService.class}) {
            assertNotNull(packages.getServiceInfo(new android.content.ComponentName(app, type), 0));
        }
    }
}
