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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Print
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.BusinessRules
import com.example.core.LocalAppLang
import com.example.core.LocalAppStrings
import com.example.model.AccountId
import com.example.model.CustodyEntryType
import com.example.ui.ErpWorkspaceData
import com.example.ui.components.BadgeTone
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PrintableReportDialog
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.StatusPill
import com.example.ui.components.formatEgp
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(
    data: ErpWorkspaceData,
    selectedAccount: AccountId,
    consolidatedMode: Boolean,
    onAddCustodyEntry: (
        entryType: CustodyEntryType,
        category: String,
        title: String,
        amountEgp: Double,
        outbound: Boolean,
        applyInstaPayFee: Boolean,
        receiptRef: String,
        exclusiveNote: String,
        entryDate: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current

    var subTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showPrintDialog by remember { mutableStateOf(false) }
    var calcAmount by remember { mutableStateOf("5000") }

    val summary = remember(data.custodyEntries, selectedAccount) {
        BusinessRules.calculateCustodySummary(selectedAccount.warehouseId, selectedAccount, data.custodyEntries)
    }

    val scopedEntries = remember(data.custodyEntries, selectedAccount, consolidatedMode) {
        if (consolidatedMode) data.custodyEntries
        else data.custodyEntries.filter { it.accountId == selectedAccount.code }
    }

    val scopedWorklog = remember(data.worklog, selectedAccount, consolidatedMode) {
        if (consolidatedMode) data.worklog
        else data.worklog.filter { it.accountId == selectedAccount.code }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryTabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text(strings.custodyTitle, maxLines = 1) })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text(strings.worklogTitle, maxLines = 1) })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (subTab == 0) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (consolidatedMode) strings.consolidatedAdminView
                                    else if (lang == AppLang.AR) "${selectedAccount.warehouseId.nameAr} · ${selectedAccount.nameAr}"
                                    else "${selectedAccount.warehouseId.nameEn} · ${selectedAccount.nameEn}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { showPrintDialog = true }) {
                                    Icon(
                                        Icons.Default.Print,
                                        contentDescription = strings.printSummary,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Text(
                                text = strings.custodyFormulaHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                if (!consolidatedMode) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiMetricCard(
                                title = strings.totalFunding,
                                value = "${formatEgp(summary.fundingTotalEgp)} ${strings.egp}",
                                icon = Icons.Default.AccountBalanceWallet,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                title = strings.remainingBalance,
                                value = "${formatEgp(summary.remainingBalanceEgp)} ${strings.egp}",
                                subtitle = "${strings.totalTransferFees}: ${formatEgp(summary.transferFeesTotalEgp)}",
                                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    // Admin consolidated read-only breakdown per isolated account
                    items(AccountId.entries) { acc ->
                        val accSummary = BusinessRules.calculateCustodySummary(acc.warehouseId, acc, data.custodyEntries)
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${acc.warehouseId.code} · ${if (lang == AppLang.AR) acc.nameAr else acc.nameEn}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${strings.totalFunding}: ${formatEgp(accSummary.fundingTotalEgp)} | ${strings.totalSettlements}: ${formatEgp(accSummary.settlementsTotalEgp)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${formatEgp(accSummary.remainingBalanceEgp)} ${strings.egp}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // InstaPay & Fuel Rule Cards
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.instapayCalcTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            val parsedAmt = calcAmount.toDoubleOrNull() ?: 0.0
                            val fee = BusinessRules.calculateInstaPayFee(parsedAmt, outbound = true)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = calcAmount,
                                    onValueChange = { calcAmount = it },
                                    label = { Text(if (lang == AppLang.AR) "مبلغ التحويل الصادر" else "Outbound Amount") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    text = "${formatEgp(fee)} ${strings.egp}",
                                    tone = BadgeTone.INFO
                                )
                            }
                            Text(
                                text = strings.fuelRuleBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                item {
                    SectionTitleRow(
                        title = "${strings.custodyTitle} (${scopedEntries.size})",
                        actionLabel = if (consolidatedMode) null else strings.addCustodyEntry,
                        onActionClick = { showAddDialog = true },
                        actionTestTag = "add_custody_button"
                    )
                }

                items(scopedEntries, key = { it.id }) { entry ->
                    val isFunding = entry.entryType == CustodyEntryType.FUNDING.code ||
                        entry.entryType == CustodyEntryType.ADDITION.code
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
                                Text(
                                    text = entry.itemTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    text = "${if (isFunding) "+" else "-"}${formatEgp(entry.amountEgp)} ${strings.egp}",
                                    tone = if (isFunding) BadgeTone.SUCCESS else BadgeTone.WARNING
                                )
                            }
                            Text(
                                text = entry.exclusiveNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${entry.warehouseId}/${entry.accountId} • Ref: ${entry.receiptRef} • ${entry.entryDate} • Fee: ${formatEgp(entry.transferFeeEgp)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            } else {
                item {
                    SectionTitleRow(title = "${strings.worklogTitle} (${scopedWorklog.size})")
                }
                items(scopedWorklog, key = { it.id }) { log ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "[${log.module}] ${log.actionTitle}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = log.details,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${log.warehouseId}/${log.accountId} • Role: ${log.actorRole}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddCustodyDialog(
            selectedAccount = selectedAccount,
            onDismiss = { showAddDialog = false },
            onSave = { type, cat, title, amt, outbound, applyFee, ref, note, date ->
                onAddCustodyEntry(type, cat, title, amt, outbound, applyFee, ref, note, date)
                showAddDialog = false
            }
        )
    }

    if (showPrintDialog) {
        val report = buildString {
            appendLine("=== CUSTODY STATEMENT (${selectedAccount.warehouseId.code} / ${selectedAccount.code}) ===")
            appendLine("Funding + Additions: ${formatEgp(summary.fundingTotalEgp)} EGP")
            appendLine("Settlements + Outbound Fees: ${formatEgp(summary.settlementsTotalEgp)} EGP")
            appendLine("InstaPay Fees: ${formatEgp(summary.transferFeesTotalEgp)} EGP")
            appendLine("Remaining Balance: ${formatEgp(summary.remainingBalanceEgp)} EGP")
            appendLine("--- Ledger Entries ---")
            scopedEntries.forEach {
                appendLine("[${it.entryDate}] ${it.entryType} | ${it.itemTitle} | ${formatEgp(it.amountEgp)} EGP | Ref: ${it.receiptRef}")
            }
        }
        PrintableReportDialog(
            title = strings.custodyTitle,
            reportBody = report,
            onDismiss = { showPrintDialog = false }
        )
    }
}

@Composable
private fun AddCustodyDialog(
    selectedAccount: AccountId,
    onDismiss: () -> Unit,
    onSave: (CustodyEntryType, String, String, Double, Boolean, Boolean, String, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current
    var entryType by remember { mutableStateOf(CustodyEntryType.SETTLEMENT) }
    var category by remember { mutableStateOf("OPERATING") }
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var applyInstaPay by remember { mutableStateOf(true) }
    var receiptRef by remember { mutableStateOf("") }
    var exclusiveNote by remember {
        mutableStateOf(
            if (lang == AppLang.AR) "مصروف حصري من عهدة ${selectedAccount.nameAr} فقط"
            else "Exclusive to ${selectedAccount.code} custody only"
        )
    }
    var entryDate by remember { mutableStateOf("2026-12-14") }

    val outbound = entryType == CustodyEntryType.SETTLEMENT || entryType == CustodyEntryType.TRANSFER_FEE
    val previewAmt = amountText.toDoubleOrNull() ?: 0.0
    val previewFee = if (outbound && applyInstaPay) BusinessRules.calculateInstaPayFee(previewAmt, true) else 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.addCustodyEntry} (${selectedAccount.code})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(CustodyEntryType.SETTLEMENT, CustodyEntryType.FUNDING, CustodyEntryType.ADDITION).forEach { t ->
                        FilterChip(
                            selected = entryType == t,
                            onClick = { entryType = t },
                            label = { Text(t.code, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (selectedAccount.warehouseId.code == "WH37") {
                    OutlinedButton(
                        onClick = {
                            entryType = CustodyEntryType.SETTLEMENT
                            category = "FUEL"
                            title = "بنزين سيارة XFOUNDER (افتراضي مخزن 37)"
                            amountText = BusinessRules.DEFAULT_WH37_FUEL_EGP.toInt().toString()
                            applyInstaPay = false
                            exclusiveNote = "فاتورة م37 بلا ذكر مخزن = 160ج من عهدة م37 فقط"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.LocalGasStation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (lang == AppLang.AR) "تعبئة بنزين XFOUNDER م37 (160ج)" else "XFOUNDER WH37 Fuel Preset (160 EGP)")
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (lang == AppLang.AR) "البند" else "Item / Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(if (lang == AppLang.AR) "المبلغ (ج.م)" else "Amount (EGP)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (outbound) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = applyInstaPay, onCheckedChange = { applyInstaPay = it })
                        Text(
                            text = if (lang == AppLang.AR) "إضافة رسوم إنستاباي (${formatEgp(previewFee)} ج)"
                            else "Apply InstaPay fee (${formatEgp(previewFee)} EGP)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                OutlinedTextField(
                    value = receiptRef,
                    onValueChange = { receiptRef = it },
                    label = { Text(if (lang == AppLang.AR) "مرجع الإيصال" else "Receipt Ref") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = exclusiveNote,
                    onValueChange = { exclusiveNote = it },
                    label = { Text(if (lang == AppLang.AR) "ملاحظة حصرية للكيان" else "Entity Exclusive Note") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && amt > 0.0) {
                        onSave(entryType, category, title, amt, outbound, applyInstaPay, receiptRef, exclusiveNote, entryDate)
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
