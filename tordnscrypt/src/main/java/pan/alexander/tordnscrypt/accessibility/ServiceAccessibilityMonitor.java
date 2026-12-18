/*
    This file is part of InviZible Pro.

    InviZible Pro is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    InviZible Pro is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with InviZible Pro.  If not, see <http://www.gnu.org/licenses/>.

    Copyright 2019-2026 by Garmatin Oleksandr invizible.soft@gmail.com
 */

package pan.alexander.tordnscrypt.accessibility;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.PowerManager;
import android.view.accessibility.AccessibilityEvent;

import pan.alexander.tordnscrypt.modules.ModulesAux;
import pan.alexander.tordnscrypt.modules.ModulesServiceActions;
import pan.alexander.tordnscrypt.utils.wakelock.WakeLocksManager;

public class ServiceAccessibilityMonitor extends AccessibilityService {

    private static final String TAG = "ServiceAccessibilityMonitor";
    private static volatile ServiceAccessibilityMonitor instance;
    private static PowerManager.WakeLock powerWakeLock;

    public static ServiceAccessibilityMonitor getInstance() {
        return instance;
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        acquireWakeLock();
        setServiceInfo();
    }

    @Override
    public boolean onUnbind(Intent intent) {
        instance = null;
        releaseWakeLock();
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        instance = null;
        releaseWakeLock();
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) {
            return;
        }

        int eventType = event.getEventType();

        // Saat jendela berubah (misalnya dialog VPN hilang karena sistem mematikan service)
        if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                || eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {

            // Cek apakah service modules masih berjalan; jika tidak, coba pulihkan
            ModulesAux.recoverService(this);
        }
    }

    @Override
    public void onInterrupt() {
        // Tidak ada tindakan yang diperlukan saat terganggu
    }

    private void setServiceInfo() {
        AccessibilityServiceInfo info = new AccessibilityServiceInfo();
        info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                | AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED;
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
        info.flags = AccessibilityServiceInfo.DEFAULT;
        info.notificationTimeout = 100;
        setServiceInfo(info);
    }

    @SuppressLint("InvalidWakeLockTag")
    private void acquireWakeLock() {
        if (powerWakeLock == null) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm != null) {
                powerWakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, TAG);
                powerWakeLock.acquire();
            }
        }
    }

    private void releaseWakeLock() {
        if (powerWakeLock != null && powerWakeLock.isHeld()) {
            powerWakeLock.release();
            powerWakeLock = null;
        }
    }

    public static void stopMonitor() {
        if (instance != null) {
            instance.releaseWakeLock();
            instance = null;
        }
    }
}
