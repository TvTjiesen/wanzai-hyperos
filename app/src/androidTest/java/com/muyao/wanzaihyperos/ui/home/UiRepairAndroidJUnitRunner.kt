package com.muyao.wanzaihyperos.ui.home

import android.app.Application
import android.os.Bundle
import androidx.test.runner.AndroidJUnitRunner

/** Dedicated secondary-process runner; never use the account/keystore suite in this namespace. */
class UiRepairAndroidJUnitRunner : AndroidJUnitRunner() {
    override fun onCreate(arguments: Bundle) {
        check(Application.getProcessName() == LAB_PROCESS) {
            "UI repair instrumentation must run only in its isolated lab process"
        }
        val requested = arguments.getString("class")
        val requestedClass = requested?.substringBefore('#')
        require(requestedClass == null || requestedClass == TEST_CLASS ||
            requestedClass == WALLPAPER_TEST_CLASS || requestedClass == EXIF_TEST_CLASS) {
            "UI repair runner accepts only the offline device UI suites"
        }
        arguments.putString("class", requested ?: TEST_CLASS)
        arguments.putString("targetProcess", LAB_PROCESS)
        super.onCreate(arguments)
    }

    companion object {
        const val LAB_PROCESS = "com.muyao.wanzaihyperos:ui_repair_lab"
        const val TEST_CLASS = "com.muyao.wanzaihyperos.ui.home.UiRepairDeviceTest"
        private const val WALLPAPER_TEST_CLASS = "com.muyao.wanzaihyperos.ui.home.UiRepairWallpaperDeviceTest"
        private const val EXIF_TEST_CLASS = "com.muyao.wanzaihyperos.ui.home.WallpaperExifDecodeTest"
    }
}
