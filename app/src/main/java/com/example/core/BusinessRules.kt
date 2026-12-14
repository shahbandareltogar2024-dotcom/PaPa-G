package com.example.core

import com.example.model.AccountId
import com.example.model.CustodyEntry
import com.example.model.CustodyEntryType
import com.example.model.HrEmployee
import com.example.model.InventoryItem
import com.example.model.MarketplacePlatform
import com.example.model.MarketplaceRecord
import com.example.model.StockMovement
import com.example.model.WarehouseId
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CustodySummary(
    val warehouseId: WarehouseId,
    val accountId: AccountId,
    val fundingTotalEgp: Double,
    val settlementsTotalEgp: Double,
    val transferFeesTotalEgp: Double,
    val remainingBalanceEgp: Double
)

data class PayrollBreakdown(
    val employeeId: String,
    val baseSalaryEgp: Double,
    val fixedAllowancesEgp: Double,
    val attendanceBonusEgp: Double,
    val absenceDeductionEgp: Double,
    val kpiVariableBonusEgp: Double,
    val netPayableEgp: Double,
    val evaluationTier: EvaluationTier,
    val annualRaisePercent: Int
)

enum class EvaluationTier {
    UNDER_REVIEW, // < 70
    GOOD,         // 70..84 -> 10%
    EXCELLENT     // 85+ -> 15%
}

data class CimChannelScore(
    val platform: MarketplacePlatform,
    val grossSalesEgp: Double,
    val statementNetEgp: Double,
    val ordersCount: Long,
    val returnedUnits: Long,
    val returnRatePercent: Double,
    val cimEfficiencyScore: Int
)

data class CimSkuRecommendation(
    val itemId: String,
    val sku: String,
    val nameAr: String,
    val nameEn: String,
    val warehouseId: WarehouseId,
    val accountId: AccountId,
    val bestChannel: MarketplacePlatform,
    val bestMarginPercent: Double,
    val urgencyScore: Int,
    val reasonAr: String,
    val reasonEn: String
)

data class IntegrityReport(
    val passed: Boolean,
    val isolatedAccountCount: Int,
    val stockMismatchCount: Int,
    val unloggedMovementsCount: Int,
    val negativeCustodyCount: Int,
    val salaryRuleViolations: Int,
    val marketplaceAlertsCount: Int
)

object BusinessRules {

    /**
     * Mandatory InstaPay Transfer Fee Formula (Section 5.7 & 6.1):
     * fee = min(max(amount * 0.001, 0.5), 20.0) for outbound transfers.
     * Inbound transfer fees are paid by the sender and NEVER charged to custody.
     */
    fun calculateInstaPayFee(amountEgp: Double, outbound: Boolean): Double {
        if (!outbound || amountEgp <= 0.0) return 0.0
        val raw = amountEgp * 0.001
        val clamped = min(max(raw, 0.50), 20.00)
        return (clamped * 100.0).roundToInt() / 100.0
    }

    /**
     * Mandatory Custody Balance Formula (Section 6.2):
     * Remaining = (Funding Transfers + Additions) - Sum(Settlements + Outbound Transfer Fees)
     */
    fun calculateCustodySummary(
        warehouseId: WarehouseId,
        accountId: AccountId,
        entries: List<CustodyEntry>
    ): CustodySummary {
        val scoped = entries.filter {
            it.warehouseId == warehouseId.code && it.accountId == accountId.code
        }
        val funding = scoped
            .filter {
                it.entryType == CustodyEntryType.FUNDING.code ||
                    it.entryType == CustodyEntryType.ADDITION.code
            }
            .sumOf { it.amountEgp }
        val settlements = scoped
            .filter { it.entryType == CustodyEntryType.SETTLEMENT.code }
            .sumOf { it.amountEgp }
        val fees = scoped
            .sumOf { entry ->
                if (entry.entryType == CustodyEntryType.TRANSFER_FEE.code) entry.amountEgp
                else entry.transferFeeEgp
            }
        val totalOut = settlements + fees
        return CustodySummary(
            warehouseId = warehouseId,
            accountId = accountId,
            fundingTotalEgp = funding,
            settlementsTotalEgp = totalOut,
            transferFeesTotalEgp = fees,
            remainingBalanceEgp = funding - totalOut
        )
    }

    /**
     * Mandatory Partner Purchase Incentive Tiers (Section 6.4):
     * > 15,000 EGP -> 1,500..2,000 EGP per partner (replaces lower tier, NEVER stacks)
     * > 10,000 EGP -> 500..1,000 EGP per partner
     * <= 10,000 EGP -> 0 EGP
     */
    fun calculatePartnerIncentiveRange(paymentAmountEgp: Double): Pair<Double, Double> = when {
        paymentAmountEgp > 15_000.0 -> 1500.0 to 2000.0
        paymentAmountEgp > 10_000.0 -> 500.0 to 1000.0
        else -> 0.0 to 0.0
    }

    /**
     * Mandatory Fuel Rule (Section 6.5):
     * XFOUNDER car serves both warehouses; WH37 invoice without warehouse note defaults to 160 EGP on WH37.
     */
    const val DEFAULT_WH37_FUEL_EGP = 160.0

    /**
     * HR Handbook Payroll & KPI Formula (Tables 3, 4, 7, 13):
     * - L1-L2: 100% base + attendance bonus (500 if 0 absences & <3 late) + transport (400) - (100 * absences)
     * - L3-L4: 85% base, 10% fixed allowances, 5% KPI variable
     * - L5-L7: 70% base, 10% fixed allowances, 20% KPI variable
     * - Evaluation: <70 Under Review (0%), 70-84 Good (10%), 85+ Excellent (15%)
     */
    fun calculatePayroll(employee: HrEmployee): PayrollBreakdown {
        val level = employee.roleLevel.toInt().coerceIn(1, 8)
        val tier = when {
            employee.kpiScore < 70.0 -> EvaluationTier.UNDER_REVIEW
            employee.kpiScore < 85.0 -> EvaluationTier.GOOD
            else -> EvaluationTier.EXCELLENT
        }
        val raisePercent = when (tier) {
            EvaluationTier.UNDER_REVIEW -> 0
            EvaluationTier.GOOD -> 10
            EvaluationTier.EXCELLENT -> 15
        }
        val kpiRatio = (employee.kpiScore.coerceIn(0.0, 100.0)) / 100.0
        val attendanceBonus = if (employee.absencesCount == 0L && employee.lateCount < 3L) {
            employee.attendanceAllowanceEgp
        } else 0.0
        val absenceDeduction = employee.absencesCount * 100.0

        val kpiBonus = when (level) {
            1, 2 -> 0.0
            3, 4 -> (employee.baseSalaryEgp * 0.05) * kpiRatio
            else -> (employee.baseSalaryEgp * 0.20) * kpiRatio
        }
        val fixedAllowances = employee.transportAllowanceEgp +
            if (level >= 3) employee.baseSalaryEgp * 0.10 else 0.0

        val net = (employee.baseSalaryEgp + fixedAllowances + attendanceBonus + kpiBonus - absenceDeduction)
            .coerceAtLeast(0.0)

        return PayrollBreakdown(
            employeeId = employee.id,
            baseSalaryEgp = employee.baseSalaryEgp,
            fixedAllowancesEgp = fixedAllowances,
            attendanceBonusEgp = attendanceBonus,
            absenceDeductionEgp = absenceDeduction,
            kpiVariableBonusEgp = (kpiBonus * 100.0).roundToInt() / 100.0,
            netPayableEgp = (net * 100.0).roundToInt() / 100.0,
            evaluationTier = tier,
            annualRaisePercent = raisePercent
        )
    }

    /**
     * CIM Channel Scoring & Inventory Allocation Optimizer
     */
    fun scoreMarketplaces(records: List<MarketplaceRecord>): List<CimChannelScore> {
        return MarketplacePlatform.entries.map { platform ->
            val scoped = records.filter { it.platform == platform.code }
            val gross = scoped.sumOf { it.grossSalesEgp }
            val net = scoped.sumOf { it.statementNetEgp }
            val orders = scoped.sumOf { it.ordersCount }
            val returns = scoped.sumOf { it.returnedUnits }
            val returnRate = if (orders > 0L) (returns.toDouble() / orders.toDouble()) * 100.0 else 0.0
            val alerts = scoped.count { it.syncStatus == "ALERT" }

            // CIM efficiency score balances return rate penalty, reconciliation cleanliness, and positive statement yield
            val returnPenalty = (returnRate * 1.5).coerceAtMost(35.0)
            val alertPenalty = (alerts * 6).coerceAtMost(25)
            val volumeBoost = if (orders > 0L) 20 else 0
            val score = (80 - returnPenalty - alertPenalty + volumeBoost).roundToInt().coerceIn(25, 99)

            CimChannelScore(
                platform = platform,
                grossSalesEgp = gross,
                statementNetEgp = net,
                ordersCount = orders,
                returnedUnits = returns,
                returnRatePercent = (returnRate * 10.0).roundToInt() / 10.0,
                cimEfficiencyScore = score
            )
        }
    }

    fun buildCimRecommendations(items: List<InventoryItem>): List<CimSkuRecommendation> {
        return items.mapNotNull { item ->
            val cost = item.costEgp.coerceAtLeast(1.0)
            val margins = listOf(
                MarketplacePlatform.AMAZON to ((item.amazonPriceEgp - cost) / cost * 100.0),
                MarketplacePlatform.NOON to ((item.noonPriceEgp - cost) / cost * 100.0),
                MarketplacePlatform.JUMIA to ((item.jumiaPriceEgp - cost) / cost * 100.0)
            )
            val best = margins.maxBy { it.second }
            val hasMismatch = item.systemQty != item.physicalQty
            val isLowStock = item.physicalQty <= item.minThreshold
            val missingAsin = item.asin.isNullOrBlank()

            if (!hasMismatch && !isLowStock && !missingAsin && best.second < 25.0) {
                return@mapNotNull null
            }

            val urgency = buildInt {
                var s = 40
                if (isLowStock) s += 35
                if (hasMismatch) s += 20
                if (missingAsin) s += 10
                s.coerceAtMost(99)
            }

            val (reasonAr, reasonEn) = when {
                isLowStock && hasMismatch ->
                    "رصيد منخفض (${item.physicalQty}/${item.minThreshold}) + فرق جرد (${item.systemQty - item.physicalQty}) — الأولوية: إعادة طلب وتوجيه المخزون لأعلى هامش (${best.first.nameAr})" to
                    "Low stock (${item.physicalQty}/${item.minThreshold}) + count variance (${item.systemQty - item.physicalQty}) — Restock & allocate to ${best.first.nameEn}"
                isLowStock ->
                    "تنبيه حد الطلب (${item.physicalQty} متبقي) — أفضل قناة ربحية: ${best.first.nameAr} (+${best.second.roundToInt()}%)" to
                    "Below reorder point (${item.physicalQty} left) — Highest margin channel: ${best.first.nameEn} (+${best.second.roundToInt()}%)"
                hasMismatch ->
                    "فرق بين رصيد النظام (${item.systemQty}) والفعلي (${item.physicalQty}) — يتطلب مطابقة فورية قبل الشحن" to
                    "System (${item.systemQty}) vs Physical (${item.physicalQty}) mismatch — Reconcile before dispatch"
                missingAsin ->
                    "الصنف غير مربوط برمز ASIN على أمازون — اربطه لمنع أخطاء المطابقة" to
                    "Missing Amazon ASIN mapping — Link ASIN to prevent statement mismatch"
                else ->
                    "تخصيص مخزون مقترح لقناة ${best.first.nameAr} بهامش ربح ${best.second.roundToInt()}%" to
                    "Prioritize inventory allocation on ${best.first.nameEn} (${best.second.roundToInt()}% margin)"
            }

            CimSkuRecommendation(
                itemId = item.id,
                sku = item.sku,
                nameAr = item.nameAr,
                nameEn = item.nameEn,
                warehouseId = WarehouseId.fromCode(item.warehouseId),
                accountId = AccountId.fromCode(item.accountId),
                bestChannel = best.first,
                bestMarginPercent = (best.second * 10.0).roundToInt() / 10.0,
                urgencyScore = urgency,
                reasonAr = reasonAr,
                reasonEn = reasonEn
            )
        }.sortedByDescending { it.urgencyScore }
    }

    private inline fun buildInt(block: () -> Int): Int = block()

    fun runSelfIntegrityCheck(
        items: List<InventoryItem>,
        custodyEntries: List<CustodyEntry>,
        movements: List<StockMovement>,
        marketplaceRecords: List<MarketplaceRecord>,
        employees: List<HrEmployee>
    ): IntegrityReport {
        val mismatches = items.count { it.systemQty != it.physicalQty }
        val unlogged = movements.count { !it.preLogged }
        val negativeCustodies = AccountId.entries.count { account ->
            calculateCustodySummary(account.warehouseId, account, custodyEntries).remainingBalanceEgp < 0.0
        }
        val salaryViolations = employees.count { it.salarySource != "SALARY_ACCOUNT" }
        val marketplaceAlerts = marketplaceRecords.count { it.syncStatus == "ALERT" }

        val passed = unlogged == 0 && negativeCustodies == 0 && salaryViolations == 0
        return IntegrityReport(
            passed = passed,
            isolatedAccountCount = AccountId.entries.size,
            stockMismatchCount = mismatches,
            unloggedMovementsCount = unlogged,
            negativeCustodyCount = negativeCustodies,
            salaryRuleViolations = salaryViolations,
            marketplaceAlertsCount = marketplaceAlerts
        )
    }
}
