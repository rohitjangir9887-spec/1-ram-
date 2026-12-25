package com.ramagro.ai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramagro.ai.ui.theme.AgroTheme
import com.ramagro.ai.ui.theme.DevanagariFontFamily

@Composable
fun AppHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    right: @Composable RowScope.() -> Unit = {}
) {
    val c = AgroTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("header_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = c.text,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            content = right
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = AgroTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
            color = c.text
        )
        if (actionLabel != null && onAction != null) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.primary
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = c.primary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

enum class ButtonVariant { PRIMARY, DARK, SOFT, OUTLINE, DANGER }

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.PRIMARY,
    icon: ImageVector? = null,
    compact: Boolean = false,
    enabled: Boolean = true
) {
    val c = AgroTheme.colors
    val bg = when (variant) {
        ButtonVariant.PRIMARY -> c.primary
        ButtonVariant.DARK -> c.btnDark
        ButtonVariant.SOFT -> c.greenTint
        ButtonVariant.OUTLINE -> c.surface
        ButtonVariant.DANGER -> c.error
    }
    val fg = when (variant) {
        ButtonVariant.PRIMARY -> if (c.isDark) Color(0xFF06281E) else Color.White
        ButtonVariant.DARK -> c.btnDarkFg
        ButtonVariant.SOFT -> c.primary
        ButtonVariant.OUTLINE -> c.text
        ButtonVariant.DANGER -> Color.White
    }
    val border = if (variant == ButtonVariant.OUTLINE) BorderStroke(1.dp, c.border) else null
    val h = if (compact) 44.dp else 48.dp
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) bg else bg.copy(alpha = 0.55f),
        contentColor = fg,
        border = border,
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = h)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                fontSize = if (compact) 13.5.sp else 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

enum class BadgeTone { NEUTRAL, SUCCESS, WARNING, ERROR, INFO }

@Composable
fun StatusBadge(
    text: String,
    tone: BadgeTone = BadgeTone.NEUTRAL,
    modifier: Modifier = Modifier
) {
    val c = AgroTheme.colors
    val (bg, fg) = when (tone) {
        BadgeTone.SUCCESS -> c.successBg to c.success
        BadgeTone.WARNING -> c.warningBg to c.warning
        BadgeTone.ERROR -> c.errorBg to c.error
        BadgeTone.INFO -> c.skyCard to c.info
        BadgeTone.NEUTRAL -> c.surface2 to c.text2
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun RaCard(
    modifier: Modifier = Modifier,
    containerColor: Color = AgroTheme.colors.surface,
    borderColor: Color = AgroTheme.colors.border,
    cornerRadius: Dp = 14.dp,
    padding: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val base = if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(modifier = Modifier.padding(padding), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Column(modifier = Modifier.padding(padding), content = content)
        }
    }
    base
}

@Composable
fun SearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSubmit: (() -> Unit)? = null
) {
    val c = AgroTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(c.surface2)
            .border(1.dp, c.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(18.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, color = c.textMuted, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = c.text, fontSize = 14.sp, fontFamily = DevanagariFontFamily),
                cursorBrush = SolidColor(c.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            IconButton(onClick = { onValueChange("") }) {
                Icon(Icons.Default.Close, contentDescription = "Clear", tint = c.textMuted, modifier = Modifier.size(17.dp))
            }
        }
        if (onSubmit != null) {
            Text(
                text = "Go",
                color = c.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSubmit)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun AudioControls(
    speaking: Boolean,
    onToggle: () -> Unit,
    labelListen: String = "सुनें",
    labelStop: String = "रोकें"
) {
    val c = AgroTheme.colors
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(999.dp),
        color = if (speaking) c.primary else c.greenTint,
        contentColor = if (speaking) (if (c.isDark) Color(0xFF06281E) else Color.White) else c.primary,
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (speaking) Icons.Default.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = if (speaking) labelStop else labelListen,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = if (speaking) labelStop else labelListen,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun SegmentedToggle(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AgroTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.surface2)
            .border(1.dp, c.divider, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val active = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (active) c.primary else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.5.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) (if (c.isDark) Color(0xFF06281E) else Color.White) else c.text2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun FilterChipPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    val c = AgroTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) c.primary else c.surface2,
        contentColor = if (selected) (if (c.isDark) Color(0xFF06281E) else Color.White) else c.text2,
        border = BorderStroke(1.dp, if (selected) c.primary else c.border),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Text(text, fontSize = 12.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    desc: String = "",
    icon: ImageVector = Icons.Default.Info,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = AgroTheme.colors
    RaCard(padding = 24.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surface2),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(24.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.text)
            if (desc.isNotBlank()) {
                Text(desc, style = MaterialTheme.typography.bodyMedium, color = c.text2)
            }
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                PrimaryButton(
                    text = actionLabel,
                    onClick = onAction,
                    compact = true,
                    modifier = Modifier.widthIn(max = 220.dp)
                )
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = AgroTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        title = { Text(title, style = MaterialTheme.typography.titleMedium, color = c.text) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium, color = c.text2) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = c.error, contentColor = Color.White)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelLabel, color = c.text2)
            }
        }
    )
}

@Composable
fun OfflineBanner(lang: String) {
    val c = AgroTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.warningBg)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.WifiOff, contentDescription = null, tint = c.warning, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (lang == "en") "Offline mode — showing saved data" else "ऑफ़लाइन मोड — सेव की गई जानकारी दिख रही है",
            color = c.warning,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun WeatherGlyph(condition: String, size: Dp = 36.dp) {
    val lower = condition.lowercase()
    val (icon, tint) = when {
        lower.contains("आँधी") || lower.contains("thunder") || lower.contains("storm") ->
            Icons.Default.Thunderstorm to Color(0xFF475569)
        lower.contains("बारिश") || lower.contains("rain") ->
            Icons.Default.WaterDrop to Color(0xFF0284C7)
        lower.contains("कोहरा") || lower.contains("fog") ->
            Icons.Default.Cloud to Color(0xFF64748B)
        lower.contains("बादल") || lower.contains("cloud") || lower.contains("partly") ->
            Icons.Default.WbCloudy to Color(0xFF0369A1)
        else ->
            Icons.Default.WbSunny to Color(0xFFD97706)
    }
    Icon(icon, contentDescription = condition, tint = tint, modifier = Modifier.size(size))
}

@Composable
fun BottomNavigationBar(
    currentRoute: String,
    lang: String,
    onNavigate: (String) -> Unit,
    onScan: () -> Unit
) {
    val c = AgroTheme.colors
    Surface(
        color = c.surface,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(color = c.divider, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                val isBazaar = currentRoute == "bazaar" || currentRoute == "dealers"
                NavItem(
                    label = if (lang == "en") "Home" else "होम",
                    icon = if (currentRoute == "home") Icons.Filled.Home else Icons.Outlined.Home,
                    selected = currentRoute == "home",
                    onClick = { onNavigate("home") },
                    modifier = Modifier.weight(1f).testTag("nav_home")
                )
                NavItem(
                    label = if (lang == "en") "Reports" else "रिपोर्ट",
                    icon = if (currentRoute == "reports" || currentRoute == "report") Icons.Filled.Description else Icons.Outlined.Description,
                    selected = currentRoute == "reports" || currentRoute == "report",
                    onClick = { onNavigate("reports") },
                    modifier = Modifier.weight(1f).testTag("nav_reports")
                )
                // Center elevated Scan button
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(onClick = onScan)
                        .testTag("nav_scan"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(c.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.QrCodeScanner,
                            contentDescription = "Scan",
                            tint = if (c.isDark) Color(0xFF06281E) else Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                NavItem(
                    label = if (lang == "en") "Bazaar" else "बाज़ार",
                    icon = if (isBazaar) Icons.Filled.Storefront else Icons.Outlined.Storefront,
                    selected = isBazaar,
                    onClick = { onNavigate("bazaar") },
                    modifier = Modifier.weight(1f).testTag("nav_bazaar")
                )
                NavItem(
                    label = if (lang == "en") "Profile" else "प्रोफाइल",
                    icon = if (currentRoute == "profile") Icons.Filled.Person else Icons.Outlined.Person,
                    selected = currentRoute == "profile",
                    onClick = { onNavigate("profile") },
                    modifier = Modifier.weight(1f).testTag("nav_profile")
                )
            }
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = AgroTheme.colors
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (selected) c.greenTint else Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) c.primary else c.textMuted,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) c.primary else c.textMuted,
            maxLines = 1
        )
    }
}
