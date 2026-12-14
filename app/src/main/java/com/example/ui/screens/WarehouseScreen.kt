package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.LocalAppLang
import com.example.core.LocalAppStrings
import com.example.model.AccountId
import com.example.model.InventoryItem
import com.example.model.MovementType
import com.example.model.ReturnClassification
import com.example.ui.ErpWorkspaceData
import com.example.ui.components.BadgeTone
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.StatusPill
import com.example.ui.components.formatEgp
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WarehouseScreen(
    data: ErpWorkspaceData,
    selectedAccount: AccountId,
    consolidatedMode: Boolean,
    onAddSku: (
        sku: String,
        nameAr: String,
        nameEn: String,
        family: String,
        qty: Long,
        minThreshold: Long,
        cost: Double,
        amzPrice: Double,
        noonPrice: Double,
        jumiaPrice: Double,
        asin: String?
    ) -> Unit,
    onReconcileCount: (item: InventoryItem, newPhysical: Long, alignSystem: Boolean) -> Unit,
    onRecordMovement: (
        item: InventoryItem,
        type: MovementType,
        qty: Long,
        returnClass: ReturnClassification,
        ref: String,
        platform: String,
        performedBy: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current

    var subTab by remember { mutableIntStateOf(0) }
    var showAddSkuDialog by remember { mutableStateOf(false) }
    var movementItem by remember { mutableStateOf<InventoryItem?>(null) }
    var reconcileItem by remember { mutableStateOf<InventoryItem?>(null) }

    val scopedItems = remember(data.inventory, selectedAccount, consolidatedMode) {
        if (consolidatedMode) data.inventory else data.inventory.filter { it.accountId == selectedAccount.code }
    }
    val scopedMovements = remember(data.movements, selectedAccount, consolidatedMode) {
        if (consolidatedMode) data.movements else data.movements.filter { it.accountId == selectedAccount.code }
    }
    val returnsOnly = remember(scopedMovements) {
        scopedMovements.filter { it.movementType == MovementType.RETURN.code }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryTabRow(selectedTabIndex = subTab) {
            Tab(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                text = { Text(strings.inventoryTitle, maxLines = 1) }
            )
            Tab(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                text = { Text(strings.movementsTitle, maxLines = 1) }
            )
            Tab(
                selected = subTab == 2,
                onClick = { subTab = 2 },
                text = { Text(strings.returnsTriageTitle, maxLines = 1) }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (subTab) {
                0 -> {
                    item {
                        SectionTitleRow(
                            title = "${strings.inventoryTitle} (${scopedItems.size})",
                            actionLabel = if (consolidatedMode) null else strings.addSku,
                            onActionClick = { showAddSkuDialog = true },
                            actionTestTag = "add_sku_button"
                        )
                    }
                    items(scopedItems, key = { it.id }) { item ->
                        val lowStock = item.physicalQty <= item.minThreshold
                        val variance = item.systemQty - item.physicalQty
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Default.Inventory2,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Column {
                                            Text(
                                                text = if (lang == AppLang.AR) item.nameAr else item.nameEn,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (lang == AppLang.AR) item.nameEn else item.nameAr,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    StatusPill(
                                        text = "${item.warehouseId} · ${item.accountId}",
                                        tone = BadgeTone.INFO
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "SKU: ${item.sku}" + (item.asin?.let { " | ASIN: $it" } ?: " | NO ASIN"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = if (item.asin == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (lowStock) {
                                        StatusPill(strings.lowStockAlert, BadgeTone.ERROR)
                                    } else if (variance != 0L) {
                                        StatusPill("Var $variance", BadgeTone.WARNING)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${strings.systemQty}: ${item.systemQty}  |  ${strings.physicalQty}: ${item.physicalQty}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (!consolidatedMode) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            IconButton(onClick = { reconcileItem = item }) {
                                                Icon(Icons.Default.Edit, contentDescription = strings.reconcileCount)
                                            }
                                            IconButton(onClick = { movementItem = item }) {
                                                Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = strings.logMovementBeforeExec)
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "AMZ ${formatEgp(item.amazonPriceEgp)} | NOON ${formatEgp(item.noonPriceEgp)} | JUM ${formatEgp(item.jumiaPriceEgp)} ${strings.egp}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        SectionTitleRow(
                            title = strings.movementsTitle,
                            actionLabel = if (!consolidatedMode && scopedItems.isNotEmpty()) strings.logMovementBeforeExec else null,
                            onActionClick = { movementItem = scopedItems.firstOrNull() },
                            actionTestTag = "log_movement_button"
                        )
                    }
                    items(scopedMovements, key = { it.id }) { mov ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${mov.sku} — ${if (lang == AppLang.AR) mov.itemNameAr else mov.itemNameEn}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusPill(
                                        text = "${mov.movementType} x${mov.qty}",
                                        tone = when (mov.movementType) {
                                            "IN" -> BadgeTone.SUCCESS
                                            "RETURN" -> BadgeTone.WARNING
                                            else -> BadgeTone.INFO
                                        }
                                    )
                                }
                                Text(
                                    text = "Ref: ${mov.referenceNo} • ${mov.platform} • ${mov.warehouseId}/${mov.accountId}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                StatusPill(
                                    text = if (mov.preLogged) (if (lang == AppLang.AR) "مسجل قبل التنفيذ ✓" else "Pre-Logged ✓") else "UNLOGGED LOSS",
                                    tone = if (mov.preLogged) BadgeTone.SUCCESS else BadgeTone.ERROR
                                )
                            }
                        }
                    }
                }

                else -> {
                    item {
                        SectionTitleRow(
                            title = strings.returnsTriageTitle,
                            actionLabel = if (!consolidatedMode && scopedItems.isNotEmpty()) strings.logMovementBeforeExec else null,
                            onActionClick = { movementItem = scopedItems.firstOrNull() }
                        )
                    }
                    items(returnsOnly, key = { it.id }) { ret ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.AssignmentReturn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Column {
                                        Text(
                                            text = "${ret.sku} (x${ret.qty})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${ret.platform} • Ref ${ret.referenceNo}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                                StatusPill(
                                    text = ret.returnClassification,
                                    tone = when (ret.returnClassification) {
                                        "RESELLABLE" -> BadgeTone.SUCCESS
                                        "DAMAGED" -> BadgeTone.ERROR
                                        else -> BadgeTone.WARNING
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSkuDialog) {
        AddSkuDialog(
            onDismiss = { showAddSkuDialog = false },
            onSave = { sku, nameAr, nameEn, family, qty, minT, cost, amz, noon, jum, asin ->
                onAddSku(sku, nameAr, nameEn, family, qty, minT, cost, amz, noon, jum, asin)
                showAddSkuDialog = false
            }
        )
    }

    reconcileItem?.let { item ->
        ReconcileCountDialog(
            item = item,
            onDismiss = { reconcileItem = null },
            onConfirm = { newQty, align ->
                onReconcileCount(item, newQty, align)
                reconcileItem = null
            }
        )
    }

    movementItem?.let { item ->
        PreLogMovementDialog(
            item = item,
            onDismiss = { movementItem = null },
            onConfirm = { type, qty, retClass, ref, platform, who ->
                onRecordMovement(item, type, qty, retClass, ref, platform, who)
                movementItem = null
            }
        )
    }
}

@Composable
private fun AddSkuDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Long, Long, Double, Double, Double, Double, String?) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current
    var sku by remember { mutableStateOf("") }
    var nameAr by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var family by remember { mutableStateOf("GENERAL") }
    var qty by remember { mutableStateOf("20") }
    var minT by remember { mutableStateOf("5") }
    var cost by remember { mutableStateOf("250") }
    var amz by remember { mutableStateOf("420") }
    var noon by remember { mutableStateOf("400") }
    var jum by remember { mutableStateOf("395") }
    var asin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addSku) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU") }, singleLine = true)
                OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text(if (lang == AppLang.AR) "الاسم بالعربية" else "Arabic Name") }, singleLine = true)
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(if (lang == AppLang.AR) "الاسم بالإنجليزية" else "English Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Qty") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = minT, onValueChange = { minT = it }, label = { Text("Min") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Cost") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = amz, onValueChange = { amz = it }, label = { Text("Amz") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = noon, onValueChange = { noon = it }, label = { Text("Noon") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = jum, onValueChange = { jum = it }, label = { Text("Jumia") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = asin, onValueChange = { asin = it }, label = { Text("Amazon ASIN (Optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (sku.isNotBlank() && nameAr.isNotBlank() && nameEn.isNotBlank()) {
                        onSave(
                            sku, nameAr, nameEn, family,
                            qty.toLongOrNull() ?: 0L,
                            minT.toLongOrNull() ?: 5L,
                            cost.toDoubleOrNull() ?: 0.0,
                            amz.toDoubleOrNull() ?: 0.0,
                            noon.toDoubleOrNull() ?: 0.0,
                            jum.toDoubleOrNull() ?: 0.0,
                            asin.ifBlank { null }
                        )
                    }
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.save)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun ReconcileCountDialog(
    item: InventoryItem,
    onDismiss: () -> Unit,
    onConfirm: (Long, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current
    var qtyText by remember { mutableStateOf(item.physicalQty.toString()) }
    var alignSystem by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.reconcileCount}: ${item.sku}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text(strings.physicalQty) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = alignSystem, onCheckedChange = { alignSystem = it })
                    Text(
                        text = if (lang == AppLang.AR) "تحديث رصيد النظام ليطابق الفعلي" else "Align system balance to physical count",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(qtyText.toLongOrNull() ?: item.physicalQty, alignSystem)
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun PreLogMovementDialog(
    item: InventoryItem,
    onDismiss: () -> Unit,
    onConfirm: (MovementType, Long, ReturnClassification, String, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current
    var type by remember { mutableStateOf(MovementType.OUT) }
    var qtyText by remember { mutableStateOf("1") }
    var retClass by remember { mutableStateOf(ReturnClassification.RESELLABLE) }
    var ref by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("AMAZON") }
    var performer by remember { mutableStateOf("Warehouse Op") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.logMovementBeforeExec}: ${item.sku}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MovementType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.code, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text("Qty") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (type == MovementType.RETURN) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            ReturnClassification.RESELLABLE,
                            ReturnClassification.DAMAGED,
                            ReturnClassification.NEEDS_ASSEMBLY
                        ).forEach { rc ->
                            FilterChip(
                                selected = retClass == rc,
                                onClick = { retClass = rc },
                                label = {
                                    Text(
                                        text = if (lang == AppLang.AR) rc.nameAr else rc.nameEn,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = ref,
                    onValueChange = { ref = it },
                    label = { Text(if (lang == AppLang.AR) "رقم الطلب / الإذن" else "Order / Permit Ref") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = platform,
                    onValueChange = { platform = it },
                    label = { Text(if (lang == AppLang.AR) "القناة (AMAZON/NOON/JUMIA/WAREHOUSE)" else "Channel") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = performer,
                    onValueChange = { performer = it },
                    label = { Text(if (lang == AppLang.AR) "اسم المسجل" else "Performed By") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val q = qtyText.toLongOrNull()?.coerceAtLeast(1L) ?: 1L
                val finalRet = if (type == MovementType.RETURN) retClass else ReturnClassification.NONE
                onConfirm(type, q, finalRet, ref, platform, performer)
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
