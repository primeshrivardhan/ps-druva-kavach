package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CachedBusinessEntity
import com.example.data.local.CachedChatMessageEntity
import com.example.data.local.CachedFarmerEntity
import com.example.data.local.CachedRecordEntity
import com.example.data.local.CachedScheduleEntity
import com.example.data.local.CachedUiOverrideEntity
import com.example.data.local.SyncCheckpointEntity
import com.example.data.remote.ConnectivityObserver
import com.example.data.repository.CompanyRepository
import com.example.data.repository.EcosystemRepository
import com.example.model.ActiveCompanySession
import com.example.model.AgriBilingualFormatter
import com.example.model.AppModulePermission
import com.example.model.CompanyProfile
import com.example.model.CompanyStaffAccount
import com.example.model.ConsultingJsonCodec
import com.example.model.DurvaHubPresets
import com.example.model.FarmerCropItem
import com.example.model.FarmerPortalSettings
import com.example.model.PendingCredentialSyncStore
import com.example.model.PendingFarmerCredentialSync
import com.example.model.RecordStatus
import com.example.model.ScheduleProductItem
import com.example.model.UserRole
import com.example.model.VerticalType
import com.example.util.CompanyCrypto
import com.example.util.SelfHealingEngine
import com.example.util.SelfHealingEngine.autoRecoverStream
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class EcosystemViewModel(
    private val repository: EcosystemRepository,
    private val companyRepository: CompanyRepository,
    connectivityObserver: ConnectivityObserver,
    initialCompanySession: ActiveCompanySession,
    val userEmail: String?,
    private val onSessionUpdated: (ActiveCompanySession) -> Unit = {},
    private val onSessionRevoked: () -> Unit = {},
    private val appContext: Context? = null
) : ViewModel() {

    val currentUserId: String = initialCompanySession.uid
    val currentCompanyId: String = initialCompanySession.companyId

    private val _companySession = MutableStateFlow(initialCompanySession)
    val companySession: StateFlow<ActiveCompanySession> = _companySession.asStateFlow()

    private val _activeVertical = MutableStateFlow(VerticalType.CONSULTING)
    val activeVertical: StateFlow<VerticalType> = _activeVertical.asStateFlow()

    private val _activeVerticalId = MutableStateFlow(1L)
    val activeVerticalId: StateFlow<Long> = _activeVerticalId.asStateFlow()

    private val _activeBusinessName = MutableStateFlow("Consulting")
    val activeBusinessName: StateFlow<String> = _activeBusinessName.asStateFlow()

    private val _activeRole = MutableStateFlow(UserRole.fromName(initialCompanySession.role))
    val activeRole: StateFlow<UserRole> = _activeRole.asStateFlow()

    private val _activeBranch = MutableStateFlow(initialCompanySession.branchLocation.ifBlank { VerticalType.CONSULTING.defaultBranch })
    val activeBranch: StateFlow<String> = _activeBranch.asStateFlow()

    private val _displayName = MutableStateFlow(initialCompanySession.displayName.ifBlank { "Durva Operator" })
    val displayName: StateFlow<String> = _displayName.asStateFlow()

    private val _manualUiOverrideEnabled = MutableStateFlow(false)
    val manualUiOverrideEnabled: StateFlow<Boolean> = _manualUiOverrideEnabled.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _syncInProgress = MutableStateFlow(false)
    val syncInProgress: StateFlow<Boolean> = _syncInProgress.asStateFlow()

    private val _cloudFailoverReadOnly = MutableStateFlow(false)
    val cloudFailoverReadOnly: StateFlow<Boolean> = _cloudFailoverReadOnly.asStateFlow()

    private val _selectedScheduleFarmerId = MutableStateFlow<String?>(null)
    val selectedScheduleFarmerId: StateFlow<String?> = _selectedScheduleFarmerId.asStateFlow()

    private val checkedFarmerDirKeys = mutableSetOf<String>()
    private val farmerDirSyncMutex = Mutex()

    val isOnline: StateFlow<Boolean> = connectivityObserver.isOnlineFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = connectivityObserver.isCurrentlyOnline()
        )

    val isMasterAdmin: Boolean = companyRepository.isMasterAdminUser()

    val allCompaniesForMonitor: StateFlow<List<CompanyProfile>> =
        companyRepository.observeAllCompaniesForMasterAdmin()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val staffAccounts: StateFlow<List<CompanyStaffAccount>> =
        companyRepository.observeStaffAccounts(currentCompanyId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val businesses: StateFlow<List<CachedBusinessEntity>> =
        repository.observeBusinesses(currentCompanyId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val farmers: StateFlow<List<CachedFarmerEntity>> = _activeVerticalId
        .flatMapLatest { verticalId ->
            repository.observeLocalFarmers(currentCompanyId, verticalId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val schedules: StateFlow<List<CachedScheduleEntity>> = _activeVerticalId
        .flatMapLatest { verticalId ->
            repository.observeLocalSchedules(currentCompanyId, verticalId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val activeRecords: StateFlow<List<CachedRecordEntity>> = _activeVerticalId
        .flatMapLatest { verticalId ->
            repository.observeLocalRecords(currentCompanyId, verticalId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val allRecords: StateFlow<List<CachedRecordEntity>> =
        repository.observeAllLocalRecords(currentCompanyId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val deletedRecords: StateFlow<List<CachedRecordEntity>> =
        repository.observeDeletedRecords(currentCompanyId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList()
            )

    val pendingSyncCount: StateFlow<Int> =
        repository.observePendingSyncCount(currentCompanyId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = 0
            )

    val syncCheckpoint: StateFlow<SyncCheckpointEntity?> =
        repository.observeSyncCheckpoint(currentCompanyId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = null
            )

    val uiOverridesMap: StateFlow<Map<String, CachedUiOverrideEntity>> =
        repository.observeUiOverrides(currentCompanyId)
            .map { list -> list.associateBy { "v${it.verticalId}_${it.fieldKey}" } }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyMap()
            )

    val chatMessages: StateFlow<List<CachedChatMessageEntity>> = _activeVerticalId
        .flatMapLatest { verticalId ->
            repository.observeChatMessages(currentCompanyId, verticalId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            repository.ensureDefaultBusinesses(
                companyId = currentCompanyId,
                userId = currentUserId,
                canWriteBusinesses = !initialCompanySession.isMonitorOnly &&
                    initialCompanySession.canAccess(AppModulePermission.BUSINESSES.key)
            )
            if (repository.isCloudAuthenticated()) {
                refreshCompanySession()
            }
        }

        repository.observeRemoteBusinessesSync(currentCompanyId, currentUserId)
            .autoRecoverStream()
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
            }
            .launchIn(viewModelScope)

        repository.observeRemoteFarmersSync(currentCompanyId, currentUserId)
            .autoRecoverStream { _cloudFailoverReadOnly.value = true }
            .onEach { _cloudFailoverReadOnly.value = false }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                _cloudFailoverReadOnly.value = true
            }
            .launchIn(viewModelScope)

        repository.observeRemoteSchedulesSync(currentCompanyId, currentUserId)
            .autoRecoverStream { _cloudFailoverReadOnly.value = true }
            .onEach { _cloudFailoverReadOnly.value = false }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                _cloudFailoverReadOnly.value = true
            }
            .launchIn(viewModelScope)

        repository.observeRemoteRecordsSync(currentCompanyId, currentUserId)
            .autoRecoverStream { _cloudFailoverReadOnly.value = true }
            .onEach { _cloudFailoverReadOnly.value = false }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                _cloudFailoverReadOnly.value = true
            }
            .launchIn(viewModelScope)

        repository.observeRemoteUiOverridesSync(currentCompanyId)
            .autoRecoverStream()
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
            }
            .launchIn(viewModelScope)

        repository.observeRemoteChatSync(currentCompanyId, currentUserId)
            .autoRecoverStream()
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
            }
            .launchIn(viewModelScope)

        if (repository.isCloudAuthenticated() &&
            !initialCompanySession.isMonitorOnly &&
            initialCompanySession.directoryKey.isNotBlank()
        ) {
            companyRepository.observeDirectorySession(initialCompanySession)
                .onEach { updated ->
                    if (updated == null) return@onEach
                    if (!updated.active) {
                        _statusBanner.value = "तुमचे खाते कंपनी अॅडमिनने बंद केले किंवा पासवर्ड बदलला आहे."
                        onSessionRevoked()
                        return@onEach
                    }
                    if (updated != _companySession.value) {
                        _companySession.value = updated
                        _activeRole.value = UserRole.fromName(updated.role)
                        _displayName.value = updated.displayName.ifBlank { _displayName.value }
                        onSessionUpdated(updated)
                    }
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                }
                .launchIn(viewModelScope)
        }

        isOnline
            .onEach { online ->
                if (repository.isCloudAuthenticated()) {
                    if (online) {
                        refreshCompanySession()
                        appContext?.let { ctx ->
                            companyRepository.processPendingCredentialSyncs(
                                context = ctx,
                                companyId = currentCompanyId,
                                companyName = _companySession.value.companyName
                            )
                        }
                        triggerDeltaSync()
                    } else {
                        _cloudFailoverReadOnly.value = true
                    }
                } else {
                    _cloudFailoverReadOnly.value = false
                }
            }
            .launchIn(viewModelScope)

        combine(farmers, isOnline, _companySession) { farmerList, online, session ->
            Triple(farmerList, online, session)
        }
            .onEach { (farmerList, online, session) ->
                if (online &&
                    repository.isCloudAuthenticated() &&
                    session.canAccess(AppModulePermission.FARMER.key) &&
                    !session.isMonitorOnly &&
                    farmerList.isNotEmpty()
                ) {
                    farmerDirSyncMutex.withLock {
                        val pendingFarmers = farmerList.filter { f ->
                            !f.isDeleted &&
                                f.mobileNumber.filter { it.isDigit() }.length >= 6 &&
                                f.portalPin.trim().length >= 6 &&
                                "${f.id}|${f.mobileNumber.trim()}|${f.portalPin.trim()}" !in checkedFarmerDirKeys
                        }
                        if (pendingFarmers.isNotEmpty()) {
                            val verifiedIds = companyRepository.syncMissingFarmerLoginEntries(
                                companyId = currentCompanyId,
                                companyName = session.companyName,
                                farmers = pendingFarmers
                            )
                            pendingFarmers.forEach { f ->
                                if (f.id in verifiedIds) {
                                    checkedFarmerDirKeys.add(
                                        "${f.id}|${f.mobileNumber.trim()}|${f.portalPin.trim()}"
                                    )
                                    repository.clearLegacyFarmerPin(f.id)
                                }
                            }
                        }
                    }
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
            }
            .launchIn(viewModelScope)
    }

    private fun refreshCompanySession() {
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            companyRepository.refreshSessionFromCloud(_companySession.value)
                .onSuccess { refreshed ->
                    if (!refreshed.active) {
                        _statusBanner.value = "तुमचे खाते कंपनी अॅडमिनने बंद केले आहे."
                        onSessionRevoked()
                        return@onSuccess
                    }
                    _companySession.value = refreshed
                    _activeRole.value = UserRole.fromName(refreshed.role)
                    _displayName.value = refreshed.displayName.ifBlank { _displayName.value }
                    onSessionUpdated(refreshed)
                }
        }
    }

    fun selectScheduleFarmer(farmerId: String?) {
        _selectedScheduleFarmerId.value = farmerId
    }

    fun saveFarmer(
        existingId: String? = null,
        fullName: String,
        mobileNumber: String,
        portalPin: String,
        photoUri: String,
        country: String,
        state: String,
        district: String,
        taluka: String,
        village: String,
        pinCode: String,
        latitude: Double,
        longitude: Double,
        dealerName: String,
        dealerOwner: String,
        dealerPhone: String,
        crops: List<FarmerCropItem>,
        portalSettings: FarmerPortalSettings = FarmerPortalSettings()
    ) {
        if (_companySession.value.isMonitorOnly) {
            _statusBanner.value = "Monitor Mode (Read-Only): बदल करण्यासाठी संबंधित कंपनीत लॉगिन करा."
            return
        }
        if (!_companySession.value.canAccess(AppModulePermission.FARMER.key)) {
            _statusBanner.value = "तुम्हाला शेतकरी विभाग बदलण्याची परवानगी नाही."
            return
        }
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            val cleanFullName = AgriBilingualFormatter.toSmartTitleCase(fullName)
            if (cleanFullName.isBlank()) {
                _statusBanner.value = "कृपया शेतकऱ्याचे नाव टाका."
                return@launch
            }

            val existingFarmer = existingId?.takeIf { it.isNotBlank() }?.let {
                repository.getLocalFarmerById(it)
            }
            val targetFarmerId = existingId?.takeIf { it.isNotBlank() }
                ?: "farmer_${UUID.randomUUID().toString().replace("-", "").take(16)}"

            val normalizedMobile = CompanyCrypto.normalizeFarmerMobileLoginId(mobileNumber).take(50)
            if (normalizedMobile.length >= 6) {
                val localDup = repository.findDuplicateFarmerByMobile(
                    companyId = currentCompanyId,
                    mobileNumber = normalizedMobile,
                    excludeFarmerId = targetFarmerId
                )
                if (localDup != null) {
                    _statusBanner.value = "मोबाईल नंबर $normalizedMobile आधीच '${localDup.fullName}' यांच्यासाठी नोंदलेला आहे."
                    return@launch
                }
                if (repository.isCloudAuthenticated()) {
                    val cloudAvail = companyRepository.isFarmerMobileAvailableInCompany(
                        companyId = currentCompanyId,
                        mobileNumber = normalizedMobile,
                        excludeFarmerId = targetFarmerId
                    )
                    if (!cloudAvail) {
                        _statusBanner.value = "हा मोबाईल नंबर ($normalizedMobile) आधीच या कंपनीतील दुसऱ्या खात्यासाठी नोंदलेला आहे."
                        return@launch
                    }
                }
            }

            val previousMobileNorm = CompanyCrypto.normalizeFarmerMobileLoginId(
                existingFarmer?.mobileNumber.orEmpty()
            ).take(50)
            val cleanNewPwd = portalPin.trim()
            var generatedPasswordNote: String? = null
            var preparedSalt = ""
            var preparedHash = ""
            var preserveExisting = true

            if (cleanNewPwd.length >= 6) {
                preparedSalt = CompanyCrypto.generateSaltBase64()
                preparedHash = CompanyCrypto.hashPassword(cleanNewPwd, preparedSalt)
                preserveExisting = false
            } else if (existingFarmer == null && normalizedMobile.length >= 6) {
                val generated = CompanyCrypto.generateUniqueUserPassword()
                generatedPasswordNote = generated
                preparedSalt = CompanyCrypto.generateSaltBase64()
                preparedHash = CompanyCrypto.hashPassword(generated, preparedSalt)
                preserveExisting = false
            }

            val encodedCrops = ConsultingJsonCodec.encodeCropsWithSettings(crops, portalSettings)
            val res = repository.upsertFarmer(
                companyId = currentCompanyId,
                userId = currentUserId,
                existingId = targetFarmerId,
                verticalId = _activeVerticalId.value,
                fullName = cleanFullName,
                mobileNumber = mobileNumber,
                portalPin = "",
                photoUri = photoUri,
                country = AgriBilingualFormatter.toSmartTitleCase(country),
                state = AgriBilingualFormatter.toSmartTitleCase(state),
                district = AgriBilingualFormatter.toSmartTitleCase(district),
                taluka = AgriBilingualFormatter.toSmartTitleCase(taluka),
                village = AgriBilingualFormatter.toSmartTitleCase(village),
                pinCode = pinCode,
                latitude = latitude,
                longitude = longitude,
                dealerName = AgriBilingualFormatter.toSmartTitleCase(dealerName),
                dealerOwner = AgriBilingualFormatter.toSmartTitleCase(dealerOwner),
                dealerPhone = dealerPhone,
                cropsJson = encodedCrops
            )
            _selectedScheduleFarmerId.value = targetFarmerId

            val shouldSyncCredentials = (normalizedMobile.length >= 6 || previousMobileNorm.length >= 6)
            if (shouldSyncCredentials) {
                val credSyncItem = PendingFarmerCredentialSync(
                    companyId = currentCompanyId,
                    companyName = _companySession.value.companyName,
                    farmerId = targetFarmerId,
                    displayName = cleanFullName.ifBlank { "Farmer $normalizedMobile" }.take(80),
                    previousLoginId = previousMobileNorm,
                    newLoginId = normalizedMobile,
                    passwordSalt = preparedSalt,
                    passwordHash = preparedHash,
                    preserveExistingPasswordIfPresent = preserveExisting,
                    allowedModules = listOf(AppModulePermission.SCHEDULE.key),
                    active = true
                )
                appContext?.let { PendingCredentialSyncStore.enqueue(it, credSyncItem) }

                if (repository.isCloudAuthenticated()) {
                    launch {
                        val credRes = companyRepository.syncFarmerLoginDirectoryEntry(
                            companyId = credSyncItem.companyId,
                            companyName = credSyncItem.companyName,
                            farmerId = credSyncItem.farmerId,
                            farmerName = credSyncItem.displayName,
                            previousMobileNumber = credSyncItem.previousLoginId,
                            mobileNumber = credSyncItem.newLoginId,
                            preHashedSalt = credSyncItem.passwordSalt,
                            preHashedHash = credSyncItem.passwordHash,
                            preserveExistingPasswordIfPresent = credSyncItem.preserveExistingPasswordIfPresent,
                            allowedModules = credSyncItem.allowedModules
                        )
                        credRes.onSuccess { syncResult ->
                            appContext?.let {
                                PendingCredentialSyncStore.remove(it, currentCompanyId, targetFarmerId)
                            }
                            val pwdToNotify = generatedPasswordNote ?: syncResult.generatedPassword
                            if (!pwdToNotify.isNullOrBlank()) {
                                _statusBanner.value = "शेतकरी लॉगिन सिंक झाले (पासवर्ड: $pwdToNotify)."
                            }
                        }.onFailure { err ->
                            if (err is IllegalStateException) {
                                appContext?.let {
                                    PendingCredentialSyncStore.remove(it, currentCompanyId, targetFarmerId)
                                }
                                _statusBanner.value = err.localizedMessage
                            }
                        }
                    }
                }
            }

            res.onSuccess {
                _statusBanner.value = if (repository.isCloudAuthenticated()) {
                    "शेतकरी माहिती सेव्ह व क्लाउड सिंक झाली."
                } else {
                    "शेतकरी माहिती सेव्ह झाली."
                }
            }.onFailure {
                _statusBanner.value = "माहिती ऑफलाईन सेव्ह झाली (नेटवर्क मिळताच ऑटो-सिंक होईल)."
            }
        }
    }

    fun deleteFarmer(farmerId: String) {
        if (_companySession.value.isMonitorOnly) {
            _statusBanner.value = "Monitor Mode (Read-Only): बदल करण्यासाठी संबंधित कंपनीत लॉगिन करा."
            return
        }
        if (!_companySession.value.canAccess(AppModulePermission.FARMER.key)) {
            _statusBanner.value = "परवानगी नाही."
            return
        }
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            val existingFarmer = repository.getLocalFarmerById(farmerId)
            val existingMobile = existingFarmer?.mobileNumber.orEmpty()
            val normalizedMobile = CompanyCrypto.normalizeFarmerMobileLoginId(existingMobile).take(50)

            if (normalizedMobile.length >= 6) {
                appContext?.let {
                    PendingCredentialSyncStore.enqueue(
                        it,
                        PendingFarmerCredentialSync(
                            companyId = currentCompanyId,
                            companyName = _companySession.value.companyName,
                            farmerId = farmerId,
                            displayName = existingFarmer?.fullName.orEmpty(),
                            previousLoginId = normalizedMobile,
                            newLoginId = normalizedMobile,
                            passwordSalt = "",
                            passwordHash = "",
                            preserveExistingPasswordIfPresent = true,
                            allowedModules = listOf(AppModulePermission.SCHEDULE.key),
                            active = false
                        )
                    )
                }
            }

            val res = repository.softDeleteFarmer(currentCompanyId, currentUserId, farmerId)
            if (_selectedScheduleFarmerId.value == farmerId) {
                _selectedScheduleFarmerId.value = null
            }

            if (normalizedMobile.length >= 6 && repository.isCloudAuthenticated()) {
                launch {
                    companyRepository.deactivateFarmerLoginEntry(
                        companyId = currentCompanyId,
                        farmerId = farmerId,
                        mobileNumber = existingMobile
                    ).onSuccess {
                        appContext?.let {
                            PendingCredentialSyncStore.remove(it, currentCompanyId, farmerId)
                        }
                    }
                }
            }

            res.onSuccess {
                _statusBanner.value = if (repository.isCloudAuthenticated()) {
                    "शेतकरी रेकॉर्ड सुरक्षितपणे काढले (Soft-Delete)."
                } else {
                    "शेतकरी रेकॉर्ड काढले."
                }
            }.onFailure {
                _statusBanner.value = "ऑफलाईन अपडेट झाले; सिंक रांगेत आहे."
            }
        }
    }

    fun saveSchedule(
        existingId: String? = null,
        farmerId: String,
        farmerName: String,
        cropName: String,
        season: String,
        scheduleDateIso: String,
        dayNumber: Long,
        stepNumber: Long,
        method: String,
        products: List<ScheduleProductItem>,
        advisoryTip: String,
        isDone: Boolean = false
    ) {
        if (_companySession.value.isMonitorOnly) {
            _statusBanner.value = "Monitor Mode (Read-Only): बदल करण्यासाठी संबंधित कंपनीत लॉगिन करा."
            return
        }
        if (!_companySession.value.canAccess(AppModulePermission.SCHEDULE.key)) {
            _statusBanner.value = "तुम्हाला शेड्युल विभाग बदलण्याची परवानगी नाही."
            return
        }
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            val encodedProducts = ConsultingJsonCodec.encodeProducts(products)
            val res = repository.upsertSchedule(
                companyId = currentCompanyId,
                userId = currentUserId,
                existingId = existingId,
                verticalId = _activeVerticalId.value,
                farmerId = farmerId,
                farmerName = AgriBilingualFormatter.toSmartTitleCase(farmerName),
                cropName = cropName,
                season = season,
                scheduleDateIso = scheduleDateIso,
                dayNumber = dayNumber,
                stepNumber = stepNumber,
                method = method,
                productsJson = encodedProducts,
                advisoryTip = advisoryTip,
                isDone = isDone
            )
            res.onSuccess {
                _statusBanner.value = if (repository.isCloudAuthenticated()) {
                    "शेड्युल सेव्ह व सिंक झाले."
                } else {
                    "शेड्युल सेव्ह झाले."
                }
            }.onFailure {
                _statusBanner.value = "शेड्युल ऑफलाईन सेव्ह झाले (ऑटो-सिंक रांगेत)."
            }
        }
    }

    fun toggleScheduleDone(scheduleId: String, done: Boolean) {
        if (_companySession.value.isMonitorOnly) {
            _statusBanner.value = "Monitor Mode (Read-Only): बदल करण्यासाठी संबंधित कंपनीत लॉगिन करा."
            return
        }
        if (!_companySession.value.canAccess(AppModulePermission.SCHEDULE.key)) return
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            repository.toggleScheduleDone(currentCompanyId, currentUserId, scheduleId, done)
        }
    }

    fun deleteSchedule(scheduleId: String) {
        if (_companySession.value.isMonitorOnly) {
            _statusBanner.value = "Monitor Mode (Read-Only): बदल करण्यासाठी संबंधित कंपनीत लॉगिन करा."
            return
        }
        if (!_companySession.value.canAccess(AppModulePermission.SCHEDULE.key)) return
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            val res = repository.softDeleteSchedule(currentCompanyId, currentUserId, scheduleId)
            res.onSuccess {
                _statusBanner.value = if (repository.isCloudAuthenticated()) {
                    "शेड्युल स्टेप काढली (Soft-Delete)."
                } else {
                    "शेड्युल स्टेप काढली."
                }
            }.onFailure {
                _statusBanner.value = "ऑफलाईन अपडेट झाले; सिंक रांगेत आहे."
            }
        }
    }

    fun selectVertical(vertical: VerticalType) {
        _activeVerticalId.value = vertical.id
        _activeVertical.value = vertical
        _activeBusinessName.value = vertical.shortTitle
        val preset = DurvaHubPresets.identities.firstOrNull { it.vertical == vertical }
        if (preset != null) {
            _activeBranch.value = preset.branchName
        }
    }

    fun selectBusiness(business: CachedBusinessEntity) {
        _activeVerticalId.value = business.verticalId
        _activeBusinessName.value = business.name
        _activeBranch.value = business.branchLocation
        _activeVertical.value = when (business.sector) {
            "CONSULTING" -> VerticalType.CONSULTING
            "AGRI_CENTER" -> VerticalType.AGRI_CENTER
            "LOGISTICS" -> VerticalType.LOGISTICS
            else -> VerticalType.fromId(business.verticalId)
        }
    }

    fun addNewBusiness(
        name: String,
        sector: String,
        branchLocation: String,
        description: String?
    ) {
        if (_companySession.value.isMonitorOnly) {
            _statusBanner.value = "Monitor Mode (Read-Only): बदल करण्यासाठी संबंधित कंपनीत लॉगिन करा."
            return
        }
        if (!_companySession.value.canAccess(AppModulePermission.BUSINESSES.key)) {
            _statusBanner.value = "नवीन व्यवसाय जोडण्यासाठी अॅडमिन परवानगी आवश्यक आहे."
            return
        }
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            val res = repository.addBusiness(
                companyId = currentCompanyId,
                userId = currentUserId,
                name = name,
                sector = sector,
                branchLocation = branchLocation,
                description = description
            )
            res.onSuccess { biz ->
                selectBusiness(biz)
                _statusBanner.value = "Added '${biz.name}' to your company."
            }.onFailure {
                _statusBanner.value = "Saved business offline; sync queued."
            }
        }
    }

    fun createStaffAccount(
        displayName: String,
        loginId: String,
        password: String,
        role: UserRole,
        allowedModules: List<String>
    ) {
        if (_companySession.value.isMonitorOnly) {
            _statusBanner.value = "Monitor Mode (Read-Only): बदल करण्यासाठी संबंधित कंपनीत लॉगिन करा."
            return
        }
        if (!_companySession.value.isCompanyAdmin) {
            _statusBanner.value = "फक्त कंपनी अॅडमिन युजर तयार करू शकतात."
            return
        }
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            val res = companyRepository.createStaffUser(
                companyId = currentCompanyId,
                companyName = _companySession.value.companyName,
                displayName = displayName,
                loginId = loginId,
                password = password,
                role = role,
                allowedModules = allowedModules
            )
            res.onSuccess { staff ->
                _statusBanner.value = "युजर '${staff.displayName}' (${staff.loginId}) तयार व सिंक झाला."
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "युजर तयार करताना त्रुटी आली."
            }
        }
    }

    fun updateStaffAccount(
        staff: CompanyStaffAccount,
        active: Boolean,
        role: UserRole,
        allowedModules: List<String>
    ) {
        if (_companySession.value.isMonitorOnly) {
            _statusBanner.value = "Monitor Mode (Read-Only): बदल करण्यासाठी संबंधित कंपनीत लॉगिन करा."
            return
        }
        if (!_companySession.value.isCompanyAdmin) {
            _statusBanner.value = "फक्त कंपनी अॅडमिन परवानगी बदलू शकतात."
            return
        }
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            val res = companyRepository.updateStaffPermissions(
                companyId = currentCompanyId,
                staff = staff,
                active = active,
                role = role,
                allowedModules = allowedModules
            )
            res.onSuccess {
                _statusBanner.value = "${staff.displayName} च्या परवानग्या अपडेट झाल्या."
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "परवानगी अपडेट अयशस्वी."
            }
        }
    }

    fun toggleManualUiOverride(enabled: Boolean) {
        _manualUiOverrideEnabled.value = enabled
        _statusBanner.value = if (enabled) {
            "Manual UI Override ON: Tap any highlighted label to edit live."
        } else {
            "Manual UI Override OFF"
        }
    }

    fun saveUiLabelOverride(verticalId: Long, fieldKey: String, newLabel: String) {
        if (_companySession.value.isMonitorOnly) {
            _statusBanner.value = "Monitor Mode (Read-Only): बदल करण्यासाठी संबंधित कंपनीत लॉगिन करा."
            return
        }
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            val res = repository.saveUiOverride(currentCompanyId, currentUserId, verticalId, fieldKey, newLabel)
            res.onSuccess { syncedToCloud ->
                _statusBanner.value = if (syncedToCloud) {
                    "UI label updated & synced across company devices."
                } else {
                    "UI label saved to local device cache."
                }
            }.onFailure {
                _statusBanner.value = "Could not update UI label"
            }
        }
    }

    fun resetUiLabelOverride(overrideId: String) {
        if (_companySession.value.isMonitorOnly) {
            _statusBanner.value = "Monitor Mode (Read-Only): बदल करण्यासाठी संबंधित कंपनीत लॉगिन करा."
            return
        }
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            repository.resetUiOverride(overrideId)
            _statusBanner.value = "Label restored to default."
        }
    }

    fun triggerDeltaSync() {
        if (_syncInProgress.value) return
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            _syncInProgress.value = true
            appContext?.let { ctx ->
                companyRepository.processPendingCredentialSyncs(
                    context = ctx,
                    companyId = currentCompanyId,
                    companyName = _companySession.value.companyName
                )
            }
            val result = repository.runDeltaSync(currentCompanyId, currentUserId)
            result.onSuccess { count ->
                _cloudFailoverReadOnly.value = false
                if (count > 0) {
                    _statusBanner.value = "Delta sync complete: $count updated row(s)."
                }
            }.onFailure {
                _cloudFailoverReadOnly.value = true
            }
            _syncInProgress.value = false
        }
    }

    fun saveRecord(
        existingId: String? = null,
        vertical: VerticalType,
        recordType: String,
        title: String,
        subtitle: String,
        locationName: String,
        latitude: Double,
        longitude: Double,
        amountInr: Double,
        quantity: Long,
        status: RecordStatus,
        notes: String?
    ) {
        if (_companySession.value.isMonitorOnly) {
            _statusBanner.value = "Monitor Mode (Read-Only): बदल करण्यासाठी संबंधित कंपनीत लॉगिन करा."
            return
        }
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            val isConsultingEntity = recordType.equals("Dealer", ignoreCase = true) ||
                recordType.equals("Consultant", ignoreCase = true) ||
                recordType.equals("Product", ignoreCase = true)
            val cleanTitle = if (isConsultingEntity) {
                AgriBilingualFormatter.toSmartTitleCase(title)
            } else {
                title
            }
            val cleanSub = if (recordType.equals("Dealer", ignoreCase = true) || recordType.equals("Consultant", ignoreCase = true)) {
                AgriBilingualFormatter.toSmartTitleCase(subtitle)
            } else {
                subtitle
            }
            val cleanLoc = if (recordType.equals("Dealer", ignoreCase = true) || recordType.equals("Consultant", ignoreCase = true)) {
                AgriBilingualFormatter.toSmartTitleCase(locationName)
            } else {
                locationName
            }
            val res = repository.upsertRecord(
                companyId = currentCompanyId,
                userId = currentUserId,
                existingId = existingId,
                verticalId = _activeVerticalId.value,
                recordType = recordType,
                title = cleanTitle,
                subtitle = cleanSub,
                locationName = cleanLoc,
                latitude = latitude,
                longitude = longitude,
                amountInr = amountInr,
                quantity = quantity,
                status = status,
                branchName = _activeBranch.value,
                notes = notes
            )
            res.onSuccess {
                _statusBanner.value = if (repository.isCloudAuthenticated()) {
                    "Saved & synced to cloud."
                } else {
                    "माहिती सेव्ह झाली."
                }
            }.onFailure {
                _statusBanner.value = "Saved offline to SQLite cache (auto-sync queued)."
            }
        }
    }

    fun softDeleteRecord(recordId: String) {
        if (_companySession.value.isMonitorOnly) {
            _statusBanner.value = "Monitor Mode (Read-Only): बदल करण्यासाठी संबंधित कंपनीत लॉगिन करा."
            return
        }
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            val res = repository.softDeleteOrRestoreRecord(currentCompanyId, currentUserId, recordId, deleted = true)
            res.onSuccess {
                _statusBanner.value = "Moved to Soft-Delete Vault (recoverable)."
            }.onFailure {
                _statusBanner.value = "Soft-deleted offline; sync queued."
            }
        }
    }

    fun restoreDeletedRecord(recordId: String) {
        if (_companySession.value.isMonitorOnly) {
            _statusBanner.value = "Monitor Mode (Read-Only): बदल करण्यासाठी संबंधित कंपनीत लॉगिन करा."
            return
        }
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            val res = repository.softDeleteOrRestoreRecord(currentCompanyId, currentUserId, recordId, deleted = false)
            res.onSuccess {
                _statusBanner.value = if (repository.isCloudAuthenticated()) {
                    "Record restored & synced."
                } else {
                    "Record restored."
                }
            }.onFailure {
                _statusBanner.value = "Restored locally; sync queued."
            }
        }
    }

    fun sendChatMessage(senderRole: String, body: String) {
        if (_companySession.value.isMonitorOnly) {
            _statusBanner.value = "Monitor Mode (Read-Only): बदल करण्यासाठी संबंधित कंपनीत लॉगिन करा."
            return
        }
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            val res = repository.sendChatMessage(
                companyId = currentCompanyId,
                userId = currentUserId,
                verticalId = _activeVerticalId.value,
                senderName = _displayName.value,
                senderRole = senderRole,
                body = body
            )
            res.onFailure {
                _statusBanner.value = "Message queued offline; will deliver when online."
            }
        }
    }

    suspend fun buildBackupSnapshot(): String =
        repository.buildBackupSnapshotJson(currentCompanyId, _companySession.value.companyName, currentUserId)

    fun monitorCompany(company: CompanyProfile, onReady: (ActiveCompanySession) -> Unit) {
        viewModelScope.launch(SelfHealingEngine.safeExceptionHandler) {
            companyRepository.openCompanyForMasterAdminMonitor(currentUserId, company)
                .onSuccess { targetSession ->
                    onReady(targetSession)
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "कंपनी मॉनिटर उघडता आले नाही."
                }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun resolveLabel(vertical: VerticalType, fieldKey: String, fallback: String): String {
        val id = "v${vertical.id}_$fieldKey"
        return uiOverridesMap.value[id]?.customLabel ?: fallback
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? {
        return generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }
}
