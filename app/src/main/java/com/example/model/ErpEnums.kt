package com.example.model

enum class WarehouseId(val code: String, val nameAr: String, val nameEn: String) {
    WH12("WH12", "مخزن 12 — شهبندر", "Warehouse 12 — Shahbandar"),
    WH37("WH37", "مخزن 37 — العمليات", "Warehouse 37 — Ops Hub");

    companion object {
        fun fromCode(raw: String): WarehouseId =
            entries.firstOrNull { it.code == raw } ?: WH12
    }
}

enum class AccountId(
    val code: String,
    val warehouseId: WarehouseId,
    val nameAr: String,
    val nameEn: String
) {
    SHAHBANDAR("SHAHBANDAR", WarehouseId.WH12, "شهبندر (أساسي)", "Shahbandar Main"),
    FLEX_12("FLEX_12", WarehouseId.WH12, "فلكس 12 (أمازون فلكس)", "Flex 12 (Amazon Flex)"),
    ULTIMATE_SUPPLY("ULTIMATE_SUPPLY", WarehouseId.WH37, "ألتيميت سابلاي", "Ultimate Supply"),
    MRKT4D("MRKT4D", WarehouseId.WH37, "MRKT4D", "MRKT4D"),
    B_DAS("B_DAS", WarehouseId.WH37, "بي داس", "B-DAS");

    companion object {
        fun fromCode(raw: String): AccountId =
            entries.firstOrNull { it.code == raw } ?: SHAHBANDAR

        fun accountsFor(warehouseId: WarehouseId): List<AccountId> =
            entries.filter { it.warehouseId == warehouseId }
    }
}

enum class UserRole(val code: String, val nameAr: String, val nameEn: String) {
    ADMIN("ADMIN", "الإدارة الكاملة", "Full Admin"),
    WAREHOUSE("WAREHOUSE", "فريق المخزن", "Warehouse Ops"),
    TREASURY("TREASURY", "الخزنة والحسابات", "Treasury & Finance"),
    PURCHASING("PURCHASING", "المشتريات والموردين", "Purchasing"),
    PACKAGING("PACKAGING", "التغليف والروتين", "Packaging");

    fun canViewTab(tab: ErpTab): Boolean = when (this) {
        ADMIN -> true
        WAREHOUSE -> tab == ErpTab.DASHBOARD || tab == ErpTab.WAREHOUSE || tab == ErpTab.HR
        TREASURY -> tab == ErpTab.DASHBOARD || tab == ErpTab.FINANCE || tab == ErpTab.PURCHASING
        PURCHASING -> tab == ErpTab.DASHBOARD || tab == ErpTab.PURCHASING || tab == ErpTab.WAREHOUSE
        PACKAGING -> tab == ErpTab.DASHBOARD || tab == ErpTab.WAREHOUSE
    }

    fun canUseConsolidatedReadOnly(): Boolean = this == ADMIN

    companion object {
        fun fromCode(raw: String): UserRole =
            entries.firstOrNull { it.code == raw } ?: ADMIN
    }
}

enum class ErpTab(val route: String) {
    DASHBOARD("dashboard"),
    WAREHOUSE("warehouse"),
    FINANCE("finance"),
    PURCHASING("purchasing"),
    HR("hr")
}

enum class MarketplacePlatform(val code: String, val nameAr: String, val nameEn: String) {
    AMAZON("AMAZON", "أمازون مصر", "Amazon EG"),
    NOON("NOON", "نون", "Noon"),
    JUMIA("JUMIA", "جوميا", "Jumia");

    companion object {
        fun fromCode(raw: String): MarketplacePlatform =
            entries.firstOrNull { it.code == raw } ?: AMAZON
    }
}

enum class MovementType(val code: String, val nameAr: String, val nameEn: String) {
    IN("IN", "استلام وارد", "Inbound Receipt"),
    OUT("OUT", "صرف / شحن", "Outbound Dispatch"),
    TRANSFER("TRANSFER", "نقل منطقة", "Zone Transfer"),
    RETURN("RETURN", "مرتجع منصة", "Marketplace Return");

    companion object {
        fun fromCode(raw: String): MovementType =
            entries.firstOrNull { it.code == raw } ?: IN
    }
}

enum class ReturnClassification(val code: String, val nameAr: String, val nameEn: String) {
    NONE("NONE", "غير منطبق", "N/A"),
    RESELLABLE("RESELLABLE", "قابل لإعادة البيع", "Resellable"),
    DAMAGED("DAMAGED", "تالف", "Damaged"),
    NEEDS_ASSEMBLY("NEEDS_ASSEMBLY", "يحتاج تجميع", "Needs Assembly");

    companion object {
        fun fromCode(raw: String): ReturnClassification =
            entries.firstOrNull { it.code == raw } ?: NONE
    }
}

enum class CustodyEntryType(val code: String, val nameAr: String, val nameEn: String) {
    FUNDING("FUNDING", "تحويل تمويل", "Funding Transfer"),
    ADDITION("ADDITION", "إضافة رصيد", "Balance Addition"),
    SETTLEMENT("SETTLEMENT", "تسوية مصروف", "Expense Settlement"),
    TRANSFER_FEE("TRANSFER_FEE", "رسوم تحويل إنستاباي", "InstaPay Transfer Fee");

    companion object {
        fun fromCode(raw: String): CustodyEntryType =
            entries.firstOrNull { it.code == raw } ?: SETTLEMENT
    }
}

enum class CrmCategory(val code: String, val nameAr: String, val nameEn: String) {
    B2B_CUSTOMER("B2B_CUSTOMER", "عميل B2B", "B2B Customer"),
    MARKETPLACE_CLAIM("MARKETPLACE_CLAIM", "مطالبة منصة / Safe-T", "Marketplace / Safe-T Claim"),
    SUPPLIER_SLA("SUPPLIER_SLA", "اتفاقية مورد", "Supplier SLA"),
    CIM_ACTION("CIM_ACTION", "توصية CIM", "CIM Action");

    companion object {
        fun fromCode(raw: String): CrmCategory =
            entries.firstOrNull { it.code == raw } ?: CIM_ACTION
    }
}

enum class CrmPriority(val code: String, val nameAr: String, val nameEn: String) {
    HIGH("HIGH", "عالية", "High"),
    MEDIUM("MEDIUM", "متوسطة", "Medium"),
    LOW("LOW", "منخفضة", "Low");

    companion object {
        fun fromCode(raw: String): CrmPriority =
            entries.firstOrNull { it.code == raw } ?: MEDIUM
    }
}

enum class CrmStatus(val code: String, val nameAr: String, val nameEn: String) {
    OPEN("OPEN", "مفتوح", "Open"),
    IN_PROGRESS("IN_PROGRESS", "قيد التنفيذ", "In Progress"),
    RESOLVED("RESOLVED", "تم الحل", "Resolved");

    companion object {
        fun fromCode(raw: String): CrmStatus =
            entries.firstOrNull { it.code == raw } ?: OPEN
    }
}
