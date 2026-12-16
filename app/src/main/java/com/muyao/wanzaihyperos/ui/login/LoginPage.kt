package com.muyao.wanzaihyperos.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.muyao.wanzaihyperos.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.muyao.wanzaihyperos.ui.components.WanzaiButton as Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import com.muyao.wanzaihyperos.ui.components.WanzaiTextButton as TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.muyao.wanzaihyperos.ui.common.DemoBanner
import com.muyao.wanzaihyperos.ui.design.AppCard
import com.muyao.wanzaihyperos.data.AppI18n

/** 登录表单的显式状态。不把「空」和「还没提交过」混成一个 boolean。 */
private sealed interface LoginFormState {
    data object Idle : LoginFormState
    data object Submitting : LoginFormState
    data class AccountError(val message: String) : LoginFormState
    data class PasswordError(val message: String) : LoginFormState
    data class Failed(val message: String) : LoginFormState
}

/**
 * 登录页。
 *
 * 已覆盖方案要求的状态：输入校验（学号/密码为空、格式明显不对）、
 * 提交中（按钮禁用 + 进度指示，**防重复提交**）、错误提示（字段级 + 整页级分开）、
 * 键盘适配（`imePadding()` + 可滚动列）。
 *
 * ### [onAuthenticate]：接真实认证的口子
 * 传了它就**真的连学校统一身份认证**；不传则保留 A1 的展示分支
 * （只模拟一次往返），这样离线走查不必先有账号。
 *
 * 它的返回值约定是「**null = 成功，非 null = 给用户看的一句错**」而不是抛异常：
 * 登录失败（密码错、账号锁）与网络失败是**两种不同的东西**，
 * 前者要用户重敲，后者只要重试，异常在页面里区分起来很别扭。
 *
 * 凭据纪律：密码只存在于本 Composable 的内存状态里，
 * **不落盘、不打日志、不进 chat**；离开页面即随组合销毁。
 */
@Composable
fun LoginPage(
    onLoggedIn: (account: String) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    onAuthenticate: (suspend (account: String, password: String) -> String?)? = null,
    onEnterDemo: () -> Unit = onSkip,
    onShowOnboarding: (() -> Unit)? = null,
) {
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val passwordFocus = remember { FocusRequester() }

    var account by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var state by remember { mutableStateOf<LoginFormState>(LoginFormState.Idle) }

    // ★ 别让系统密码管理器把学号/密码收进它的库。
    //
    // 实机现象：登录成功后 ColorOS 的「常用信息与密码」(com.coloros.codebook) 弹
    // 「是否保存此密码？」，点了就把**学号**存进系统密码库。它不是本 App 的行为，
    // 但触发条件是本 App 的输入框对 Autofill 可见 —— Compose 的宿主 View
    // (`AndroidComposeView.getImportantForAutofill()`) 硬返回 `1`(YES)，
    // 应用层改不了，只能在页面这一层把宿主标成「我和我的子孙都不参与」。
    //
    // 用 NO_EXCLUDE_DESCENDANTS(8) 而不是 NO(2)：Compose 的自动填充是虚拟视图树，
    // 只标自己为 NO 挡不住子节点。离开页面恢复原值，免得影响别的页。
    val view = LocalView.current
    DisposableEffect(view) {
        val previous = view.importantForAutofill
        view.importantForAutofill = android.view.View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        onDispose { view.importantForAutofill = previous }
    }

    val submitting = state is LoginFormState.Submitting

    // 字段级错误要高亮对应输入框（TextField 没有 isError 参数，
    // 按 miuix-skill 的做法用 textFieldColors + 下方文字，不只靠颜色）。
    val accountError = (state as? LoginFormState.AccountError)?.message
    val passwordError = (state as? LoginFormState.PasswordError)?.message

    val errorColor = colors.error

    fun submitLogin() {
        keyboard?.hide()
        val trimmed = account.trim()
        when {
            trimmed.isEmpty() -> state = LoginFormState.AccountError(AppI18n.s(R.string.i18n_auth_0001))
            trimmed.length < 4 -> state = LoginFormState.AccountError(AppI18n.s(R.string.i18n_auth_0002))
            password.isEmpty() -> state = LoginFormState.PasswordError(AppI18n.s(R.string.i18n_auth_0003))
            password.length < 6 -> state = LoginFormState.PasswordError(AppI18n.s(R.string.i18n_auth_0004))
            else -> {
                state = LoginFormState.Submitting
                val authenticate = onAuthenticate
                scope.launch {
                    if (authenticate == null) {
                        delay(900)
                        if (trimmed == "0000") {
                            state = LoginFormState.Failed(AppI18n.s(R.string.i18n_auth_0005))
                        } else {
                            onLoggedIn(trimmed)
                        }
                    } else {
                        val message = authenticate(trimmed, password)
                        if (message == null) {
                            onLoggedIn(trimmed)
                        } else {
                            state = LoginFormState.Failed(message)
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            // ★ 这一页是根路由之一，背后没有主壳那层 `pageBrush` ⇒ 不铺底色就是**窗口白**，
            //   于是"主题选深色"在登录页看不出来（B4-14 复验时实测 RGB 250,250,250）。
            .background(
                com.muyao.wanzaihyperos.ui.design.AppColors.pageBrush(
                    colors.background.luminance() < 0.5f,
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        // 品牌区 + 引导重温入口
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_brand),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = AppI18n.s(R.string.app_name),
                        style = MiuixTheme.textStyles.title2,
                        color = colors.onBackground,
                    )
                    Text(
                        text = AppI18n.s(R.string.i18n_auth_0006),
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onBackgroundVariant,
                    )
                }
            }
            if (onShowOnboarding != null) {
                Text(
                    text = AppI18n.s(R.string.i18n_auth_0007),
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF2E6B64),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(enabled = !submitting, onClick = onShowOnboarding)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        DemoBanner(
            text = if (onAuthenticate == null) {
                AppI18n.s(R.string.i18n_auth_0008)
            } else {
                AppI18n.s(R.string.i18n_auth_0009)
            },
        )

        Spacer(modifier = Modifier.height(8.dp))

        SmallTitle(text = AppI18n.s(R.string.i18n_auth_0010))

        AppCard(modifier = Modifier.padding(horizontal = 12.dp)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TextField(
                    value = account,
                    onValueChange = {
                        account = it
                        if (state is LoginFormState.AccountError) state = LoginFormState.Idle
                    },
                    label = AppI18n.s(R.string.i18n_jw_0007),
                    useLabelAsPlaceholder = true,
                    enabled = !submitting,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { passwordFocus.requestFocus() },
                    ),
                    trailingIcon = {
                        if (account.isNotEmpty() && !submitting) {
                            Text(
                                text = AppI18n.s(R.string.i18n_ui_0013),
                                style = MiuixTheme.textStyles.footnote2,
                                color = colors.onSurfaceVariantSummary,
                                modifier = Modifier
                                    .clickable { account = "" }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    },
                    colors = if (accountError != null) {
                        TextFieldDefaults.textFieldColors(borderColor = errorColor, labelColor = errorColor)
                    } else {
                        TextFieldDefaults.textFieldColors()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (accountError != null) {
                    Text(
                        text = accountError,
                        style = MiuixTheme.textStyles.footnote2,
                        color = errorColor,
                    )
                }

                TextField(
                    value = password,
                    onValueChange = {
                        password = it
                        if (state is LoginFormState.PasswordError) state = LoginFormState.Idle
                    },
                    label = AppI18n.s(R.string.i18n_jw_0008),
                    useLabelAsPlaceholder = true,
                    enabled = !submitting,
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (!submitting) submitLogin()
                        },
                    ),
                    trailingIcon = {
                        if (!submitting) {
                            Text(
                                text = if (passwordVisible) AppI18n.s(R.string.i18n_home_0008) else AppI18n.s(R.string.i18n_auth_0011),
                                style = MiuixTheme.textStyles.footnote2,
                                color = colors.onSurfaceVariantSummary,
                                modifier = Modifier
                                    .clickable { passwordVisible = !passwordVisible }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    },
                    colors = if (passwordError != null) {
                        TextFieldDefaults.textFieldColors(borderColor = errorColor, labelColor = errorColor)
                    } else {
                        TextFieldDefaults.textFieldColors()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(passwordFocus),
                )
                if (passwordError != null) {
                    Text(
                        text = passwordError,
                        style = MiuixTheme.textStyles.footnote2,
                        color = errorColor,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                // 防重复提交：提交中直接忽略。
                if (submitting) return@Button
                submitLogin()
            },
            enabled = !submitting,
            prominent = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (submitting) {
                    InfiniteProgressIndicator(
                        color = colors.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Icon(
                        imageVector = MiuixIcons.Lock,
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(text = if (submitting) AppI18n.s(R.string.i18n_auth_0012) else AppI18n.s(R.string.i18n_data_0108))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 整页级失败提示：与字段级错误分开，避免「密码错了」和「网络不通」混淆。
        val failed = state as? LoginFormState.Failed
        if (failed != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                Card {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = failed.message,
                            style = MiuixTheme.textStyles.footnote1,
                            color = errorColor,
                            textAlign = TextAlign.Start,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = AppI18n.s(R.string.i18n_auth_0013),
                            style = MiuixTheme.textStyles.footnote2,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        AppCard(modifier = Modifier.padding(horizontal = 12.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !submitting, onClick = onEnterDemo)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = AppI18n.s(R.string.i18n_auth_0014),
                        style = MiuixTheme.textStyles.headline2,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2E6B64),
                    )
                    Text(
                        text = AppI18n.s(R.string.i18n_auth_0015),
                        style = MiuixTheme.textStyles.footnote2,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF2E6B64),
                    )
                }
                Text(
                    text = AppI18n.s(R.string.i18n_auth_0016),
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        TextButton(
            text = AppI18n.s(R.string.i18n_auth_0017),
            onClick = onSkip,
            enabled = !submitting,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}
