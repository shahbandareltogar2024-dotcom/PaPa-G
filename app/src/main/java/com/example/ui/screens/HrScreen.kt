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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.BusinessRules
import com.example.core.EvaluationTier
import com.example.core.LocalAppLang
import com.example.core.LocalAppStrings
import com.example.model.HrEmployee
import com.example.model.WarehouseId
import com.example.ui.ErpWorkspaceData
import com.example.ui.components.BadgeTone
import com.example.ui.components.PrintableReportDialog
import com.example.ui.components.SectionTitleRow
import com.example.ui.components.StatusPill
import com.example.ui.components.formatEgp
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HrScreen(
    data: ErpWorkspaceData,
    selectedWarehouse: WarehouseId,
    consolidatedMode: Boolean,
    onAddEmployee: (String, String, Long, String, String, WarehouseId, Double, Double) -> Unit,
    onLogAttendance: (HrEmployee, String, String, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current

    var subTab by remember { mutableIntStateOf(0) }
    var showAddEmpDialog by remember { mutableStateOf(false) }
    var attendanceEmp by remember { mutableStateOf<HrEmployee?>(null) }
    var showPayrollPrintDialog by remember { mutableStateOf(false) }

    val scopedEmployees = remember(data.employees, selectedWarehouse, consolidatedMode) {
        if (consolidatedMode) data.employees
        else data.employees.filter { it.warehouseId == selectedWarehouse.code }
    }
    val scopedAttendance = remember(data.attendance, selectedWarehouse, consolidatedMode) {
        if (consolidatedMode) data.attendance
        else data.attendance.filter { it.warehouseId == selectedWarehouse.code }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryTabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text(strings.payrollTitle, maxLines = 1) })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text(strings.attendanceTitle, maxLines = 1) })
            Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text(strings.kpiScorecardsTitle, maxLines = 1) })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = strings.salaryAccountRule,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showPayrollPrintDialog = true }) {
                            Icon(
                                Icons.Default.Print,
                                contentDescription = strings.printSummary,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            when (subTab) {
                0 -> {
                    item {
                        SectionTitleRow(
                            title = "${strings.hrDirectoryTitle} (${scopedEmployees.size})",
                            actionLabel = if (consolidatedMode) null else strings.addEmployee,
                            onActionClick = { showAddEmpDialog = true },
                            actionTestTag = "add_employee_button"
                        )
                    }
                    items(scopedEmployees, key = { it.id }) { emp ->
                        val payroll = remember(emp) { BusinessRules.calculatePayroll(emp) }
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
                                        Icon(Icons.Default.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Column {
                                            Text(
                                                text = if (lang == AppLang.AR) emp.nameAr else emp.nameEn,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "L${emp.roleLevel} · ${if (lang == AppLang.AR) emp.jobTitleAr else emp.jobTitleEn} (${emp.warehouseId})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    StatusPill(
                                        text = when (payroll.evaluationTier) {
                                            EvaluationTier.EXCELLENT -> "KPI ${emp.kpiScore.toInt()} (15%)"
                                            EvaluationTier.GOOD -> "KPI ${emp.kpiScore.toInt()} (10%)"
                                            EvaluationTier.UNDER_REVIEW -> "KPI ${emp.kpiScore.toInt()} (<70)"
                                        },
                                        tone = when (payroll.evaluationTier) {
                                            EvaluationTier.EXCELLENT -> BadgeTone.SUCCESS
                                            EvaluationTier.GOOD -> BadgeTone.INFO
                                            EvaluationTier.UNDER_REVIEW -> BadgeTone.ERROR
                                        }
                                    )
                                }
                                Text(
                                    text = "Base ${formatEgp(payroll.baseSalaryEgp)} + Allow ${formatEgp(payroll.fixedAllowancesEgp)} + Att ${formatEgp(payroll.attendanceBonusEgp)} + KPI ${formatEgp(payroll.kpiVariableBonusEgp)} - Ded ${formatEgp(payroll.absenceDeductionEgp)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${if (lang == AppLang.AR) "صافي الراتب" else "Net Payable"}: ${formatEgp(payroll.netPayableEgp)} ${strings.egp} (${emp.salarySource})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (!consolidatedMode) {
                                        OutlinedButton(onClick = { attendanceEmp = emp }) {
                                            Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.logAttendance, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        SectionTitleRow(
                            title = "${strings.attendanceTitle} (${scopedAttendance.size})",
                            actionLabel = if (!consolidatedMode && scopedEmployees.isNotEmpty()) strings.logAttendance else null,
                            onActionClick = { attendanceEmp = scopedEmployees.firstOrNull() },
                            actionTestTag = "log_attendance_button"
                        )
                    }
                    items(scopedAttendance, key = { it.id }) { att ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(att.employeeName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${att.shiftDate} • ${att.checkInTime} - ${att.checkOutTime} (${att.warehouseId})",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = att.status,
                                    tone = when (att.status) {
                                        "PRESENT" -> BadgeTone.SUCCESS
                                        "LATE" -> BadgeTone.WARNING
                                        "ABSENT" -> BadgeTone.ERROR
                                        else -> BadgeTone.INFO
                                    }
                                )
                            }
                        }
                    }
                }

                else -> {
                    // Role KPI Templates from HR Handbook Tables 8-12
                    item {
                        SectionTitleRow(title = strings.kpiScorecardsTitle)
                    }
                    val roleGuides = listOf(
                        Triple(
                            if (lang == AppLang.AR) "عامل المخزن (L1)" else "Warehouse Worker (L1)",
                            "100% Pre-logged Movements (30%) • Count Variance <=0.5% (30%) • On-time Dispatch 95% (20%) • Attendance 0 Absences (20%)",
                            "6,000 - 8,000 EGP + 500 Att + 400 Trans"
                        ),
                        Triple(
                            if (lang == AppLang.AR) "أمين المخزن (L3)" else "Storekeeper (L3)",
                            "System vs Physical >=99% (30%) • Order Prep <=2h (25%) • Monthly Scrap <0.5% (20%) • Team Discipline <3% Absence (25%)",
                            "10,000 - 13,000 EGP (85% Base / 10% Allow / 5% KPI)"
                        ),
                        Triple(
                            if (lang == AppLang.AR) "المحاسب / المسؤول المالي (L5)" else "Accountant / Finance Officer (L5)",
                            "Daily Custody Settlement 100% (25%) • Zero Material Errors (25%) • Monthly Report <10th (25%) • Receivables >=95% (25%)",
                            "10,000 - 15,000 EGP (70% Base / 10% Allow / 20% KPI)"
                        ),
                        Triple(
                            if (lang == AppLang.AR) "مشرف المخازن (L6)" else "Warehouse Supervisor (L6)",
                            "Season Ship/Recv Targets 100% (30%) • On-time Audits (30%) • Team Absence <3% (20%) • Safety & Cleanliness 100% (20%)",
                            "13,000 - 17,000 EGP + Quarterly Performance Share"
                        )
                    )
                    items(roleGuides) { (roleTitle, metrics, compBand) ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(roleTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(metrics, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                StatusPill(text = compBand, tone = BadgeTone.INFO)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEmpDialog) {
        AddEmployeeDialog(
            defaultWarehouse = selectedWarehouse,
            onDismiss = { showAddEmpDialog = false },
            onSave = { ar, en, lvl, jAr, jEn, wh, base, kpi ->
                onAddEmployee(ar, en, lvl, jAr, jEn, wh, base, kpi)
                showAddEmpDialog = false
            }
        )
    }

    attendanceEmp?.let { emp ->
        LogAttendanceDialog(
            employee = emp,
            onDismiss = { attendanceEmp = null },
            onSave = { date, checkIn, checkOut, status ->
                onLogAttendance(emp, date, checkIn, checkOut, status)
                attendanceEmp = null
            }
        )
    }

    if (showPayrollPrintDialog) {
        val body = buildString {
            appendLine("=== SHAHBANDAR MONTHLY PAYROLL SHEET (5th of Month) ===")
            appendLine("Source: SALARY_ACCOUNT ONLY (Isolated from Warehouse Custodies)")
            var grandTotal = 0.0
            scopedEmployees.forEach { emp ->
                val p = BusinessRules.calculatePayroll(emp)
                grandTotal += p.netPayableEgp
                appendLine("${emp.nameEn} (${emp.nameAr}) | L${emp.roleLevel} | KPI ${emp.kpiScore} | Net: ${formatEgp(p.netPayableEgp)} EGP")
            }
            appendLine("TOTAL PAYROLL: ${formatEgp(grandTotal)} EGP")
        }
        PrintableReportDialog(
            title = strings.payrollTitle,
            reportBody = body,
            onDismiss = { showPayrollPrintDialog = false }
        )
    }
}

@Composable
private fun AddEmployeeDialog(
    defaultWarehouse: WarehouseId,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, String, String, WarehouseId, Double, Double) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current
    var nameAr by remember { mutableStateOf("") }
    var nameEn by remember { mutableStateOf("") }
    var levelText by remember { mutableStateOf("1") }
    var jobAr by remember { mutableStateOf("عامل مخزن دائم") }
    var jobEn by remember { mutableStateOf("Warehouse Worker") }
    var baseText by remember { mutableStateOf("7000") }
    var kpiText by remember { mutableStateOf("86") }
    var wh by remember { mutableStateOf(defaultWarehouse) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.addEmployee) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text(if (lang == AppLang.AR) "الاسم بالعربية" else "Arabic Name") }, singleLine = true)
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text(if (lang == AppLang.AR) "الاسم بالإنجليزية" else "English Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WarehouseId.entries.forEach { w ->
                        FilterChip(selected = wh == w, onClick = { wh = w }, label = { Text(w.code) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = levelText, onValueChange = { levelText = it }, label = { Text("Level 1-8") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = baseText, onValueChange = { baseText = it }, label = { Text("Base EGP") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = kpiText, onValueChange = { kpiText = it }, label = { Text("KPI %") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = jobAr, onValueChange = { jobAr = it }, label = { Text("Job Title AR") }, singleLine = true)
                OutlinedTextField(value = jobEn, onValueChange = { jobEn = it }, label = { Text("Job Title EN") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (nameAr.isNotBlank() && nameEn.isNotBlank()) {
                    onSave(
                        nameAr, nameEn,
                        (levelText.toLongOrNull() ?: 1L).coerceIn(1L, 8L),
                        jobAr, jobEn, wh,
                        baseText.toDoubleOrNull() ?: 7000.0,
                        (kpiText.toDoubleOrNull() ?: 85.0).coerceIn(0.0, 100.0)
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
private fun LogAttendanceDialog(
    employee: HrEmployee,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLang.current
    var shiftDate by remember { mutableStateOf("2026-12-14") }
    var checkIn by remember { mutableStateOf("07:30") }
    var checkOut by remember { mutableStateOf("16:00") }
    var status by remember { mutableStateOf("PRESENT") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.logAttendance}: ${if (lang == AppLang.AR) employee.nameAr else employee.nameEn}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PRESENT", "LATE", "ABSENT", "LEAVE").forEach { s ->
                        FilterChip(
                            selected = status == s,
                            onClick = { status = s },
                            label = { Text(s, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(value = shiftDate, onValueChange = { shiftDate = it }, label = { Text("Date") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = checkIn, onValueChange = { checkIn = it }, label = { Text("In") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = checkOut, onValueChange = { checkOut = it }, label = { Text("Out") }, modifier = Modifier.weight(1f), singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(shiftDate, checkIn, checkOut, status) }) {
                Text(strings.save)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}
