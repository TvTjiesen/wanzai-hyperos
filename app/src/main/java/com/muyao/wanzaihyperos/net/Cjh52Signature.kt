package com.muyao.wanzaihyperos.net

import java.security.MessageDigest
import java.util.concurrent.ThreadLocalRandom

/**
 * CJH52 的請求簽名（`X-BD` / `X-XW` / `X-QW`）。
 *
 * ### 算法從哪來（2026-12-25 核對 `umi.48becfea.js` 逐字實證）
 *
 * ```js
 * // 57735 = CryptoJS.SHA256, 99045 = CryptoJS.SHA512
 * K = function(path, body, appCode) {
 *   var Et = "$4holys**t";                       // 公開硬編碼鹽
 *   var Lr = Date.now();                          // 毫秒時間戳
 *   var Hr = body ? JSON.stringify(body) : "{}";
 *   var Vr = SHA256(Hr).toString();               // body 的 SHA-256（hex）
 *   var dn = nanoid(16);                          // 16 位隨機（字母）
 *   var La = SHA512(Et + appCode + Vr + dn.substring(3,11) + Lr + path).toString();
 *   return { "X-BD": dn, "X-XW": String(Lr), "X-QW": La };
 * }
 * ```
 *
 * ### 為什麼必須同時用 SHA-256 與 SHA-512
 *
 * 舊版誤用雙 MD5，導致 `/dapi/v2/activity/...`（講座 / 活動 / 勞動）全部被網關
 * 攔截並回傳 HTTP 403 `{"code":403,"msg":"访问受限"}`。改回 SHA-256(body) + SHA-512(X-QW)
 * 後實測立即恢復 HTTP 200（`find_lectures` 直接返回 `code:200, total:2704`）。
 *
 * ### 不做什麼
 *
 * 不把它當成「安全機制」：鹽是**公開**的（就在 bundle 裡），
 * 任何人都能算出同樣的簽名。它只是服務端的一個校驗步驟，不是加密。
 */
object Cjh52Signature {

    /** bundle 裡硬編碼的鹽。**公開值**，不是秘密。 */
    private const val SALT = "\$4holys**t"

    /**
     * nonce 的字符集：[A-Za-z]（52 個）。
     *
     * 逐字對應 bundle 的 `Ke` 函式默認字符集
     * `"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"`。
     */
    private const val NONCE_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"

    /** nonce 長度：bundle 裡調 `zs(16)`。 */
    private const val NONCE_LEN = 16

    /** nonce 用於簽名的切片：`dn.substring(3, 11)`。 */
    private const val NONCE_SLICE_FROM = 3
    private const val NONCE_SLICE_TO = 11

    data class Headers(val xBd: String, val xXw: String, val xQw: String) {
        fun asMap(): Map<String, String> = mapOf("X-BD" to xBd, "X-XW" to xXw, "X-QW" to xQw)
    }

    /**
     * 算出一次請求要帶的三個簽名頭。
     *
     * @param path 請求路徑（bundle 裡傳的就是它，如 `/dapi/v2/...`）
     * @param bodyJson 請求體的 **JSON 字串**（必須與實際發出的位元組一致，
     *   否則 md5 對不上）。null 或空 → 用 `{}`
     * @param appCode 租戶碼（學生端實測為 `"6"`）
     * @param timestampMillis 毫秒時間戳。由呼叫方傳入（本物件不讀時鐘，
     *   這樣單測可重現）。
     * @param nonce 16 位隨機字串。由呼叫方傳入（同樣為了可測）。
     */
    fun sign(
        path: String,
        bodyJson: String?,
        appCode: String,
        timestampMillis: Long,
        nonce: String,
    ): Headers {
        val body = bodyJson?.takeIf { it.isNotEmpty() } ?: "{}"
        val bodyHash = digestHex("SHA-256", body)
        val slice = if (nonce.length >= NONCE_SLICE_TO) {
            nonce.substring(NONCE_SLICE_FROM, NONCE_SLICE_TO)
        } else {
            // nonce 太短時退化：取能取的部分（真實場景不會發生，但別拋）。
            nonce.drop(NONCE_SLICE_FROM)
        }
        val qw = digestHex("SHA-512", SALT + appCode + bodyHash + slice + timestampMillis + path)
        return Headers(xBd = nonce, xXw = timestampMillis.toString(), xQw = qw)
    }

    /** 產生一個合乎 bundle 形態的 nonce。 */
    fun randomNonce(): String {
        val sb = StringBuilder(NONCE_LEN)
        val rnd = ThreadLocalRandom.current()
        repeat(NONCE_LEN) {
            sb.append(NONCE_ALPHABET[rnd.nextInt(NONCE_ALPHABET.length)])
        }
        return sb.toString()
    }

    /** md5 → 小寫 hex（保留相容舊呼叫）。 */
    fun md5Hex(input: String): String = digestHex("MD5", input)

    /** 任意 MessageDigest 演算法 → 小寫 hex。 */
    private fun digestHex(algorithm: String, input: String): String {
        val digest = MessageDigest.getInstance(algorithm).digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            sb.append(HEX[v ushr 4]).append(HEX[v and 0x0F])
        }
        return sb.toString()
    }

    private const val HEX = "0123456789abcdef"
}
