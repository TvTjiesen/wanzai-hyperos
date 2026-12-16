package com.muyao.wanzaihyperos.dev

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import top.yukonga.miuix.kmp.basic.Text
import com.muyao.wanzaihyperos.ui.design.ai.HomeHeroMotion
import com.muyao.wanzaihyperos.app.AppGraph
import com.muyao.wanzaihyperos.data.AppearanceSettings
import com.muyao.wanzaihyperos.data.UiPrefs
import com.muyao.wanzaihyperos.ui.design.MotionFlags
import com.muyao.wanzaihyperos.ui.design.LocalMotionPreview
import com.muyao.wanzaihyperos.ui.design.ai.AiBall
import com.muyao.wanzaihyperos.ui.design.ai.AiBallState
import com.muyao.wanzaihyperos.ui.design.motion.MotionSceneController
import com.muyao.wanzaihyperos.ui.design.liquid.LocalPageActive
import com.muyao.wanzaihyperos.ui.AppThemeMode
import com.muyao.wanzaihyperos.ui.WanzaiTheme
import com.muyao.wanzaihyperos.ui.main.pages.AppearancePage
import com.muyao.wanzaihyperos.ui.main.pages.HomeLayoutPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.withContext
import java.io.File

/** Device-capable debug entry. All repositories and writable UI assets use a separate namespace. */
class UiRepairLabActivity : ComponentActivity() {
    private var isolatedGraph: AppGraph? = null
    var editorClosed by mutableStateOf(false)
        private set
    var statusScene: MotionSceneController? = null
        private set
    var pageActive by mutableStateOf(true)
    var animationsEnabled by mutableStateOf(true)
    var ballBounds: android.graphics.Rect? = null
        private set
    var dateBounds: android.graphics.Rect? = null
        private set
    var cardBounds: android.graphics.Rect? = null
        private set
    private var heroMotion by mutableStateOf(HomeHeroMotion.Zero)
    var heroMotionX by mutableStateOf(0f)
        private set
    var heroMotionY by mutableStateOf(0f)
        private set
    var heroContact by mutableStateOf(0f)
        private set
    @Volatile var ready = false
        private set

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(UiRepairContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        check(Application.getProcessName() == "com.muyao.wanzaihyperos:ui_repair_lab")
        enableEdgeToEdge()
        // This activity runs in :ui_repair_lab, and UiRepairContext redirects all
        // preferences/files to the disposable lab namespace. Never load or write
        // the production UiPrefs store from the lab process.
        UiPrefs.load(baseContext)
        UiPrefs.applyAppearance(AppearanceSettings(theme = "Light"))
        val screen = intent.getStringExtra("screen") ?: "appearance"
        setContent {
            var graph by remember { mutableStateOf<AppGraph?>(null) }
            LaunchedEffect(Unit) {
                graph = withContext(Dispatchers.IO) {
                    // Keep the account singleton untouched. This seam is debug-only and fails loudly if renamed.
                    AppGraph.Companion::class.java.getDeclaredMethod("build", Context::class.java)
                        .apply { isAccessible = true }.invoke(AppGraph.Companion, baseContext) as AppGraph
                }
                isolatedGraph = graph
                ready = true
            }
            WanzaiTheme(AppThemeMode.valueOf(UiPrefs.themeModeName)) {
                Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                    if (!editorClosed) graph?.let { offline ->
                        when (screen) {
                             "editor" -> HomeLayoutPage(offline, onClose = { editorClosed = true })
                            "feedback" -> {
                                val scene = remember { MotionSceneController() }
                                SideEffect { statusScene = scene }
                                CompositionLocalProvider(
                                    LocalMotionPreview provides MotionFlags(animationsEnabled = animationsEnabled),
                                    LocalPageActive provides pageActive,
                                ) {
                                    if (pageActive) Box(
                                        Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.White),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                         Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 56.dp).onGloballyPositioned { c -> val r = c.boundsInWindow(); dateBounds = android.graphics.Rect(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt()) }
                                            .graphicsLayer { translationX = heroMotion.dateXPx; translationY = heroMotion.dateYPx }) {
                                            Text("离线首页视觉样板", color = androidx.compose.ui.graphics.Color(0xFF202020), fontSize = 22.sp)
                                        }
                                        Box(Modifier.align(Alignment.CenterStart).padding(start = 0.dp)
                                            .graphicsLayer { translationX = heroMotion.liftPx }) {
                                            AiBall(
                                                state = AiBallState.Idle,
                                                stateDescription = "Offline status",
                                                presentation = null,
                                                statusTipScene = scene,
                                                onMotion = { offset, contact ->
                                                    heroMotion = HomeHeroMotion.fromPx(offset.x, offset.y, contact, density = resources.displayMetrics.density,
                                                        enabled = pageActive, canMove = animationsEnabled)
                                                    heroMotionX = offset.x
                                                    heroMotionY = offset.y
                                                    heroContact = contact
                                                },
                                                modifier = Modifier.onGloballyPositioned { coordinates ->
                                                    val rect = coordinates.boundsInWindow()
                                                    ballBounds = android.graphics.Rect(rect.left.toInt(), rect.top.toInt(), rect.right.toInt(), rect.bottom.toInt())
                                                },
                                            )
                                        }
                                         Box(Modifier.align(Alignment.CenterStart).padding(start = 112.dp, top = 104.dp).onGloballyPositioned { c -> val r = c.boundsInWindow(); cardBounds = android.graphics.Rect(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt()) }
                                            .graphicsLayer { translationX = heroMotion.cardXPx; translationY = heroMotion.cardYPx }
                                            .fillMaxWidth().padding(end = 24.dp).clip(RoundedCornerShape(28.dp))
                                            .background(androidx.compose.ui.graphics.Color(0xFFF3F0E8)).padding(18.dp)) {
                                            Text("状态反馈样板 · 仅用于离线动效验收", color = androidx.compose.ui.graphics.Color(0xFF252525), fontSize = 14.sp)
                                        }
                                    }
                                }
                            }
                            else -> AppearancePage(onClose = { finish() }, graph = offline,
                                themeMode = AppThemeMode.valueOf(UiPrefs.themeModeName))
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        isolatedGraph?.ioScope?.cancel()
        // The test-only reducer never persists fixture overrides across isolated activities.
        UiPrefs.applyAppearance(AppearanceSettings(theme = "Light"), persistSynchronously = true)
        super.onDestroy()
    }
}

private class UiRepairContext(base: Context) : ContextWrapper(base) {
    val realApplication: Context = base.applicationContext
    private val root get() = File(realApplication.cacheDir, "ui-repair-lab").apply { mkdirs() }
    override fun getApplicationContext(): Context = this
    override fun getFilesDir(): File = File(root, "files").apply { mkdirs() }
    override fun getCacheDir(): File = File(root, "cache").apply { mkdirs() }
    override fun getNoBackupFilesDir(): File = File(root, "no-backup").apply { mkdirs() }
    override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
        realApplication.getSharedPreferences("ui_repair_lab_$name", mode)
}
