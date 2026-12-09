package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.MoneyDisplayStyle
import com.example.util.FormatUtils

private data class DemoBookData(
    val name: String,
    val balance: Long,
    val totalIn: Long,
    val totalOut: Long,
    val usageHint: String
)

@Composable
internal fun DemoMultiBookCard() {
    val flowColors = LocalFlowColors.current
    val books = remember {
        listOf(
            DemoBookData("Kas Harian", 9_315_000L, 9_450_000L, 2_635_000L, "Operasional & belanja sehari-hari"),
            DemoBookData("Tabungan", 10_900_000L, 3_200_000L, 800_000L, "Dana darurat & target simpanan"),
            DemoBookData("Project", 4_740_000L, 5_500_000L, 2_060_000L, "Keuangan freelance / usaha sampingan")
        )
    }
    var selectedIdx by remember { mutableIntStateOf(0) }
    var interacted by remember { mutableStateOf(false) }
    val active = books[selectedIdx]

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        InteractivePromptPill(
            text = if (interacted) "Mantap! Tiap buku punya saldo terpisah" else "Coba tap nama buku di bawah ini",
            completed = interacted
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            books.forEachIndexed { index, book ->
                val selected = index == selectedIdx
                Surface(
                    onClick = {
                        selectedIdx = index
                        interacted = true
                    },
                    shape = RoundedCornerShape(50),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else flowColors.cardBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tutorial_demo_book_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else flowColors.subtleText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = book.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Animated mini fixed hero card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        listOf(flowColors.heroGradientStart, flowColors.heroGradientEnd)
                    )
                )
                .padding(16.dp)
        ) {
            AnimatedContent(
                targetState = active,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "demoBookContent"
            ) { current ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Saldo Saat Ini (Fixed)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.16f))
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = current.name,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    Text(
                        text = FormatUtils.formatRupiah(current.balance),
                        style = MoneyDisplayStyle,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = current.usageHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.2f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Masuk +${FormatUtils.formatCompactRupiah(current.totalIn)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6EE7B7)
                        )
                        Text(
                            text = "Keluar -${FormatUtils.formatCompactRupiah(current.totalOut)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFDA4AF)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DemoQuickAddSandbox() {
    val flowColors = LocalFlowColors.current
    var isOutflow by remember { mutableStateOf(true) }
    var amount by remember { mutableLongStateOf(50_000L) }
    var selectedCategory by remember { mutableIntStateOf(0) }
    var interacted by remember { mutableStateOf(false) }

    val categories = if (isOutflow) {
        listOf("Makan" to Icons.Rounded.Restaurant, "Kopi" to Icons.Rounded.Coffee)
    } else {
        listOf("Gaji" to Icons.Rounded.Payments, "Bonus" to Icons.Rounded.AccountBalanceWallet)
    }
    val accentColor by animateColorAsState(
        targetValue = if (isOutflow) flowColors.outflow else flowColors.inflow,
        label = "demoFlowAccent"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        InteractivePromptPill(
            text = if (interacted) "Cepat! Nominal & kategori bisa langsung diatur" else "Coba tap Masuk/Keluar atau nominal cepat",
            completed = interacted
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, flowColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            isOutflow = true
                            selectedCategory = 0
                            interacted = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isOutflow) flowColors.outflow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tutorial_demo_outflow")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = if (isOutflow) Color.White else flowColors.subtleText,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Uang Keluar",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isOutflow) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            isOutflow = false
                            selectedCategory = 0
                            interacted = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (!isOutflow) flowColors.inflow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tutorial_demo_inflow")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = if (!isOutflow) Color.White else flowColors.subtleText,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Uang Masuk",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (!isOutflow) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Live amount display + quick reset
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.1f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = FormatUtils.formatRupiah(amount),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = flowColors.subtleText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                amount = 0L
                                interacted = true
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Quick add amount chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(25_000L to "+25rb", 50_000L to "+50rb", 100_000L to "+100rb").forEach { (delta, label) ->
                        Surface(
                            onClick = {
                                amount += delta
                                interacted = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Editable category hint row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    categories.forEachIndexed { idx, (label, icon) ->
                        val selected = selectedCategory == idx
                        Surface(
                            onClick = {
                                selectedCategory = idx
                                interacted = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) accentColor.copy(alpha = 0.16f) else Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (selected) accentColor else flowColors.cardBorder
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) accentColor else flowColors.subtleText,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) accentColor else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DemoAnalyticsBudgetCard() {
    val flowColors = LocalFlowColors.current
    var activeTab by remember { mutableIntStateOf(0) }
    var interacted by remember { mutableStateOf(false) }
    val tabLabels = listOf("Tren", "Komposisi", "Anggaran")

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        InteractivePromptPill(
            text = if (interacted) "Semua grafik rapi dalam 1 kartu bertab!" else "Coba tap tab Tren / Komposisi / Anggaran",
            completed = interacted
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, flowColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabLabels.forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                                .clickable {
                                    activeTab = idx
                                    interacted = true
                                }
                                .padding(vertical = 8.dp)
                                .testTag("tutorial_demo_tab_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.primary else flowColors.subtleText
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(160)) },
                    label = "demoAnalyticsTab"
                ) { tab ->
                    when (tab) {
                        0 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DemoProgressRow(
                                    label = "Uang Masuk (78%)",
                                    amount = "Rp 9,4 jt",
                                    fraction = 0.78f,
                                    color = flowColors.inflow
                                )
                                DemoProgressRow(
                                    label = "Uang Keluar (22%)",
                                    amount = "Rp 2,6 jt",
                                    fraction = 0.22f,
                                    color = flowColors.outflow
                                )
                                Text(
                                    text = "Pantau surplus/defisit dan grafik harian tanpa scroll panjang.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = flowColors.subtleText
                                )
                            }
                        }

                        1 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DemoProgressRow("Tagihan & Utilitas", "29%", 0.29f, Color(0xFF7C3AED))
                                DemoProgressRow("Belanja Harian", "24%", 0.24f, Color(0xFFEC4899))
                                DemoProgressRow("Makan & Minum", "20%", 0.20f, Color(0xFFF97316))
                            }
                        }

                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DemoProgressRow("Makan & Minum (Aman)", "45%", 0.45f, flowColors.inflow)
                                DemoProgressRow("Kopi & Nongkrong (Waspada)", "82%", 0.82f, flowColors.warning)
                                DemoProgressRow("Belanja (Melebihi Batas)", "100%", 1.0f, flowColors.outflow)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoProgressRow(
    label: String,
    amount: String,
    fraction: Float,
    color: Color
) {
    val flowColors = LocalFlowColors.current
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "demoBar"
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(flowColors.cardBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

@Composable
internal fun DemoHomeWidgetCard(
    onPinWidget: () -> Unit
) {
    val flowColors = LocalFlowColors.current
    var previewFeedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        InteractivePromptPill(
            text = previewFeedback ?: "Coba tap tombol + Masuk / - Keluar di simulasi widget",
            completed = previewFeedback != null
        )

        // Realistic miniature of the KasFlo Home Screen Widget
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0E635F), Color(0xFF073634))
                    )
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_inout_flow_symbol),
                        contentDescription = null,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Kas Harian",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Bulan Ini",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }

                Text(
                    text = "Rp 9.315.000",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = {
                            previewFeedback = "Tap + Masuk langsung buka form Uang Masuk tanpa jeda!"
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF059669),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tutorial_demo_widget_in")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+ Masuk",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            previewFeedback = "Tap - Keluar langsung buka form Uang Keluar tanpa jeda!"
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFE11D48),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tutorial_demo_widget_out")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "- Keluar",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = onPinWidget,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tutorial_pin_widget_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Widgets,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Pasang Widget ke Home Screen Sekarang",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private data class DemoDataFeature(
    val title: String,
    val icon: ImageVector,
    val detail: String
)

@Composable
internal fun DemoOfflineDataCard() {
    val flowColors = LocalFlowColors.current
    val features = remember {
        listOf(
            DemoDataFeature(
                title = "100% Offline",
                icon = Icons.Rounded.CloudOff,
                detail = "Semua data tersimpan aman di database SQLite lokal perangkat Anda—tanpa login, tanpa cloud, dan bebas akses kapan pun."
            ),
            DemoDataFeature(
                title = "Ekspor CSV",
                icon = Icons.Rounded.FileDownload,
                detail = "Unduh laporan transaksi buku aktif atau seluruh buku dalam format CSV yang langsung rapi dibuka di Excel atau Google Sheets."
            ),
            DemoDataFeature(
                title = "Backup JSON",
                icon = Icons.Rounded.Restore,
                detail = "Backup penuh buku kas, kategori, anggaran, dan transaksi ke file JSON. Saat ganti HP, cukup Restore dengan validasi anti-rusak."
            ),
            DemoDataFeature(
                title = "Mulai dari Nol",
                icon = Icons.Rounded.DeleteSweep,
                detail = "Transaksi awal yang tampil adalah data contoh. Kapan pun siap mencatat data pribadi, cukup buka tab Data → Mulai dari Nol."
            )
        )
    }
    var selectedIdx by remember { mutableIntStateOf(0) }
    var interacted by remember { mutableStateOf(false) }
    val selected = features[selectedIdx]

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        InteractivePromptPill(
            text = if (interacted) "Semua kendali data 100% di tangan Anda" else "Tap kartu fitur di bawah untuk melihat detailnya",
            completed = interacted
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (idx in 0..1) {
                    val item = features[idx]
                    val isSel = selectedIdx == idx
                    DemoFeatureTile(
                        title = item.title,
                        icon = item.icon,
                        selected = isSel,
                        onClick = {
                            selectedIdx = idx
                            interacted = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (idx in 2..3) {
                    val item = features[idx]
                    val isSel = selectedIdx == idx
                    DemoFeatureTile(
                        title = item.title,
                        icon = item.icon,
                        selected = isSel,
                        onClick = {
                            selectedIdx = idx
                            interacted = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            AnimatedContent(
                targetState = selected,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
                label = "demoFeatureDetail"
            ) { feat ->
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = feat.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = feat.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = feat.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = flowColors.subtleText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DemoFeatureTile(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else flowColors.cardBorder
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InteractivePromptPill(
    text: String,
    completed: Boolean
) {
    val flowColors = LocalFlowColors.current
    val tint = if (completed) flowColors.inflow else MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.TouchApp,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 2
        )
    }
}
