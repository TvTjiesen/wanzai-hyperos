package com.muyao.wanzaihyperos.ui.home

import android.app.Application
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.muyao.wanzaihyperos.dev.UiRepairLabActivity
import java.util.concurrent.atomic.AtomicReference

internal fun launchUiRepair(screen: String): UiRepairLabActivity {
    check(Application.getProcessName() == UiRepairAndroidJUnitRunner.LAB_PROCESS)
    require(screen in setOf("appearance", "editor", "feedback"))
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    instrumentation.uiAutomation.executeShellCommand(
        "am start -n com.muyao.wanzaihyperos/.dev.UiRepairLabActivity --es screen $screen"
    ).use { descriptor -> android.os.ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { it.readBytes() } }
    val activity = AtomicReference<UiRepairLabActivity?>()
    val deadline = SystemClock.uptimeMillis() + 20_000
    while (SystemClock.uptimeMillis() < deadline) {
        instrumentation.runOnMainSync {
            activity.set(ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<UiRepairLabActivity>().firstOrNull())
        }
        activity.get()?.let { return it }
        SystemClock.sleep(25)
    }
    error("Shell launch did not resume the isolated UI repair activity")
}
