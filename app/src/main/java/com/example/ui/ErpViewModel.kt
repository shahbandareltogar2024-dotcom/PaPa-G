package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLang
import com.example.core.BusinessRules
import com.example.core.CimChannelScore
import com.example.core.CimSkuRecommendation
import com.example.core.CustodySummary
import com.example.core.IntegrityReport
import com.example.core.LanguagePreferences
import com.example.model.AccountId
import com.example.model.CrmRecord
import com.example.model.CustodyEntry
import com.example.model.CustodyEntryType
import com.example.model.HrAttendance
import com.example.model.HrEmployee
import com.example.model.InventoryItem
import com.example.model.MarketplacePlatform
import com.example.model.MarketplaceRecord
import com.example.model.MovementType
import com.example.model.PurchaseOrder
import com.example.model.ReturnClassification
import com.example.model.StockMovement
import com.example.model.Supplier
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.WarehouseId
import com.example.model.WorklogEntry
import com.example.data.ErpRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ErpWorkspaceData(
    val profile: UserProfile?,
    val inventory: List<InventoryItem>,
    val movements: List<StockMovement>,
    val custodyEntries: List<CustodyEntry>,
    val suppliers: List<Supplier>,
    val purchaseOrders: List<PurchaseOrder>,
    val marketplaceRecords: List<MarketplaceRecord>,
    val employees: List<HrEmployee>,
    val attendance: List<HrAttendance>,
    val crmRecords: List<CrmRecord>,
    val worklog: List<WorklogEntry>,
    val integrityReport: IntegrityReport,
    val channelScores: List<CimChannelScore>,
    val cimRecommendations: List<CimSkuRecommendation>
)

private data class CoreStreamsBundle(
    val profile: UserProfile?,
    val inventory: List<InventoryItem>,
    val movements: List<StockMovement>,
    val custodyEntries: List<CustodyEntry>,
    val suppliers: List<Supplier>
)

private data class SecondaryStreamsBundle(
    val purchaseOrders: List<PurchaseOrder>,
    val marketplaceRecords: List<MarketplaceRecord>,
    val employees: List<HrEmployee>,
    val attendance: List<HrAttendance>,
    val crmRecords: List<CrmRecord>,
    val worklog: List<WorklogEntry>
)

class ErpViewModel(
    private val repository: ErpRepository,
    private val languagePrefs: LanguagePreferences,
    private val currentUserId: String,
    private val displayName: String,
    private val email: String?
) : ViewModel() {

    private val _activeRole = MutableStateFlow(UserRole.ADMIN)
    val activeRole: StateFlow<UserRole> = _activeRole.asStateFlow()

    private val _selectedWarehouse = MutableStateFlow(WarehouseId.WH12)
    val selectedWarehouse: StateFlow<WarehouseId> = _selectedWarehouse.asStateFlow()

    private val _selectedAccount = MutableStateFlow(AccountId.SHAHBANDAR)
    val selectedAccount: StateFlow<AccountId> = _selectedAccount.asStateFlow()

    // Read-only consolidated mode is exclusively allowed for ADMIN
    private val _consolidatedAdminMode = MutableStateFlow(false)
    val consolidatedAdminMode: StateFlow<Boolean> = _consolidatedAdminMode.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    val language: StateFlow<AppLang> = languagePrefs.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLang.AR)

    private val coreStreams = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeInventory(currentUserId),
        repository.observeMovements(currentUserId),
        repository.observeCustody(currentUserId),
        repository.observeSuppliers(currentUserId)
    ) { profile, inv, moves, custody, sups ->
        CoreStreamsBundle(profile, inv, moves, custody, sups)
    }

    private val secondaryStreams = combine(
        repository.observePurchaseOrders(currentUserId),
        repository.observeMarketplaceRecords(currentUserId),
        repository.observeEmployees(currentUserId),
        repository.observeAttendance(currentUserId),
        repository.observeCrmRecords(currentUserId),
        repository.observeWorklog(currentUserId)
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        SecondaryStreamsBundle(
            purchaseOrders = arr[0] as List<PurchaseOrder>,
            marketplaceRecords = arr[1] as List<MarketplaceRecord>,
            employees = arr[2] as List<HrEmployee>,
            attendance = arr[3] as List<HrAttendance>,
            crmRecords = arr[4] as List<CrmRecord>,
            worklog = arr[5] as List<WorklogEntry>
        )
    }

    val workspaceState: StateFlow<UiState<ErpWorkspaceData>> = combine(
        coreStreams,
        secondaryStreams
    ) { core, sec ->
        val integrity = BusinessRules.runSelfIntegrityCheck(
            items = core.inventory,
            custodyEntries = core.custodyEntries,
            movements = core.movements,
            marketplaceRecords = sec.marketplaceRecords,
            employees = sec.employees
        )
        val channelScores = BusinessRules.scoreMarketplaces(sec.marketplaceRecords)
        val cimRecs = BusinessRules.buildCimRecommendations(core.inventory)

        ErpWorkspaceData(
            profile = core.profile,
            inventory = core.inventory,
            movements = core.movements,
            custodyEntries = core.custodyEntries,
            suppliers = core.suppliers,
            purchaseOrders = sec.purchaseOrders,
            marketplaceRecords = sec.marketplaceRecords,
            employees = sec.employees,
            attendance = sec.attendance,
            crmRecords = sec.crmRecords,
            worklog = sec.worklog,
            integrityReport = integrity,
            channelScores = channelScores,
            cimRecommendations = cimRecs
        )
    }
        .map<ErpWorkspaceData, UiState<ErpWorkspaceData>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing ERP workspace", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to sync ERP workspace"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                displayName = displayName,
                email = email,
                preferredLanguage = language.value.code
            )
        }
    }

    fun setLanguage(lang: AppLang) {
        viewModelScope.launch {
            languagePrefs.setLanguage(lang)
            repository.updateProfilePreferences(lang.code, _activeRole.value.code)
        }
    }

    fun setRole(role: UserRole) {
        _activeRole.value = role
        if (!role.canUseConsolidatedReadOnly()) {
            _consolidatedAdminMode.value = false
        }
        viewModelScope.launch {
            repository.updateProfilePreferences(language.value.code, role.code)
        }
    }

    fun selectAccount(account: AccountId) {
        _consolidatedAdminMode.value = false
        _selectedWarehouse.value = account.warehouseId
        _selectedAccount.value = account
    }

    fun toggleConsolidatedAdminMode(enabled: Boolean) {
        if (_activeRole.value.canUseConsolidatedReadOnly()) {
            _consolidatedAdminMode.value = enabled
        }
    }

    fun getCustodySummaryFor(entries: List<CustodyEntry>, account: AccountId): CustodySummary =
        BusinessRules.calculateCustodySummary(account.warehouseId, account, entries)

    fun seedBaseline(successMessage: String) {
        runAction(successMessage) {
            repository.seedOperationalBaseline()
        }
    }

    fun addSku(
        sku: String,
        nameAr: String,
        nameEn: String,
        familyGroup: String,
        accountId: AccountId,
        qty: Long,
        minThreshold: Long,
        costEgp: Double,
        amazonPriceEgp: Double,
        noonPriceEgp: Double,
        jumiaPriceEgp: Double,
        asin: String?,
        successMessage: String
    ) {
        runAction(successMessage) {
            repository.addInventoryItem(
                sku, nameAr, nameEn, familyGroup, accountId,
                qty, minThreshold, costEgp, amazonPriceEgp, noonPriceEgp, jumiaPriceEgp,
                asin, _activeRole.value.code
            )
        }
    }

    fun reconcilePhysicalCount(
        item: InventoryItem,
        newPhysicalQty: Long,
        alignSystem: Boolean,
        successMessage: String
    ) {
        runAction(successMessage) {
            repository.reconcilePhysicalCount(item, newPhysicalQty, alignSystem, _activeRole.value.code)
        }
    }

    fun recordMovement(
        item: InventoryItem,
        movementType: MovementType,
        qty: Long,
        returnClassification: ReturnClassification,
        referenceNo: String,
        platform: String,
        performedBy: String,
        successMessage: String
    ) {
        runAction(successMessage) {
            repository.recordPreLoggedMovement(
                item, movementType, qty, returnClassification,
                referenceNo, platform, performedBy, _activeRole.value.code
            )
        }
    }

    fun recordCustody(
        accountId: AccountId,
        entryType: CustodyEntryType,
        category: String,
        itemTitle: String,
        amountEgp: Double,
        outbound: Boolean,
        applyInstaPayFee: Boolean,
        receiptRef: String,
        exclusiveNote: String,
        entryDate: String,
        successMessage: String
    ) {
        runAction(successMessage) {
            repository.recordCustodyEntry(
                accountId, entryType, category, itemTitle, amountEgp,
                outbound, applyInstaPayFee, receiptRef, exclusiveNote, entryDate,
                _activeRole.value.code
            )
        }
    }

    fun addSupplier(
        nameAr: String,
        nameEn: String,
        accountId: AccountId,
        totalRequiredEgp: Double,
        totalPaidEgp: Double,
        paymentTerms: String,
        phone: String,
        successMessage: String
    ) {
        runAction(successMessage) {
            repository.addSupplier(
                nameAr, nameEn, accountId, totalRequiredEgp, totalPaidEgp,
                paymentTerms, phone, _activeRole.value.code
            )
        }
    }

    fun createPurchaseOrder(
        supplier: Supplier,
        poNumber: String,
        totalAmountEgp: Double,
        paidAmountEgp: Double,
        paymentMethod: String,
        receiptRef: String,
        incentivePerPartnerEgp: Double,
        successMessage: String
    ) {
        runAction(successMessage) {
            repository.createPurchaseOrderAndPayment(
                supplier, poNumber, totalAmountEgp, paidAmountEgp,
                paymentMethod, receiptRef, incentivePerPartnerEgp, _activeRole.value.code
            )
        }
    }

    fun syncMarketplaceOrder(
        platform: MarketplacePlatform,
        accountId: AccountId,
        matchedItem: InventoryItem?,
        externalRef: String,
        sku: String,
        title: String,
        amountEgp: Double,
        qty: Long,
        returned: Boolean,
        successMessage: String
    ) {
        runAction(successMessage) {
            repository.syncLiveMarketplaceOrder(
                platform, accountId, matchedItem, externalRef, sku, title,
                amountEgp, qty, returned, _activeRole.value.code
            )
        }
    }

    fun addEmployee(
        nameAr: String,
        nameEn: String,
        roleLevel: Long,
        jobTitleAr: String,
        jobTitleEn: String,
        warehouseId: WarehouseId,
        baseSalaryEgp: Double,
        kpiScore: Double,
        successMessage: String
    ) {
        runAction(successMessage) {
            repository.addHrEmployee(
                nameAr, nameEn, roleLevel, jobTitleAr, jobTitleEn,
                warehouseId, baseSalaryEgp, kpiScore, _activeRole.value.code
            )
        }
    }

    fun logAttendance(
        employee: HrEmployee,
        shiftDate: String,
        checkInTime: String,
        checkOutTime: String,
        status: String,
        successMessage: String
    ) {
        runAction(successMessage) {
            repository.recordAttendance(
                employee, shiftDate, checkInTime, checkOutTime, status, _activeRole.value.code
            )
        }
    }

    fun addCrmRecord(
        category: String,
        title: String,
        channel: String,
        accountId: AccountId,
        priority: String,
        valueEgp: Double,
        recommendedAction: String,
        successMessage: String
    ) {
        runAction(successMessage) {
            repository.addCrmRecord(
                category, title, channel, accountId, priority, valueEgp,
                recommendedAction, _activeRole.value.code
            )
        }
    }

    fun advanceCrmStatus(crmId: String, nextStatus: String, successMessage: String) {
        runAction(successMessage) {
            repository.updateCrmStatus(crmId, nextStatus)
        }
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(successMessage)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Operation failed")
            }
        }
    }

    private companion object {
        const val TAG = "ErpViewModel"
    }
}
