package com.muyao.wanzaihyperos.ui.design.glass

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.sqrt

private const val RAIL_BLOOM_SOURCE = """
uniform float2 halfView;
uniform float2 halfViewFloor;
uniform float4 cornerRadii;
uniform float strokeWidth;
uniform float innerBlurRadius;
uniform float innerBlurRadiusSq;
uniform float highlightAlpha;
uniform float4 strokeColor;
uniform float strokeAlphaMul;
uniform float3 lightDir1;
uniform float4 lightColor1;
uniform float lightIntensity1;
uniform float3 lightDir2;
uniform float4 lightColor2;
uniform float lightIntensity2;
uniform float2 axis1;
uniform float2 axis2;
float pickRadius(float2 p, float4 r) {
    float2 up = p.y < halfView.y ? r.xy : r.zw;
    return p.x < halfView.x ? up.x : up.y;
}
float roundedBoxSDF(float2 pos, float2 halfSize, float radius) {
    radius = min(radius, min(halfSize.x, halfSize.y));
    float2 d = pos - halfSize + radius;
    return length(max(d, 0.0)) + min(max(d.x, d.y), 0.0) - radius;
}
float3 getNormal(float2 fragCoord, float sdf, float R) {
    float2 xy = fragCoord - halfViewFloor;
    float2 xy_a = abs(xy);
    float t = smoothstep(-innerBlurRadius, 0.0, sdf);
    float z = sqrt(max(innerBlurRadiusSq - t * t, 0.0));
    float3 coord = float3(xy_a, -z);
    float2 corner = halfView - R;
    corner.x = min(corner.x, xy_a.x);
    corner.y = min(corner.y, xy_a.y);
    float2 dxy = coord.xy - corner.xy;
    float dlen = length(dxy);
    float2 dir = dlen > 1e-5 ? dxy / dlen : float2(0.0);
    corner += dir * (R - innerBlurRadius);
    if (any(lessThan(xy_a, corner))) return float3(0.0, 0.0, -1.0);
    float2 signal = sign(xy);
    float3 vv = coord - float3(corner, 0.0);
    float vlen = length(vv);
    float3 n = vlen > 1e-5 ? vv / vlen : float3(0.0, 0.0, -1.0);
    n.xy *= signal;
    return n;
}
half4 main(float2 fragCoord) {
    float2 xy = abs(fragCoord - halfView);
    float originRadius = pickRadius(fragCoord, cornerRadii);
    float R = max(originRadius, innerBlurRadius);
    if (all(lessThan(xy, halfView - R))) return half4(0.0);
    float sdf = roundedBoxSDF(xy, halfView, originRadius);
    half outMask = half(smoothstep(0.0, -1.0, sdf));
    float strokeAlpha = smoothstep(-strokeWidth, -strokeWidth + 1.0, sdf);
    half3 rgb = strokeColor.rgb * half(strokeAlphaMul * strokeAlpha * strokeAlpha);
    float3 n = getNormal(fragCoord, sdf, R);
    float l1 = dot(n.xy, lightDir1.xy);
    rgb += half(l1 * l1 * lightIntensity1) * lightColor1.rgb;
    float l2 = dot(n.xy, lightDir2.xy);
    rgb += half(l2 * l2 * lightIntensity2) * lightColor2.rgb;
    float falloff1 = max(dot(float3(axis1, 0.0), n), 0.0);
    float light1 = clamp(dot(n, lightDir1) * falloff1, 0.0, 1.0);
    rgb += half(light1 * light1 * lightIntensity1) * lightColor1.rgb;
    float falloff2 = max(dot(float3(axis2, 0.0), n), 0.0);
    float light2 = clamp(dot(n, lightDir2) * falloff2, 0.0, 1.0);
    rgb += half(light2 * light2 * lightIntensity2) * lightColor2.rgb;
    half highlightA = half(highlightAlpha);
    half maxChannel = max(max(rgb.r, rgb.g), rgb.b);
    return half4(rgb * highlightA, maxChannel * highlightA) * outMask;
}
"""

fun Modifier.glasmioBloomStrokeOverlay(
    shape: RoundedCornerShape,
    highlight: GlassHighlight,
    enabled: Boolean,
): Modifier = if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || highlight.alpha <= 0f) this else drawWithCache {
    val validSize = finiteSizeOrNull(size)
    if (validSize == null) return@drawWithCache onDrawWithContent { drawContent() }
    val halfW = validSize.width * 0.5f
    val halfH = validSize.height * 0.5f
    val halfMin = minOf(halfW, halfH)
    val ltr = layoutDirection == LayoutDirection.Ltr
    val radii = floatArrayOf(
        (if (ltr) shape.topStart else shape.topEnd).toPx(validSize, this).coerceAtMost(halfMin),
        (if (ltr) shape.topEnd else shape.topStart).toPx(validSize, this).coerceAtMost(halfMin),
        (if (ltr) shape.bottomEnd else shape.bottomStart).toPx(validSize, this).coerceAtMost(halfMin),
        (if (ltr) shape.bottomStart else shape.bottomEnd).toPx(validSize, this).coerceAtMost(halfMin),
    )
    val blur = highlight.innerBlurRadius.toPx()
    val shader = RuntimeShader(RAIL_BLOOM_SOURCE)
    shader.setFloatUniform("halfView", halfW, halfH)
    shader.setFloatUniform("halfViewFloor", floor(halfW), floor(halfH))
    shader.setFloatUniform("cornerRadii", radii)
    shader.setFloatUniform("strokeWidth", highlight.strokeWidth.toPx())
    shader.setFloatUniform("innerBlurRadius", blur)
    shader.setFloatUniform("innerBlurRadiusSq", blur * blur)
    shader.setFloatUniform("highlightAlpha", highlight.alpha)
    shader.setFloatUniform("strokeColor", highlight.strokeColor.red, highlight.strokeColor.green, highlight.strokeColor.blue, highlight.strokeColor.alpha)
    shader.setFloatUniform("strokeAlphaMul", highlight.strokeColor.alpha)
    fun setLight(light: GlassLight, suffix: String, primary: Boolean) {
        val dx = light.x - BloomStrokeShader.LIGHT_REF_X
        val dy = light.y - BloomStrokeShader.LIGHT_REF_Y
        val dz = light.z
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-6f)
        shader.setFloatUniform("lightDir$suffix", dx / len, dy / len, dz / len)
        shader.setFloatUniform("lightColor$suffix", light.color.red, light.color.green, light.color.blue, light.color.alpha)
        shader.setFloatUniform("lightIntensity$suffix", light.intensity * light.color.alpha)
        val axisLen = sqrt(dx * dx + dy * dy)
        if (axisLen > 0.001f) shader.setFloatUniform("axis$suffix", dx / axisLen, dy / axisLen)
        else shader.setFloatUniform("axis$suffix", 0f, if (primary) -1f else 1f)
    }
    setLight(highlight.primary, "1", true)
    setLight(highlight.secondary, "2", false)
    val brush = ShaderBrush(shader)
    onDrawWithContent {
        drawContent()
        drawRect(brush, size = size)
    }
}

@androidx.compose.runtime.Composable
fun rememberRailBloomHighlight(enabled: Boolean, canMove: Boolean, isDark: Boolean): GlassHighlight {
    if (!enabled || !canMove) return GlassHighlight()
    val direction = rememberGravityLightDir(extraDegrees = BarOptics.CONTAINER_LIGHT_DEGREES)
    val style = GlassSurfaceStyle.container(isDark)
    return gravityHighlight(direction, style)
}
