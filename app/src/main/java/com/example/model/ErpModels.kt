package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val preferredLanguage: String = "ar",
    val activeRole: String = "ADMIN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("displayName", displayName)
        email?.takeIf { it.isNotBlank() }?.let { put("email", it) }
        put("preferredLanguage", preferredLanguage)
        put("activeRole", activeRole)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sku: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val familyGroup: String = "",
    val warehouseId: String = "WH12",
    val accountId: String = "SHAHBANDAR",
    val systemQty: Long = 0L,
    val physicalQty: Long = 0L,
    val minThreshold: Long = 10L,
    val costEgp: Double = 0.0,
    val amazonPriceEgp: Double = 0.0,
    val noonPriceEgp: Double = 0.0,
    val jumiaPriceEgp: Double = 0.0,
    val channelSyncStatus: String = "SYNCED",
    val active: Boolean = true,
    val asin: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("sku", sku)
        put("nameAr", nameAr)
        put("nameEn", nameEn)
        put("familyGroup", familyGroup)
        put("warehouseId", warehouseId)
        put("accountId", accountId)
        put("systemQty", systemQty)
        put("physicalQty", physicalQty)
        put("minThreshold", minThreshold)
        put("costEgp", costEgp)
        put("amazonPriceEgp", amazonPriceEgp)
        put("noonPriceEgp", noonPriceEgp)
        put("jumiaPriceEgp", jumiaPriceEgp)
        put("channelSyncStatus", channelSyncStatus)
        put("active", active)
        asin?.takeIf { it.isNotBlank() }?.let { put("asin", it) }
        notes?.takeIf { it.isNotBlank() }?.let { put("notes", it) }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class StockMovement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemId: String = "",
    val sku: String = "",
    val itemNameAr: String = "",
    val itemNameEn: String = "",
    val warehouseId: String = "WH12",
    val accountId: String = "SHAHBANDAR",
    val movementType: String = "IN",
    val qty: Long = 1L,
    val preLogged: Boolean = true,
    val returnClassification: String = "NONE",
    val referenceNo: String = "",
    val platform: String = "WAREHOUSE",
    val performedBy: String = "",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("itemId", itemId)
        put("sku", sku)
        put("itemNameAr", itemNameAr)
        put("itemNameEn", itemNameEn)
        put("warehouseId", warehouseId)
        put("accountId", accountId)
        put("movementType", movementType)
        put("qty", qty)
        put("preLogged", preLogged)
        put("returnClassification", returnClassification)
        put("referenceNo", referenceNo)
        put("platform", platform)
        put("performedBy", performedBy)
        notes?.takeIf { it.isNotBlank() }?.let { put("notes", it) }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class CustodyEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val warehouseId: String = "WH12",
    val accountId: String = "SHAHBANDAR",
    val entryType: String = "SETTLEMENT",
    val category: String = "OPERATING",
    val itemTitle: String = "",
    val amountEgp: Double = 0.0,
    val transferFeeEgp: Double = 0.0,
    val outbound: Boolean = true,
    val receiptRef: String = "",
    val exclusiveNote: String = "",
    val entryDate: String = "",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("warehouseId", warehouseId)
        put("accountId", accountId)
        put("entryType", entryType)
        put("category", category)
        put("itemTitle", itemTitle)
        put("amountEgp", amountEgp)
        put("transferFeeEgp", transferFeeEgp)
        put("outbound", outbound)
        put("receiptRef", receiptRef)
        put("exclusiveNote", exclusiveNote)
        put("entryDate", entryDate)
        notes?.takeIf { it.isNotBlank() }?.let { put("notes", it) }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Supplier(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val warehouseId: String = "WH12",
    val accountId: String = "SHAHBANDAR",
    val totalRequiredEgp: Double = 0.0,
    val totalPaidEgp: Double = 0.0,
    val paymentTerms: String = "CASH",
    val phone: String = "",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("nameAr", nameAr)
        put("nameEn", nameEn)
        put("warehouseId", warehouseId)
        put("accountId", accountId)
        put("totalRequiredEgp", totalRequiredEgp)
        put("totalPaidEgp", totalPaidEgp)
        put("paymentTerms", paymentTerms)
        put("phone", phone)
        notes?.takeIf { it.isNotBlank() }?.let { put("notes", it) }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class PurchaseOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val poNumber: String = "",
    val supplierId: String = "",
    val supplierName: String = "",
    val warehouseId: String = "WH12",
    val accountId: String = "SHAHBANDAR",
    val totalAmountEgp: Double = 0.0,
    val paidAmountEgp: Double = 0.0,
    val paymentMethod: String = "INSTAPAY",
    val receiptRef: String = "",
    val incentivePerPartnerEgp: Double = 0.0,
    val status: String = "ORDERED",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("poNumber", poNumber)
        put("supplierId", supplierId)
        put("supplierName", supplierName)
        put("warehouseId", warehouseId)
        put("accountId", accountId)
        put("totalAmountEgp", totalAmountEgp)
        put("paidAmountEgp", paidAmountEgp)
        put("paymentMethod", paymentMethod)
        put("receiptRef", receiptRef)
        put("incentivePerPartnerEgp", incentivePerPartnerEgp)
        put("status", status)
        notes?.takeIf { it.isNotBlank() }?.let { put("notes", it) }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class MarketplaceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platform: String = "AMAZON",
    val warehouseId: String = "WH12",
    val accountId: String = "SHAHBANDAR",
    val recordType: String = "ORDER_SYNC",
    val externalRef: String = "",
    val sku: String = "",
    val title: String = "",
    val grossSalesEgp: Double = 0.0,
    val statementNetEgp: Double = 0.0,
    val ordersCount: Long = 0L,
    val returnedUnits: Long = 0L,
    val syncStatus: String = "SYNCED",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("platform", platform)
        put("warehouseId", warehouseId)
        put("accountId", accountId)
        put("recordType", recordType)
        put("externalRef", externalRef)
        put("sku", sku)
        put("title", title)
        put("grossSalesEgp", grossSalesEgp)
        put("statementNetEgp", statementNetEgp)
        put("ordersCount", ordersCount)
        put("returnedUnits", returnedUnits)
        put("syncStatus", syncStatus)
        notes?.takeIf { it.isNotBlank() }?.let { put("notes", it) }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class HrEmployee(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val roleLevel: Long = 1L,
    val jobTitleAr: String = "",
    val jobTitleEn: String = "",
    val warehouseId: String = "WH12",
    val baseSalaryEgp: Double = 7000.0,
    val attendanceAllowanceEgp: Double = 500.0,
    val transportAllowanceEgp: Double = 400.0,
    val absencesCount: Long = 0L,
    val lateCount: Long = 0L,
    val kpiScore: Double = 85.0,
    val salarySource: String = "SALARY_ACCOUNT",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("nameAr", nameAr)
        put("nameEn", nameEn)
        put("roleLevel", roleLevel)
        put("jobTitleAr", jobTitleAr)
        put("jobTitleEn", jobTitleEn)
        put("warehouseId", warehouseId)
        put("baseSalaryEgp", baseSalaryEgp)
        put("attendanceAllowanceEgp", attendanceAllowanceEgp)
        put("transportAllowanceEgp", transportAllowanceEgp)
        put("absencesCount", absencesCount)
        put("lateCount", lateCount)
        put("kpiScore", kpiScore)
        put("salarySource", salarySource)
        notes?.takeIf { it.isNotBlank() }?.let { put("notes", it) }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class HrAttendance(
    @DocumentId val id: String = "",
    val userId: String = "",
    val employeeId: String = "",
    val employeeName: String = "",
    val shiftDate: String = "",
    val checkInTime: String = "07:30",
    val checkOutTime: String = "16:00",
    val status: String = "PRESENT",
    val warehouseId: String = "WH12",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("employeeId", employeeId)
        put("employeeName", employeeName)
        put("shiftDate", shiftDate)
        put("checkInTime", checkInTime)
        put("checkOutTime", checkOutTime)
        put("status", status)
        put("warehouseId", warehouseId)
        notes?.takeIf { it.isNotBlank() }?.let { put("notes", it) }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class CrmRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val recordCategory: String = "CIM_ACTION",
    val title: String = "",
    val channel: String = "AMAZON",
    val warehouseId: String = "WH12",
    val accountId: String = "SHAHBANDAR",
    val priority: String = "HIGH",
    val status: String = "OPEN",
    val valueEgp: Double = 0.0,
    val recommendedAction: String = "",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("recordCategory", recordCategory)
        put("title", title)
        put("channel", channel)
        put("warehouseId", warehouseId)
        put("accountId", accountId)
        put("priority", priority)
        put("status", status)
        put("valueEgp", valueEgp)
        put("recommendedAction", recommendedAction)
        notes?.takeIf { it.isNotBlank() }?.let { put("notes", it) }
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class WorklogEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val module: String = "",
    val actionTitle: String = "",
    val details: String = "",
    val warehouseId: String = "WH12",
    val accountId: String = "SHAHBANDAR",
    val actorRole: String = "ADMIN",
    val integrityCheckPassed: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("module", module)
        put("actionTitle", actionTitle)
        put("details", details)
        put("warehouseId", warehouseId)
        put("accountId", accountId)
        put("actorRole", actorRole)
        put("integrityCheckPassed", integrityCheckPassed)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}
