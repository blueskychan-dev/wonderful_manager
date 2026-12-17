package org.wonderful.kernelmanager.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.wonderful.kernelmanager.R

private data class VendorBrandStyle(
    val label: String,
    @DrawableRes val iconRes: Int,
    val containerColor: Color,
    /** Null preserves the drawable's native multi-color fills (e.g. Google G). */
    val iconTint: Color?,
    val iconSize: Dp,
    val needsBorder: Boolean = false,
)

private fun resolveVendorBrand(
    manufacturer: String,
    brand: String,
    model: String,
): VendorBrandStyle? {
    val mfg = manufacturer.trim().lowercase()
    val brd = brand.trim().lowercase()
    val mdl = model.trim().lowercase()
    val all = "$mfg $brd $mdl"

    fun has(vararg tokens: String): Boolean = tokens.any { t ->
        mfg == t || brd == t || mfg.contains(t) || brd.contains(t)
    }

    fun hasAny(vararg tokens: String): Boolean = tokens.any { all.contains(it) }

    return when {
        has("google") -> VendorBrandStyle(
            label = "Google",
            iconRes = R.drawable.ic_brand_google,
            containerColor = Color.White,
            iconTint = null,
            iconSize = 30.dp,
            needsBorder = true,
        )
        has("samsung") || hasAny("galaxy") || mdl.startsWith("sm-") -> VendorBrandStyle(
            label = "Samsung",
            iconRes = R.drawable.ic_brand_samsung,
            containerColor = Color(0xFF1428A0),
            iconTint = Color.White,
            iconSize = 44.dp,
        )
        // Sub-brands matched before parent OEMs
        has("poco") || mdl.startsWith("poco") -> VendorBrandStyle(
            label = "POCO",
            iconRes = R.drawable.ic_brand_poco,
            containerColor = Color(0xFFFFD400),
            iconTint = Color(0xFF111318),
            iconSize = 40.dp,
        )
        has("xiaomi", "redmi", "blackshark", "black shark") -> VendorBrandStyle(
            label = "Xiaomi",
            iconRes = R.drawable.ic_brand_xiaomi,
            containerColor = Color.White,
            iconTint = Color(0xFFFF6900),
            iconSize = 34.dp,
            needsBorder = true,
        )
        has("oneplus") -> VendorBrandStyle(
            label = "OnePlus",
            iconRes = R.drawable.ic_brand_oneplus,
            containerColor = Color(0xFFF5010C),
            iconTint = Color.White,
            iconSize = 30.dp,
        )
        has("nothing") || mfg == "cmf" || brd == "cmf" -> VendorBrandStyle(
            label = "Nothing",
            iconRes = R.drawable.ic_brand_nothing,
            containerColor = Color(0xFF111111),
            iconTint = Color.White,
            iconSize = 28.dp,
            needsBorder = true,
        )
        has("motorola", "moto") -> VendorBrandStyle(
            label = "Motorola",
            iconRes = R.drawable.ic_brand_motorola,
            containerColor = Color.White,
            iconTint = Color(0xFFE1140A),
            iconSize = 38.dp,
            needsBorder = true,
        )
        mfg == "rog" || brd == "rog" || (has("asus") && hasAny("rog", "zs660", "zs661", "zs673", "zs676", "ai2201", "ai2205", "ai2401")) -> VendorBrandStyle(
            label = "ASUS ROG",
            iconRes = R.drawable.ic_brand_rog,
            containerColor = Color(0xFF141414),
            iconTint = Color(0xFFFF0029),
            iconSize = 34.dp,
            needsBorder = true,
        )
        has("asus") -> VendorBrandStyle(
            label = "ASUS",
            iconRes = R.drawable.ic_brand_asus,
            containerColor = Color(0xFF00539B),
            iconTint = Color.White,
            iconSize = 44.dp,
        )
        has("sony") -> VendorBrandStyle(
            label = "Sony",
            iconRes = R.drawable.ic_brand_sony,
            containerColor = Color(0xFF111318),
            iconTint = Color.White,
            iconSize = 42.dp,
            needsBorder = true,
        )
        has("realme") -> VendorBrandStyle(
            label = "realme",
            iconRes = R.drawable.ic_brand_realme,
            containerColor = Color(0xFFFFC915),
            iconTint = Color(0xFF111318),
            iconSize = 30.dp,
        )
        has("oppo") -> VendorBrandStyle(
            label = "OPPO",
            iconRes = R.drawable.ic_brand_oppo,
            containerColor = Color(0xFF1B8E56),
            iconTint = Color.White,
            iconSize = 42.dp,
        )
        has("vivo", "iqoo") -> VendorBrandStyle(
            label = "vivo",
            iconRes = R.drawable.ic_brand_vivo,
            containerColor = Color(0xFF415FFF),
            iconTint = Color.White,
            iconSize = 42.dp,
        )
        has("honor") -> VendorBrandStyle(
            label = "HONOR",
            iconRes = R.drawable.ic_brand_honor,
            containerColor = Color(0xFF111318),
            iconTint = Color.White,
            iconSize = 42.dp,
            needsBorder = true,
        )
        has("huawei") -> VendorBrandStyle(
            label = "Huawei",
            iconRes = R.drawable.ic_brand_huawei,
            containerColor = Color(0xFFCF0A2C),
            iconTint = Color.White,
            iconSize = 32.dp,
        )
        has("nubia", "redmagic", "red magic") -> VendorBrandStyle(
            label = "nubia",
            iconRes = R.drawable.ic_brand_nubia,
            containerColor = Color(0xFF141414),
            iconTint = Color(0xFFE60023),
            iconSize = 32.dp,
            needsBorder = true,
        )
        has("zte") -> VendorBrandStyle(
            label = "ZTE",
            iconRes = R.drawable.ic_brand_zte,
            containerColor = Color(0xFF008FD5),
            iconTint = Color.White,
            iconSize = 40.dp,
        )
        has("lenovo") -> VendorBrandStyle(
            label = "Lenovo",
            iconRes = R.drawable.ic_brand_lenovo,
            containerColor = Color(0xFFE2231A),
            iconTint = Color.White,
            iconSize = 42.dp,
        )
        has("lge", "lg electronics") || mfg == "lg" || brd == "lg" -> VendorBrandStyle(
            label = "LG",
            iconRes = R.drawable.ic_brand_lg,
            containerColor = Color(0xFFA50034),
            iconTint = Color.White,
            iconSize = 34.dp,
        )
        has("nokia", "hmd") -> VendorBrandStyle(
            label = "Nokia",
            iconRes = R.drawable.ic_brand_nokia,
            containerColor = Color(0xFF005AFF),
            iconTint = Color.White,
            iconSize = 42.dp,
        )
        has("htc") -> VendorBrandStyle(
            label = "HTC",
            iconRes = R.drawable.ic_brand_htc,
            containerColor = Color(0xFF69B40F),
            iconTint = Color.White,
            iconSize = 40.dp,
        )
        has("fairphone") -> VendorBrandStyle(
            label = "Fairphone",
            iconRes = R.drawable.ic_brand_fairphone,
            containerColor = Color(0xFF2CA5E0),
            iconTint = Color.White,
            iconSize = 42.dp,
        )
        has("meizu") -> VendorBrandStyle(
            label = "Meizu",
            iconRes = R.drawable.ic_brand_meizu,
            containerColor = Color(0xFF008CFF),
            iconTint = Color.White,
            iconSize = 40.dp,
        )
        has("nvidia") -> VendorBrandStyle(
            label = "NVIDIA",
            iconRes = R.drawable.ic_brand_nvidia,
            containerColor = Color(0xFF76B900),
            iconTint = Color.White,
            iconSize = 34.dp,
        )
        has("razer") -> VendorBrandStyle(
            label = "Razer",
            iconRes = R.drawable.ic_brand_razer,
            containerColor = Color(0xFF111111),
            iconTint = Color(0xFF44D62C),
            iconSize = 34.dp,
            needsBorder = true,
        )
        has("blackberry") || mfg == "rim" || brd == "rim" -> VendorBrandStyle(
            label = "BlackBerry",
            iconRes = R.drawable.ic_brand_blackberry,
            containerColor = Color(0xFF111318),
            iconTint = Color.White,
            iconSize = 32.dp,
            needsBorder = true,
        )
        has("amazon") -> VendorBrandStyle(
            label = "Amazon",
            iconRes = R.drawable.ic_brand_amazon,
            containerColor = Color(0xFF232F3E),
            iconTint = Color(0xFFFF9900),
            iconSize = 32.dp,
        )
        has("fujitsu", "fcnt") -> VendorBrandStyle(
            label = "Fujitsu",
            iconRes = R.drawable.ic_brand_fujitsu,
            containerColor = Color(0xFFE60012),
            iconTint = Color.White,
            iconSize = 34.dp,
        )
        has("kyocera") -> VendorBrandStyle(
            label = "Kyocera",
            iconRes = R.drawable.ic_brand_kyocera,
            containerColor = Color(0xFFDF0522),
            iconTint = Color.White,
            iconSize = 30.dp,
        )
        has("panasonic") -> VendorBrandStyle(
            label = "Panasonic",
            iconRes = R.drawable.ic_brand_panasonic,
            containerColor = Color(0xFF0049AB),
            iconTint = Color.White,
            iconSize = 44.dp,
        )
        else -> null
    }
}

@Composable
fun VendorLogo(
    manufacturer: String,
    brand: String,
    model: String = "",
    size: Dp = 56.dp,
) {
    val style = resolveVendorBrand(manufacturer, brand, model)
    val scale = size / 56.dp

    Surface(
        shape = CircleShape,
        color = style?.containerColor ?: MaterialTheme.colorScheme.primaryContainer,
        border = if (style?.needsBorder == true) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        } else {
            null
        },
        modifier = Modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (style != null) {
                val iconDp = style.iconSize * scale
                if (style.iconTint == null) {
                    Image(
                        painter = painterResource(style.iconRes),
                        contentDescription = style.label,
                        modifier = Modifier.size(iconDp),
                    )
                } else {
                    Icon(
                        painter = painterResource(style.iconRes),
                        contentDescription = style.label,
                        tint = style.iconTint,
                        modifier = Modifier.size(iconDp),
                    )
                }
            } else {
                Text(
                    text = manufacturer.trim().take(1).uppercase().ifEmpty { "?" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}
