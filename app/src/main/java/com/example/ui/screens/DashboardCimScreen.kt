package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLang
import com.example.core.BusinessRules
import com.example.core.LocalAppLang
import com.example.core.LocalAppStrings
import com.example.model.AccountId
import com.example.model.CrmCategory
import com.example.model.CrmPriority
import com.example.model.CrmStatus
import com.example.ui.ErpWorkspaceData
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptySeedBanner
import com.example.ui.components.IntegrityStatusBanner
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PrintableReportDialog
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.StatusPill
import com.example.ui.components.formatEgp
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun DashboardCimScreen(
    data: ErpWorkspaceData,
    selectedAccount: AccountId,
    consolidatedMode: Boolean,
    isBusy: Boolean,
    onSeedBaseline: () -> Unit,
    onAddCrm: (category: String, title: String, channel: String, priority: String, valueEgp: Double, action: String) -> Unit,
    onAdvanceCrmStatus: (crmId: String, nextStatus: String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current

    var showAddCrmDialog by remember { mutableStateOf(false) }
    var showPrintDialog by remember { mutableStateOf(false) }

    val scopedInventory = remember(data.inventory, selectedAccount, consolidatedMode) {
        if (consolidatedMode) data.inventory
        else data.inventory.filter { it.accountId == selectedAccount.code }
    }
    val scopedCustody = remember(data.custodyEntries, selectedAccount, consolidatedMode) {
        if (consolidatedMode) {
            AccountId.entries.sumOf {
                BusinessRules.calculateCustodySummary(it.warehouseId, it, data.custodyEntries).remainingBalanceEgp
            }
        } else {
            BusinessRules.calculateCustodySummary(selectedAccount.warehouseId, selectedAccount, data.custodyEntries).remainingBalanceEgp
        }
    }
    val totalUnits = scopedInventory.sumOf { it.physicalQty }
    val totalGrossSales = data.marketplaceRecords.sumOf { it.grossSalesEgp }
    val scopedCrm = remember(data.crmRecords, selectedAccount, consolidatedMode) {
        if (consolidatedMode) data.crmRecords
        else data.crmRecords.filter { it.accountId == selectedAccount.code }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (data.inventory.isEmpty() && data.marketplaceRecords.isEmpty()) {
            item {
                EmptySeedBanner(onSeedClick = onSeedBaseline, isBusy = isBusy)
            }
        }

        // Executive Banner + Print
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (consolidatedMode) strings.consolidatedAdminView
                                else if (lang == AppLang.AR) "${selectedAccount.warehouseId.nameAr} · ${selectedAccount.nameAr}"
                                else "${selectedAccount.warehouseId.nameEn} · ${selectedAccount.nameEn}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = strings.isolatedAccountBadge,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showPrintDialog = true },
                            modifier = Modifier.testTag("print_executive_report")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = strings.printSummary)
                        }
                    }

                    Image(
                        painter = painterResource(id = R.drawable.img_erp_hero_1797268340651),
                        contentDescription = strings.appTitle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }

        // Self-Integrity Check Banner
        item {
            val report = data.integrityReport
            val detailLine = if (lang == AppLang.AR) {
                "حسابات معزولة: ${report.isolatedAccountCount} • فروقات جرد: ${report.stockMismatchCount} • تنبيهات منصات: ${report.marketplaceAlertsCount} • مخالفات رواتب: ${report.salaryRuleViolations}"
            } else {
                "Isolated accounts: ${report.isolatedAccountCount} • Count variances: ${report.stockMismatchCount} • Channel alerts: ${report.marketplaceAlertsCount} • Salary violations: ${report.salaryRuleViolations}"
            }
            IntegrityStatusBanner(passed = report.passed, details = detailLine)
        }

        // Top KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    title = if (lang == AppLang.AR) "الرصيد الفعلي" else "Physical Units",
                    value = "$totalUnits",
                    subtitle = "${scopedInventory.size} SKUs",
                    icon = Icons.Default.Inventory,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = strings.remainingBalance,
                    value = "${formatEgp(scopedCustody)} ${strings.egp}",
                    subtitle = if (consolidatedMode) "All Custodies" else selectedAccount.code,
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiMetricCard(
                    title = if (lang == AppLang.AR) "مبيعات المنصات" else "Channel Sales",
                    value = formatEgp(totalGrossSales),
                    subtitle = strings.egp,
                    icon = Icons.Default.Storefront,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = if (lang == AppLang.AR) "تنبيهات CIM" else "CIM Actions",
                    value = "${data.cimRecommendations.size}",
                    subtitle = "${scopedCrm.count { it.status != "RESOLVED" }} CRM Open",
                    icon = Icons.Default.AutoGraph,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // CIM Optimizer & Channel Scores
        item {
            SectionTitleRow(title = strings.cimTitle)
            Text(
                text = strings.cimSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.cimChannelScoresTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    data.channelScores.forEach { score ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (lang == AppLang.AR) score.platform.nameAr else score.platform.nameEn,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                StatusPill(
                                    text = "CIM ${score.cimEfficiencyScore}/100 · ${score.returnRatePercent}% ${strings.returnsLabel}",
                                    tone = when {
                                        score.cimEfficiencyScore >= 80 -> BadgeTone.SUCCESS
                                        score.cimEfficiencyScore >= 65 -> BadgeTone.WARNING
                                        else -> BadgeTone.ERROR
                                    }
                                )
                            }
                            LinearProgressIndicator(
                                progress = { score.cimEfficiencyScore / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(99.dp))
                            )
                            Text(
                                text = "${score.ordersCount} ${strings.ordersLabel} • Net: ${formatEgp(score.statementNetEgp)} ${strings.egp}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Best-Practice CRM & CIM Blueprint
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = strings.cimBestPracticesTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    val practices = if (lang == AppLang.AR) {
                        listOf(
                            "1. توحيد هوية الصنف (SKU ↔ ASIN): ربط الـ 9 أكواد المفقودة على أمازون لمنع أي فروقات في كشف الحساب.",
                            "2. حلقة إغلاق المرتجعات وSafe-T: فرز كل مرتجع (قابل للبيع/تالف/تجميع) مع تصوير الإيصال لرفع مطالبات أمازون وجوميا آليًا.",
                            "3. بطاقة أداء الموردين والشركاء: ربط أوامر الشراء بمهلة التجهيز (< ساعتين وفق كتيب HR) وحساب حافز الشركاء تلقائيًا.",
                            "4. إعادة التموين الاستباقي (CIM): توجيه الكميات أولاً للقناة الأعلى هامشًا قبل نفاد الرصيد لحماية تقييم البائع."
                        )
                    } else {
                        listOf(
                            "1. Unified SKU ↔ ASIN Identity: Map the 9 unlinked Amazon SKUs to eliminate statement gaps.",
                            "2. Closed-Loop Return & Safe-T Triage: Classify every return (Resellable/Damaged/Assembly) to auto-trigger reimbursement claims.",
                            "3. Supplier SLA & Partner Ledger: Link POs to <2h dispatch SLA (HR Handbook KPI) and tiered partner incentives.",
                            "4. Proactive CIM Stock Routing: Allocate scarce inventory to highest-margin channel before stockout penalties."
                        )
                    }
                    practices.forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // CIM SKU Recommendations
        if (data.cimRecommendations.isNotEmpty()) {
            item {
                SectionTitleRow(title = strings.cimSkuActionsTitle)
            }
            items(data.cimRecommendations, key = { it.itemId }) { rec ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                                text = "${rec.sku} — ${if (lang == AppLang.AR) rec.nameAr else rec.nameEn}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(
                                text = "Score ${rec.urgencyScore}",
                                tone = if (rec.urgencyScore >= 75) BadgeTone.ERROR else BadgeTone.WARNING
                            )
                        }
                        Text(
                            text = if (lang == AppLang.AR) rec.reasonAr else rec.reasonEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${rec.warehouseId.code} · ${rec.accountId.code} | Best: ${rec.bestChannel.code} (+${rec.bestMarginPercent}%)",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // CRM & Claims Section
        item {
            SectionTitleRow(
                title = strings.crmClaimsTitle,
                actionLabel = strings.addCrmRecord,
                onActionClick = { showAddCrmDialog = true },
                actionTestTag = "add_crm_button"
            )
        }

        items(scopedCrm, key = { it.id }) { crm ->
            val nextStatus = when (crm.status) {
                "OPEN" -> "IN_PROGRESS"
                "IN_PROGRESS" -> "RESOLVED"
                else -> "OPEN"
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.SupportAgent,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = crm.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        StatusPill(
                            text = crm.status,
                            tone = when (crm.status) {
                                "RESOLVED" -> BadgeTone.SUCCESS
                                "IN_PROGRESS" -> BadgeTone.WARNING
                                else -> BadgeTone.ERROR
                            }
                        )
                    }
                    Text(
                        text = crm.recommendedAction,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${crm.channel} · ${crm.accountId} · ${formatEgp(crm.valueEgp)} ${strings.egp}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = { onAdvanceCrmStatus(crm.id, nextStatus) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (lang == AppLang.AR) "تحديث الحالة" else "Next Stage",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddCrmDialog) {
        AddCrmDialog(
            onDismiss = { showAddCrmDialog = false },
            onSave = { cat, title, channel, priority, value, action ->
                onAddCrm(cat, title, channel, priority, value, action)
                showAddCrmDialog = false
            }
        )
    }

    if (showPrintDialog) {
        val summary = buildString {
            appendLine("=== SHAHBANDAR ERP EXECUTIVE REPORT ===")
            appendLine("Scope: ${if (consolidatedMode) "CONSOLIDATED (ADMIN)" else "${selectedAccount.warehouseId.code} / ${selectedAccount.code}"}")
            appendLine("Physical Units: $totalUnits (${scopedInventory.size} SKUs)")
            appendLine("Custody Remaining: ${formatEgp(scopedCustody)} EGP")
            appendLine("Self-Integrity Check: ${if (data.integrityReport.passed) "PASSED" else "WARNINGS"}")
            appendLine("--- Channel CIM Scores ---")
            data.channelScores.forEach {
                appendLine("${it.platform.code}: Score ${it.cimEfficiencyScore}/100 | Orders ${it.ordersCount} | Net ${formatEgp(it.statementNetEgp)} EGP")
            }
            appendLine("--- Open CRM & Claims (${scopedCrm.size}) ---")
            scopedCrm.forEach {
                appendLine("[${it.status}] ${it.title} (${formatEgp(it.valueEgp)} EGP)")
            }
        }
        PrintableReportDialog(
            title = strings.printSummary,
            reportBody = summary,
            onDismiss = { showPrintDialog = false }
        )
    }
}

@Composable
private fun AddCrmDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Double, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current
    var title by remember { mutableStateOf("") }
    var channel by remember { mutableStateOf("AMAZON") }
    var category by remember { mutableStateOf(CrmCategory.MARKETPLACE_CLAIM.code) }
    var priority by remember { mutableStateOf(CrmPriority.HIGH.code) }
    var valueText by remember { mutableStateOf("0") }
    var action by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addCrmRecord) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (lang == AppLang.AR) "العنوان / رقم المطالبة" else "Title / Claim Ref") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("AMAZON", "NOON", "JUMIA").forEach { ch ->
                        OutlinedButton(
                            onClick = { channel = ch },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(4.dp)
                        ) {
                            Text(
                                text = ch,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (channel == ch) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = { Text(if (lang == AppLang.AR) "القيمة (ج.م)" else "Value (EGP)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = action,
                    onValueChange = { action = it },
                    label = { Text(if (lang == AppLang.AR) "الإجراء المقترح" else "Recommended Action") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val v = valueText.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && action.isNotBlank()) {
                        onSave(category, title, channel, priority, v, action)
                    }
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
