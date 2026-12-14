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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.BusinessRules
import com.example.core.LocalAppLang
import com.example.core.LocalAppStrings
import com.example.model.AccountId
import com.example.model.InventoryItem
import com.example.model.MarketplacePlatform
import com.example.model.Supplier
import com.example.ui.ErpWorkspaceData
import com.example.ui.components.BadgeTone
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.StatusPill
import com.example.ui.components.formatEgp
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchasingMarketplacesScreen(
    data: ErpWorkspaceData,
    selectedAccount: AccountId,
    consolidatedMode: Boolean,
    onAddSupplier: (String, String, Double, Double, String, String) -> Unit,
    onCreatePo: (Supplier, String, Double, Double, String, String, Double) -> Unit,
    onSyncLiveOrder: (MarketplacePlatform, InventoryItem?, String, String, String, Double, Long, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current

    var subTab by remember { mutableIntStateOf(0) }
    var showAddSupplierDialog by remember { mutableStateOf(false) }
    var poSupplier by remember { mutableStateOf<Supplier?>(null) }
    var showSyncOrderDialog by remember { mutableStateOf(false) }

    val scopedSuppliers = remember(data.suppliers, selectedAccount, consolidatedMode) {
        if (consolidatedMode) data.suppliers else data.suppliers.filter { it.accountId == selectedAccount.code }
    }
    val scopedPos = remember(data.purchaseOrders, selectedAccount, consolidatedMode) {
        if (consolidatedMode) data.purchaseOrders else data.purchaseOrders.filter { it.accountId == selectedAccount.code }
    }
    val scopedItems = remember(data.inventory, selectedAccount, consolidatedMode) {
        if (consolidatedMode) data.inventory else data.inventory.filter { it.accountId == selectedAccount.code }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryTabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text(strings.marketplacesTitle, maxLines = 1) })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text(strings.suppliersTitle, maxLines = 1) })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (subTab == 0) {
                item {
                    SectionTitleRow(
                        title = strings.marketplacesTitle,
                        actionLabel = if (consolidatedMode) null else strings.syncOrderAction,
                        onActionClick = { showSyncOrderDialog = true },
                        actionTestTag = "sync_marketplace_order_button"
                    )
                }

                // Channel summary cards
                items(data.channelScores, key = { it.platform.code }) { score ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = if (lang == AppLang.AR) score.platform.nameAr else score.platform.nameEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                StatusPill(
                                    text = "CIM ${score.cimEfficiencyScore}%",
                                    tone = if (score.cimEfficiencyScore >= 80) BadgeTone.SUCCESS else BadgeTone.WARNING
                                )
                            }
                            Text(
                                text = "${if (lang == AppLang.AR) "إجمالي المبيعات" else "Gross Sales"}: ${formatEgp(score.grossSalesEgp)} ${strings.egp}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${if (lang == AppLang.AR) "رصيد التسوية" else "Statement Net"}: ${formatEgp(score.statementNetEgp)} ${strings.egp} | ${score.ordersCount} ${strings.ordersLabel} | ${score.returnedUnits} ${strings.returnsLabel}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    SectionTitleRow(title = strings.reconciliationAlertsTitle)
                }

                items(data.marketplaceRecords, key = { it.id }) { rec ->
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
                                    text = "${rec.platform} · ${rec.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    text = rec.syncStatus,
                                    tone = if (rec.syncStatus == "ALERT") BadgeTone.ERROR else BadgeTone.SUCCESS
                                )
                            }
                            Text(
                                text = "Ref: ${rec.externalRef} | SKU: ${rec.sku} | ${rec.warehouseId}/${rec.accountId}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily)
                            )
                            rec.notes?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                // Suppliers & POs
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Text(
                            text = strings.partnerIncentiveHint,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                item {
                    SectionTitleRow(
                        title = "${strings.suppliersTitle} (${scopedSuppliers.size})",
                        actionLabel = if (consolidatedMode) null else strings.addSupplier,
                        onActionClick = { showAddSupplierDialog = true },
                        actionTestTag = "add_supplier_button"
                    )
                }

                items(scopedSuppliers, key = { it.id }) { sup ->
                    val remaining = (sup.totalRequiredEgp - sup.totalPaidEgp).coerceAtLeast(0.0)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                    Icon(Icons.Default.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text(
                                            text = if (lang == AppLang.AR) sup.nameAr else sup.nameEn,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${sup.paymentTerms} • ${sup.phone} • ${sup.accountId}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                                if (!consolidatedMode) {
                                    OutlinedButton(onClick = { poSupplier = sup }) {
                                        Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.newPurchaseOrder, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Text(
                                text = "${strings.requiredLabel}: ${formatEgp(sup.totalRequiredEgp)} | ${strings.paidLabel}: ${formatEgp(sup.totalPaidEgp)} | ${strings.remainingLabel}: ${formatEgp(remaining)} ${strings.egp}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = if (remaining > 0.0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                item {
                    SectionTitleRow(title = "${strings.purchaseOrdersTitle} (${scopedPos.size})")
                }

                items(scopedPos, key = { it.id }) { po ->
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
                                    text = "${po.poNumber} — ${po.supplierName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    text = po.status,
                                    tone = if (po.status == "PAID") BadgeTone.SUCCESS else BadgeTone.WARNING
                                )
                            }
                            Text(
                                text = "${formatEgp(po.paidAmountEgp)} / ${formatEgp(po.totalAmountEgp)} ${strings.egp} (${po.paymentMethod} · ${po.receiptRef})",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                            )
                            if (po.incentivePerPartnerEgp > 0.0) {
                                StatusPill(
                                    text = if (lang == AppLang.AR)
                                        "حافز الشريك: ${formatEgp(po.incentivePerPartnerEgp)} ج"
                                    else
                                        "Partner Incentive: ${formatEgp(po.incentivePerPartnerEgp)} EGP",
                                    tone = BadgeTone.INFO
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSupplierDialog) {
        AddSupplierDialog(
            onDismiss = { showAddSupplierDialog = false },
            onSave = { ar, en, req, paid, terms, phone ->
                onAddSupplier(ar, en, req, paid, terms, phone)
                showAddSupplierDialog = false
            }
        )
    }

    poSupplier?.let { sup ->
        CreatePoDialog(
            supplier = sup,
            onDismiss = { poSupplier = null },
            onSave = { poNo, total, paid, method, ref, incentive ->
                onCreatePo(sup, poNo, total, paid, method, ref, incentive)
                poSupplier = null
            }
        )
    }

    if (showSyncOrderDialog) {
        SyncLiveOrderDialog(
            items = scopedItems,
            onDismiss = { showSyncOrderDialog = false },
            onSync = { platform, matchedItem, orderRef, sku, title, amount, qty, returned ->
                onSyncLiveOrder(platform, matchedItem, orderRef, sku, title, amount, qty, returned)
                showSyncOrderDialog = false
            }
        )
    }
}

@Composable
private fun AddSupplierDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Double, Double, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current
    var nameAr by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var reqText by remember { mutableStateOf("0") }
    var paidText by remember { mutableStateOf("0") }
    var terms by remember { mutableStateOf("CREDIT_30") }
    var phone by remember { mutableStateOf("010") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addSupplier) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text(if (lang == AppLang.AR) "الاسم بالعربية" else "Arabic Name") }, singleLine = true)
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(if (lang == AppLang.AR) "الاسم بالإنجليزية" else "English Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = reqText, onValueChange = { reqText = it }, label = { Text(strings.requiredLabel) }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = paidText, onValueChange = { paidText = it }, label = { Text(strings.paidLabel) }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = terms, onValueChange = { terms = it }, label = { Text("Terms (CASH / CREDIT_30)") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (nameAr.isNotBlank() && nameEn.isNotBlank()) {
                    onSave(
                        nameAr, nameEn,
                        reqText.toDoubleOrNull() ?: 0.0,
                        paidText.toDoubleOrNull() ?: 0.0,
                        terms, phone
                    )
                }
            }) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.save)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun CreatePoDialog(
    supplier: Supplier,
    onDismiss: () -> Unit,
    onSave: (String, Double, Double, String, String, Double) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current
    var poNo by remember { mutableStateOf("PO-2026-${(100..999).random()}") }
    var totalText by remember { mutableStateOf("16000") }
    var paidText by remember { mutableStateOf("16000") }
    var method by remember { mutableStateOf("INSTAPAY") }
    var receiptRef by remember { mutableStateOf("") }

    val paidAmt = paidText.toDoubleOrNull() ?: 0.0
    val (minInc, maxInc) = BusinessRules.calculatePartnerIncentiveRange(paidAmt)
    var incentiveText by remember(paidAmt) {
        mutableStateOf(if (maxInc > 0.0) ((minInc + maxInc) / 2.0).toInt().toString() else "0")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.newPurchaseOrder}: ${if (lang == AppLang.AR) supplier.nameAr else supplier.nameEn}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = poNo, onValueChange = { poNo = it }, label = { Text("PO #") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = totalText, onValueChange = { totalText = it }, label = { Text("Total EGP") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = paidText, onValueChange = { paidText = it }, label = { Text("Paid EGP") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                if (maxInc > 0.0) {
                    StatusPill(
                        text = "Eligible Partner Tier: ${minInc.toInt()} - ${maxInc.toInt()} EGP",
                        tone = BadgeTone.SUCCESS
                    )
                }
                OutlinedTextField(value = incentiveText, onValueChange = { incentiveText = it }, label = { Text("Partner Incentive EGP") }, singleLine = true)
                OutlinedTextField(value = method, onValueChange = { method = it }, label = { Text("Payment Method") }, singleLine = true)
                OutlinedTextField(value = receiptRef, onValueChange = { receiptRef = it }, label = { Text("Receipt Ref") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                val tot = totalText.toDoubleOrNull() ?: 0.0
                val paid = paidText.toDoubleOrNull() ?: 0.0
                val inc = (incentiveText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 2000.0)
                if (tot > 0.0) {
                    onSave(poNo, tot, paid, method, receiptRef, inc)
                }
            }) { Text(strings.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun SyncLiveOrderDialog(
    items: List<InventoryItem>,
    onDismiss: () -> Unit,
    onSync: (MarketplacePlatform, InventoryItem?, String, String, String, Double, Long, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current
    var platform by remember { mutableStateOf(MarketplacePlatform.AMAZON) }
    var selectedItem by remember { mutableStateOf(items.firstOrNull()) }
    var orderRef by remember { mutableStateOf("ORD-${(10000..99999).random()}") }
    var qtyText by remember { mutableStateOf("1") }
    var returned by remember { mutableStateOf(false) }

    val unitPrice = when (platform) {
        MarketplacePlatform.AMAZON -> selectedItem?.amazonPriceEgp ?: 500.0
        MarketplacePlatform.NOON -> selectedItem?.noonPriceEgp ?: 500.0
        MarketplacePlatform.JUMIA -> selectedItem?.jumiaPriceEgp ?: 500.0
    }
    val qty = qtyText.toLongOrNull()?.coerceAtLeast(1L) ?: 1L
    val total = unitPrice * qty

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.syncOrderAction) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MarketplacePlatform.entries.forEach { p ->
                        FilterChip(
                            selected = platform == p,
                            onClick = { platform = p },
                            label = { Text(p.code, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (items.isNotEmpty()) {
                    Text(
                        text = if (lang == AppLang.AR) "ربط الصنف:" else "Matched SKU:",
                        style = MaterialTheme.typography.labelMedium
                    )
                    items.take(3).forEach { itItem ->
                        FilterChip(
                            selected = selectedItem?.id == itItem.id,
                            onClick = { selectedItem = itItem },
                            label = {
                                Text(
                                    "${itItem.sku} (${itItem.physicalQty} left)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(value = orderRef, onValueChange = { orderRef = it }, label = { Text("Order Ref") }, singleLine = true)
                OutlinedTextField(value = qtyText, onValueChange = { qtyText = it }, label = { Text("Qty") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = returned, onCheckedChange = { returned = it })
                    Text(if (lang == AppLang.AR) "طلب مرتجع من المنصة" else "Marketplace Return", style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    text = "${formatEgp(total)} ${strings.egp}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSync(
                    platform,
                    selectedItem,
                    orderRef,
                    selectedItem?.sku ?: "UNMAPPED",
                    selectedItem?.nameEn ?: "Channel Order",
                    total,
                    qty,
                    returned
                )
            }) {
                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.save)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
