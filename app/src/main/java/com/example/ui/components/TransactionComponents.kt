package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.FlowType
import com.example.domain.BookWithStats
import com.example.domain.TransactionWithDetails
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.MoneyDisplayStyle
import com.example.ui.theme.MoneyRowStyle
import com.example.ui.theme.tr
import com.example.util.DateUtils
import com.example.util.FormatUtils
import java.io.File

@Composable
fun TransactionRowItem(
    item: TransactionWithDetails,
    currency: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    val tx = item.transaction
    val isIn = tx.flowType == FlowType.IN
    val catColor = CategoryVisuals.parseColor(item.category?.color)
    val amountColor = if (isIn) flowColors.inflow else flowColors.outflow
    val signedAmount = if (isIn) {
        FormatUtils.formatRupiah(tx.amount, showPlusSign = true, currency = currency)
    } else {
        FormatUtils.formatRupiah(-tx.amount, currency = currency)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("transaction_row_${tx.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(catColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = CategoryVisuals.iconForKey(item.category?.icon),
                contentDescription = item.category?.name ?: "Kategori",
                tint = catColor,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.category?.name ?: "Kategori",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!tx.attachmentPath.isNullOrBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = stringResource(R.string.label_receipt_attached),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = tx.note.ifBlank { "${DateUtils.formatShortDate(tx.txDate)} • ${DateUtils.formatTime(tx.occurredAt)}" },
                style = MaterialTheme.typography.bodySmall,
                color = flowColors.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = signedAmount,
                style = MoneyRowStyle,
                color = amountColor,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = DateUtils.formatTime(tx.occurredAt),
                style = MaterialTheme.typography.labelSmall,
                color = flowColors.subtleText
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    item: TransactionWithDetails,
    currency: String,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val flowColors = LocalFlowColors.current
    val tx = item.transaction
    val isIn = tx.flowType == FlowType.IN
    val catColor = CategoryVisuals.parseColor(item.category?.color)
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showFullReceipt by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(catColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = CategoryVisuals.iconForKey(item.category?.icon),
                        contentDescription = item.category?.name,
                        tint = catColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.category?.name ?: tr("Kategori", "Category"),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isIn) tr("Uang Masuk (IN)", "Income (IN)") else tr("Uang Keluar (OUT)", "Expense (OUT)"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isIn) flowColors.inflow else flowColors.outflow
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = if (isIn) flowColors.inflowContainer.copy(alpha = 0.55f) else flowColors.outflowContainer.copy(alpha = 0.55f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isIn) {
                            FormatUtils.formatRupiah(tx.amount, showPlusSign = true, currency = currency)
                        } else {
                            FormatUtils.formatRupiah(-tx.amount, currency = currency)
                        },
                        style = MoneyDisplayStyle,
                        color = if (isIn) flowColors.inflow else flowColors.outflow
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${DateUtils.formatFullDate(tx.txDate)} • ${DateUtils.formatTime(tx.occurredAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = flowColors.subtleText
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            DetailRow(tr("Buku Kas", "Cash Book"), item.book?.name ?: "-")
            HorizontalDivider(color = flowColors.cardBorder, modifier = Modifier.padding(vertical = 8.dp))
            DetailRow(tr("Catatan", "Note"), tx.note.ifBlank { tr("Tidak ada catatan", "No note") })

            if (!tx.attachmentPath.isNullOrBlank()) {
                val receiptFile = remember(tx.attachmentPath) { File(tx.attachmentPath) }
                if (receiptFile.exists()) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = tr("Lampiran Bukti / Struk", "Receipt Attachment"),
                        style = MaterialTheme.typography.labelMedium,
                        color = flowColors.subtleText
                    )
                    Spacer(Modifier.height(8.dp))
                    AsyncImage(
                        model = receiptFile,
                        contentDescription = stringResource(R.string.cd_receipt_preview),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showFullReceipt = true }
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("detail_delete_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, flowColors.outflow.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = flowColors.outflow)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Hapus", "Delete"))
                }
                Button(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("detail_edit_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Ubah", "Edit"))
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(tr("Hapus Transaksi?", "Delete Transaction?")) },
            text = {
                Text(
                    tr(
                        "Transaksi ${item.category?.name ?: ""} sebesar ${FormatUtils.formatRupiah(tx.amount, currency = currency)} akan dihapus permanen dan saldo langsung disesuaikan.",
                        "Transaction ${item.category?.name ?: ""} of ${FormatUtils.formatRupiah(tx.amount, currency = currency)} will be permanently deleted and your balance adjusted."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = flowColors.outflow)
                ) {
                    Text(tr("Ya, Hapus", "Yes, Delete"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }

    if (showFullReceipt && !tx.attachmentPath.isNullOrBlank()) {
        Dialog(
            onDismissRequest = { showFullReceipt = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { showFullReceipt = false },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = File(tx.attachmentPath),
                    contentDescription = stringResource(R.string.cd_receipt_preview),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { showFullReceipt = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val flowColors = LocalFlowColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = flowColors.subtleText
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookSwitcherSheet(
    books: List<BookWithStats>,
    activeBookId: Long?,
    onSelectBook: (Long) -> Unit,
    onCreateNewBook: () -> Unit,
    onDismiss: () -> Unit
) {
    val flowColors = LocalFlowColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = tr("Pilih Buku Kas", "Select Cash Book"),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = tr(
                    "Saldo dan ringkasan otomatis menyesuaikan buku aktif",
                    "Balance and summaries automatically follow the active book"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = flowColors.subtleText
            )
            Spacer(Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(books, key = { it.book.id }) { stats ->
                    val isSelected = stats.book.id == activeBookId
                    Surface(
                        onClick = {
                            onSelectBook(stats.book.id)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else flowColors.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("switch_book_${stats.book.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stats.book.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tr("${stats.transactionCount} transaksi", "${stats.transactionCount} tx"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = flowColors.subtleText
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = FormatUtils.formatRupiah(stats.currentBalance, currency = stats.book.currency),
                                    style = MoneyRowStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = tr("Aktif", "Active"),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = tr("Aktif", "Active"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onCreateNewBook()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("switcher_new_book_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Buat Buku Kas Baru", "Create New Cash Book"))
            }
        }
    }
}
