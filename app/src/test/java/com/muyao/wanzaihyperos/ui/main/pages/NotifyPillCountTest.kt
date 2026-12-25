package com.muyao.wanzaihyperos.ui.main.pages

import com.muyao.wanzaihyperos.ui.SourceScan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * #58 第 5 条「消息：黑 tab + 大白卡，应为小胶囊 + hairline 行」的守卫。
 *
 * ## 这条测试在防什么
 *
 * 板上筛选胶囊 `.chip .n{opacity:.62}` —— 计数比标签淡一档，因为计数字会变、标签不变。
 * 曾经的实现把标签和计数拼成一个字符串塞进同一个 Text（`pillLabel(fixed, n) = fixed + " " + n`），
 * 于是这层信息整个丢了：屏幕上看不出哪个是名字哪个是数。
 *
 * 判据只有一条硬的：**计数必须是自己的一个 Text，而且带弱化**。谁把两者再拼回去，这里就红。
 */
class NotifyPillCountTest {

    private val path = "main/ui/main/pages/NotifySectionPage.kt"

    private fun source(): String {
        val hit = SourceScan.sources().firstOrNull { it.first == path }
        assertTrue("扫不到 " + path + " —— 扫描器坏了，这条判据形同虚设", hit != null)
        return hit!!.second
    }

    /** 括号配平地切出某个函数的函数体（用来只看 NotifyFilterLabel 自己）。 */
    private fun bodyOf(src: String, signature: String): String {
        val start = src.indexOf(signature)
        assertTrue("找不到 " + signature + " —— 这条判据就失效了", start >= 0)
        var i = src.indexOf('{', start)
        var depth = 0
        var inString = false
        while (i < src.length) {
            val c = src[i]
            if (inString) {
                if (c == '\\') { i += 2; continue }
                if (c == '"') inString = false
            } else {
                when (c) {
                    '"' -> inString = true
                    '{' -> depth += 1
                    '}' -> {
                        depth -= 1
                        if (depth == 0) return src.substring(start, i + 1)
                    }
                }
            }
            i += 1
        }
        throw AssertionError("函数体没闭合：" + signature)
    }

    @Test
    fun `筛选胶囊只显示标签无计数后缀`() {
        val body = bodyOf(source(), "private fun NotifyFilterLabel(")
        val sig = body.substringBefore("{")
        assertTrue("过滤标签不应再接收计数参数：" + sig, "count" !in sig)
        assertTrue("过滤标签只渲染 label", "Text(text = label" in body)
        assertTrue("不应再画破折号计数", "—" !in body)
    }

    @Test
    fun `不许再把标签和计数拼成一个字符串`() {
        val src = source()
        assertEquals("又出现了 pillLabel 拼接（标签与计数必须各是一个 Text）：" + src.contains("pillLabel"),
            false, src.contains("pillLabel"))
        val body = bodyOf(src, "private fun NotifyFilters(")
        assertTrue(body.contains("ScheduleNoticeSelector("))
        assertTrue(body.contains("itemContent ="))
        assertTrue(body.contains("NotifyFilterLabel(label = items.first { it.first == id }.second)"))
        assertEquals(3, Regex("[1-4] to ").findAll(body).count())
    }

}