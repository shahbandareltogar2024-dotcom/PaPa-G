package com.example

import com.example.core.BusinessRules
import com.example.core.EvaluationTier
import com.example.model.AccountId
import com.example.model.CustodyEntry
import com.example.model.HrEmployee
import com.example.model.InventoryItem
import com.example.model.WarehouseId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessRulesTest {

    @Test
    fun instaPayFee_enforcesMinMaxAndInboundZero() {
        assertEquals(0.0, BusinessRules.calculateInstaPayFee(5000.0, outbound = false), 0.001)
        assertEquals(0.50, BusinessRules.calculateInstaPayFee(100.0, outbound = true), 0.001)
        assertEquals(1.25, BusinessRules.calculateInstaPayFee(1250.0, outbound = true), 0.001)
        assertEquals(20.0, BusinessRules.calculateInstaPayFee(50000.0, outbound = true), 0.001)
    }

    @Test
    fun partnerIncentive_replacesLowerTierAbove15k() {
        assertEquals(0.0 to 0.0, BusinessRules.calculatePartnerIncentiveRange(9500.0))
        assertEquals(500.0 to 1000.0, BusinessRules.calculatePartnerIncentiveRange(12000.0))
        assertEquals(1500.0 to 2000.0, BusinessRules.calculatePartnerIncentiveRange(16000.0))
    }

    @Test
    fun custodyIsolation_keepsWh12AndWh37AccountsStrictlySeparate() {
        val entries = listOf(
            CustodyEntry(
                warehouseId = "WH12", accountId = "SHAHBANDAR",
                entryType = "FUNDING", amountEgp = 15000.0, transferFeeEgp = 0.0
            ),
            CustodyEntry(
                warehouseId = "WH12", accountId = "SHAHBANDAR",
                entryType = "SETTLEMENT", amountEgp = 1000.0, transferFeeEgp = 1.0
            ),
            CustodyEntry(
                warehouseId = "WH37", accountId = "ULTIMATE_SUPPLY",
                entryType = "FUNDING", amountEgp = 22000.0, transferFeeEgp = 0.0
            ),
            CustodyEntry(
                warehouseId = "WH37", accountId = "ULTIMATE_SUPPLY",
                entryType = "SETTLEMENT", amountEgp = 160.0, transferFeeEgp = 0.0
            )
        )

        val wh12 = BusinessRules.calculateCustodySummary(WarehouseId.WH12, AccountId.SHAHBANDAR, entries)
        val wh37 = BusinessRules.calculateCustodySummary(WarehouseId.WH37, AccountId.ULTIMATE_SUPPLY, entries)
        val mrkt4d = BusinessRules.calculateCustodySummary(WarehouseId.WH37, AccountId.MRKT4D, entries)

        assertEquals(13999.0, wh12.remainingBalanceEgp, 0.01)
        assertEquals(21840.0, wh37.remainingBalanceEgp, 0.01)
        assertEquals(0.0, mrkt4d.remainingBalanceEgp, 0.01)
    }

    @Test
    fun payroll_enforcesAttendanceBonusAndEvaluationTier() {
        val worker = HrEmployee(
            roleLevel = 1,
            baseSalaryEgp = 7000.0,
            attendanceAllowanceEgp = 500.0,
            transportAllowanceEgp = 400.0,
            absencesCount = 0,
            lateCount = 1,
            kpiScore = 90.0,
            salarySource = "SALARY_ACCOUNT"
        )
        val payroll = BusinessRules.calculatePayroll(worker)
        assertEquals(EvaluationTier.EXCELLENT, payroll.evaluationTier)
        assertEquals(15, payroll.annualRaisePercent)
        assertEquals(7900.0, payroll.netPayableEgp, 0.01)
    }

    @Test
    fun integrityCheck_detectsCustodyAndSalaryViolations() {
        val badCustody = listOf(
            CustodyEntry(
                warehouseId = "WH12", accountId = "SHAHBANDAR",
                entryType = "SETTLEMENT", amountEgp = 500.0
            )
        )
        val badEmp = listOf(
            HrEmployee(salarySource = "CUSTODY")
        )
        val report = BusinessRules.runSelfIntegrityCheck(
            items = listOf(InventoryItem(systemQty = 10, physicalQty = 9)),
            custodyEntries = badCustody,
            movements = emptyList(),
            marketplaceRecords = emptyList(),
            employees = badEmp
        )
        assertFalse(report.passed)
        assertEquals(1, report.negativeCustodyCount)
        assertEquals(1, report.salaryRuleViolations)
        assertEquals(1, report.stockMismatchCount)
        assertTrue(report.isolatedAccountCount == 5)
    }
}
