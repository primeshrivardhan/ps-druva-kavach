package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.CachedBusinessEntity
import com.example.data.local.CachedChatMessageEntity
import com.example.data.local.CachedFarmerEntity
import com.example.data.local.CachedRecordEntity
import com.example.data.local.CachedScheduleEntity
import com.example.data.local.CachedUiOverrideEntity
import com.example.data.local.DurvaDatabase
import com.example.data.local.SyncCheckpointEntity
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.model.BusinessUnit
import com.example.model.ChatMessage
import com.example.model.FarmerRecord
import com.example.model.OperationRecord
import com.example.model.RecordStatus
import com.example.model.ScheduleRecord
import com.example.model.UiOverride
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.VerticalType
import com.example.util.CompanyCrypto
import com.example.util.SelfHealingEngine
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class EcosystemRepository(
    private val db: FirebaseFirestore,
    private val localDb: DurvaDatabase,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDb = DurvaDatabase.getInstance(context.applicationContext)
    )

    fun isCloudAuthenticated(): Boolean = auth.currentUser != null

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun companyDoc(companyId: String): DocumentReference =
        db.collection("companies").document(companyId)

    private fun companySub(companyId: String, name: String): CollectionReference =
        companyDoc(companyId).collection(name)

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        if (!isCloudAuthenticated()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    suspend fun saveUserIdentity(
        userId: String,
        displayName: String,
        role: UserRole,
        vertical: VerticalType,
        branchName: String
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val safeRole = if (role == UserRole.SUPER_ADMIN && auth.currentUser?.email != ADMIN_EMAIL) {
                UserRole.AGRI_MANAGER
            } else {
                role
            }
            val docRef = db.collection("users").document(userId)
            val existing = docRef.get().await()
            val profile = UserProfile(
                userId = userId,
                displayName = displayName.trim().take(80).ifBlank { "Durva Operator" },
                role = safeRole.name,
                verticalId = vertical.id,
                branchName = branchName.trim().take(120).ifBlank { vertical.defaultBranch }
            )
            if (existing.exists()) {
                docRef.update(profile.toUpdateMap()).await()
            } else {
                docRef.set(profile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // Company-Scoped Offline-First reactive Room streams
    fun observeLocalRecords(companyId: String, verticalId: Long): Flow<List<CachedRecordEntity>> =
        localDb.recordDao().observeActiveByVertical(companyId, verticalId)

    fun observeDeletedRecords(companyId: String): Flow<List<CachedRecordEntity>> =
        localDb.recordDao().observeDeletedByCompany(companyId)

    fun observeAllLocalRecords(companyId: String): Flow<List<CachedRecordEntity>> =
        localDb.recordDao().observeAllByCompany(companyId)

    fun observePendingSyncCount(companyId: String): Flow<Int> =
        localDb.recordDao().observePendingCount(companyId)

    fun observeSyncCheckpoint(companyId: String): Flow<SyncCheckpointEntity?> =
        localDb.syncCheckpointDao().observeCheckpoint(companyId)

    fun observeUiOverrides(companyId: String): Flow<List<CachedUiOverrideEntity>> =
        localDb.uiOverrideDao().observeByCompany(companyId)

    fun observeChatMessages(companyId: String, verticalId: Long): Flow<List<CachedChatMessageEntity>> =
        localDb.chatDao().observeByVertical(companyId, verticalId)

    fun observeBusinesses(companyId: String): Flow<List<CachedBusinessEntity>> =
        localDb.businessDao().observeActiveBusinesses(companyId)

    fun observeLocalFarmers(companyId: String, verticalId: Long): Flow<List<CachedFarmerEntity>> =
        localDb.farmerDao().observeActiveByVertical(companyId, verticalId)

    fun observeLocalSchedules(companyId: String, verticalId: Long): Flow<List<CachedScheduleEntity>> =
        localDb.scheduleDao().observeActiveByVertical(companyId, verticalId)

    suspend fun getLocalFarmerById(farmerId: String): CachedFarmerEntity? =
        localDb.farmerDao().getById(farmerId)

    suspend fun findDuplicateFarmerByMobile(
        companyId: String,
        mobileNumber: String,
        excludeFarmerId: String? = null
    ): CachedFarmerEntity? {
        val targetMobile = CompanyCrypto.normalizeFarmerMobileLoginId(mobileNumber)
        if (companyId.isBlank() || targetMobile.length < 6) return null
        return localDb.farmerDao().getAllSnapshot(companyId).firstOrNull { farmer ->
            !farmer.isDeleted &&
                farmer.id != excludeFarmerId &&
                CompanyCrypto.normalizeFarmerMobileLoginId(farmer.mobileNumber) == targetMobile
        }
    }

    suspend fun clearLegacyFarmerPin(farmerId: String) {
        if (farmerId.isBlank()) return
        val existing = localDb.farmerDao().getById(farmerId) ?: return
        if (existing.portalPin.isNotEmpty()) {
            localDb.farmerDao().upsert(existing.copy(portalPin = ""))
        }
    }

    suspend fun ensureDefaultBusinesses(
        companyId: String,
        userId: String,
        canWriteBusinesses: Boolean
    ) {
        if (!isCloudAuthenticated()) {
            localDb.recordDao().adoptAllToWorkspace(companyId, userId)
            localDb.farmerDao().adoptAllToWorkspace(companyId, userId)
            localDb.scheduleDao().adoptAllToWorkspace(companyId, userId)
            localDb.chatDao().adoptAllToWorkspace(companyId, userId)
            localDb.uiOverrideDao().adoptAllToWorkspace(companyId)
        }

        val existingLocal = localDb.businessDao().getAllForCompany(companyId)
        if (existingLocal.isNotEmpty()) return

        if (!isCloudAuthenticated()) {
            val priorBusinesses = localDb.businessDao().getBusinessesFromOtherCompanies(companyId)
            if (priorBusinesses.isNotEmpty()) {
                val deduplicated = priorBusinesses
                    .distinctBy { it.verticalId }
                    .map { it.copy(companyId = companyId, userId = userId) }
                localDb.businessDao().upsertAll(deduplicated)
                return
            }
        }

        // On multi-device login, check cloud first so we don't overwrite or duplicate existing company businesses
        val remoteExisting = if (isCloudAuthenticated()) {
            runCatching {
                companySub(companyId, "businesses").get().await()
                    .toObjects(BusinessUnit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.getOrNull()
        } else {
            null
        }

        if (!remoteExisting.isNullOrEmpty()) {
            val entities = remoteExisting.map {
                CachedBusinessEntity(
                    id = it.id,
                    companyId = companyId,
                    userId = it.userId,
                    verticalId = it.verticalId,
                    name = it.name,
                    sector = it.sector,
                    branchLocation = it.branchLocation,
                    description = it.description,
                    isDeleted = it.deleted,
                    createdAtEpochMs = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                    updatedAtEpochMs = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                    syncStatus = "SYNCED"
                )
            }
            localDb.businessDao().upsertAll(entities)
            return
        }

        val now = System.currentTimeMillis()
        val syncState = if (canWriteBusinesses) "PENDING_CREATE" else "SYNCED"
        val defaults = listOf(
            CachedBusinessEntity(
                id = "${companyId}_biz_consulting_1",
                companyId = companyId,
                userId = userId,
                verticalId = 1L,
                name = "Consulting",
                sector = "CONSULTING",
                branchLocation = "PS Durva Kavach Advisory, Pune",
                description = "Client advisory, target sheets & two-way consulting hub",
                isDeleted = false,
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
                syncStatus = syncState
            ),
            CachedBusinessEntity(
                id = "${companyId}_biz_agri_2",
                companyId = companyId,
                userId = userId,
                verticalId = 2L,
                name = "Agri Center",
                sector = "AGRI_CENTER",
                branchLocation = "PS Durva Kavach Agri Center, Sangli",
                description = "Input orders, soil advisory & farmer cooperative stock",
                isDeleted = false,
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
                syncStatus = syncState
            ),
            CachedBusinessEntity(
                id = "${companyId}_biz_logistics_3",
                companyId = companyId,
                userId = userId,
                verticalId = 3L,
                name = "Logistics",
                sector = "LOGISTICS",
                branchLocation = "PS Durva Kavach Logistics, Kolhapur Hub",
                description = "Fleet dispatch, route tracking & waybill operations",
                isDeleted = false,
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
                syncStatus = syncState
            )
        )
        localDb.businessDao().upsertAll(defaults)
        if (canWriteBusinesses && isCloudAuthenticated()) {
            flushPendingWrites(companyId, userId)
        }
    }

    suspend fun addBusiness(
        companyId: String,
        userId: String,
        name: String,
        sector: String,
        branchLocation: String,
        description: String?
    ): Result<CachedBusinessEntity> {
        val cleanName = name.trim().take(80)
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Business name is required"))
        }
        val nextVerticalId = (localDb.businessDao().getMaxVerticalId(companyId).coerceAtLeast(3L) + 1L).coerceAtMost(1000L)
        val bizId = "biz_${nextVerticalId}_${UUID.randomUUID().toString().replace("-", "").take(8)}"
        val now = System.currentTimeMillis()
        val safeSector = if (sector in listOf("CONSULTING", "AGRI_CENTER", "LOGISTICS", "GENERAL")) sector else "GENERAL"
        val entity = CachedBusinessEntity(
            id = bizId,
            companyId = companyId,
            userId = userId,
            verticalId = nextVerticalId,
            name = cleanName,
            sector = safeSector,
            branchLocation = branchLocation.trim().take(120).ifBlank { "PS Durva Kavach Branch" },
            description = description?.trim()?.take(300)?.ifBlank { null },
            isDeleted = false,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
            syncStatus = "PENDING_CREATE"
        )
        localDb.businessDao().upsert(entity)
        if (!isCloudAuthenticated()) {
            return Result.success(entity)
        }

        val docPath = "companies/$companyId/businesses/$bizId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val model = BusinessUnit(
                id = bizId,
                companyId = companyId,
                userId = uid,
                verticalId = nextVerticalId,
                name = entity.name,
                sector = safeSector,
                branchLocation = entity.branchLocation,
                description = entity.description,
                deleted = false
            )
            companySub(companyId, "businesses").document(bizId).set(model.toCreateMap()).await()
            val synced = entity.copy(syncStatus = "SYNCED")
            localDb.businessDao().upsert(synced)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeRemoteBusinessesSync(companyId: String, userId: String): Flow<Int> = flow {
        require(companyId.isNotBlank()) { "Company ID must not be blank" }
        if (!isCloudAuthenticated()) return@flow
        val path = "companies/$companyId/businesses"
        emitAll(
            companySub(companyId, "businesses")
                .snapshots()
                .map { snapshot ->
                    val pendingIds = localDb.businessDao().getPendingSync(companyId).map { it.id }.toSet()
                    val remote = snapshot.toObjects(
                        BusinessUnit::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.id !in pendingIds }
                        .map {
                            CachedBusinessEntity(
                                id = it.id,
                                companyId = companyId,
                                userId = it.userId,
                                verticalId = it.verticalId,
                                name = it.name,
                                sector = it.sector,
                                branchLocation = it.branchLocation,
                                description = it.description,
                                isDeleted = it.deleted,
                                createdAtEpochMs = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                                updatedAtEpochMs = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                                syncStatus = "SYNCED"
                            )
                        }
                    if (remote.isNotEmpty()) {
                        localDb.businessDao().upsertAll(remote)
                    }
                    remote.size
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Incremental (Delta) Sync for all company records, farmers & schedules.
     */
    suspend fun runDeltaSync(companyId: String, userId: String): Result<Int> {
        if (!isCloudAuthenticated()) return Result.success(0)
        val path = "companies/$companyId/records"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }

            // 1. Flush any offline creates/updates first
            flushPendingWrites(companyId, userId)

            // 2. Delta query since last checkpoint
            val checkpoint = localDb.syncCheckpointDao().getCheckpoint(companyId)
            val lastSyncMs = checkpoint?.lastDeltaSyncEpochMs ?: 0L
            val recRef = companySub(companyId, "records")
            val querySnapshot = if (lastSyncMs > 0L) {
                recRef.whereGreaterThan("updatedAt", Timestamp(Date(lastSyncMs))).get().await()
            } else {
                recRef.get().await()
            }

            val pendingRecordIds = localDb.recordDao().getPendingSync(companyId).map { it.id }.toSet()
            val entities = querySnapshot.toObjects(
                OperationRecord::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).filter { it.id !in pendingRecordIds }
                .map { it.toEntity(companyId = companyId, syncStatus = "SYNCED") }

            if (entities.isNotEmpty()) {
                localDb.recordDao().upsertAll(entities)
            }

            // Pull farmers, schedules & businesses as well so reinstalls restore full company data immediately
            val pendingBusinessIds = localDb.businessDao().getPendingSync(companyId).map { it.id }.toSet()
            val remoteBusinesses = runCatching {
                companySub(companyId, "businesses").get().await()
                    .toObjects(BusinessUnit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.id !in pendingBusinessIds }
                    .map {
                        CachedBusinessEntity(
                            id = it.id,
                            companyId = companyId,
                            userId = it.userId,
                            verticalId = it.verticalId,
                            name = it.name,
                            sector = it.sector,
                            branchLocation = it.branchLocation,
                            description = it.description,
                            isDeleted = it.deleted,
                            createdAtEpochMs = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            updatedAtEpochMs = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                            syncStatus = "SYNCED"
                        )
                    }
            }.getOrDefault(emptyList())
            if (remoteBusinesses.isNotEmpty()) {
                localDb.businessDao().upsertAll(remoteBusinesses)
            }

            val pendingFarmerIds = localDb.farmerDao().getPendingSync(companyId).map { it.id }.toSet()
            val remoteFarmers = runCatching {
                companySub(companyId, "farmers").get().await()
                    .toObjects(FarmerRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.id !in pendingFarmerIds }
                    .map { it.toEntity(companyId = companyId, syncStatus = "SYNCED") }
            }.getOrDefault(emptyList())
            if (remoteFarmers.isNotEmpty()) {
                localDb.farmerDao().upsertAll(remoteFarmers)
            }

            val pendingScheduleIds = localDb.scheduleDao().getPendingSync(companyId).map { it.id }.toSet()
            val remoteSchedules = runCatching {
                companySub(companyId, "schedules").get().await()
                    .toObjects(ScheduleRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.id !in pendingScheduleIds }
                    .map { it.toEntity(companyId = companyId, syncStatus = "SYNCED") }
            }.getOrDefault(emptyList())
            if (remoteSchedules.isNotEmpty()) {
                localDb.scheduleDao().upsertAll(remoteSchedules)
            }

            val totalSynced = entities.size + remoteBusinesses.size + remoteFarmers.size + remoteSchedules.size
            val maxUpdatedMs = entities.maxOfOrNull { it.updatedAtEpochMs } ?: System.currentTimeMillis()
            localDb.syncCheckpointDao().upsert(
                SyncCheckpointEntity(
                    userId = companyId,
                    lastDeltaSyncEpochMs = maxOf(lastSyncMs, maxUpdatedMs),
                    lastDeltaCount = totalSynced,
                    lastError = null
                )
            )
            Result.success(totalSynced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            localDb.syncCheckpointDao().upsert(
                SyncCheckpointEntity(
                    userId = companyId,
                    lastDeltaSyncEpochMs = localDb.syncCheckpointDao().getCheckpoint(companyId)?.lastDeltaSyncEpochMs ?: 0L,
                    lastDeltaCount = 0,
                    lastError = e.localizedMessage ?: "Offline failover active"
                )
            )
            Result.failure(e)
        }
    }

    fun observeRemoteRecordsSync(companyId: String, userId: String): Flow<Int> = flow {
        require(companyId.isNotBlank()) { "Company ID must not be blank" }
        if (!isCloudAuthenticated()) return@flow
        val path = "companies/$companyId/records"
        emitAll(
            companySub(companyId, "records")
                .snapshots()
                .map { snapshot ->
                    val pendingIds = localDb.recordDao().getPendingSync(companyId).map { it.id }.toSet()
                    val remoteRecords = snapshot.toObjects(
                        OperationRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.id !in pendingIds }
                        .map { it.toEntity(companyId = companyId, syncStatus = "SYNCED") }
                    if (remoteRecords.isNotEmpty()) {
                        localDb.recordDao().upsertAll(remoteRecords)
                    }
                    remoteRecords.size
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRemoteUiOverridesSync(companyId: String): Flow<Int> = flow {
        require(companyId.isNotBlank())
        if (!isCloudAuthenticated()) return@flow
        val path = "companies/$companyId/ui_overrides"
        emitAll(
            companySub(companyId, "ui_overrides")
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        UiOverride::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map {
                        CachedUiOverrideEntity(
                            id = "${companyId}_v${it.verticalId}_${it.fieldKey}",
                            companyId = companyId,
                            verticalId = it.verticalId,
                            fieldKey = it.fieldKey,
                            customLabel = it.customLabel,
                            updatedByUid = it.updatedByUid,
                            updatedAtEpochMs = it.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                            syncedToCloud = true
                        )
                    }
                    if (items.isNotEmpty()) {
                        localDb.uiOverrideDao().upsertAll(items)
                    }
                    items.size
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser != null) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRemoteChatSync(companyId: String, userId: String): Flow<Int> = flow {
        require(companyId.isNotBlank()) { "Company ID must not be blank" }
        if (!isCloudAuthenticated()) return@flow
        val path = "companies/$companyId/chat_messages"
        emitAll(
            companySub(companyId, "chat_messages")
                .snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map {
                        CachedChatMessageEntity(
                            id = it.id,
                            companyId = companyId,
                            userId = it.userId,
                            verticalId = it.verticalId,
                            threadId = it.threadId,
                            senderName = it.senderName,
                            senderRole = it.senderRole,
                            body = it.body,
                            isDeleted = it.deleted,
                            createdAtEpochMs = it.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            syncStatus = "SYNCED"
                        )
                    }
                    if (items.isNotEmpty()) {
                        localDb.chatDao().upsertAll(items)
                    }
                    items.size
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun flushPendingWrites(companyId: String, userId: String): Int {
        val uid = auth.currentUser?.uid ?: return 0
        if (uid != userId || companyId.isBlank()) return 0
        var syncedCount = 0

        val pendingRecords = localDb.recordDao().getPendingSync(companyId)
        for (entity in pendingRecords) {
            val docRef = companySub(companyId, "records").document(entity.id)
            try {
                val normalized = if (entity.userId.isBlank() || entity.userId == "local_dev") entity.copy(userId = uid) else entity
                val model = normalized.toRemoteModel(companyId)
                if (normalized.syncStatus == "PENDING_CREATE") {
                    docRef.set(model.copy(userId = uid).toCreateMap()).await()
                } else {
                    val exists = docRef.get().await().exists()
                    if (exists) {
                        docRef.update(model.toUpdateMap()).await()
                    } else {
                        docRef.set(model.copy(userId = uid).toCreateMap()).await()
                    }
                }
                localDb.recordDao().upsert(normalized.copy(syncStatus = "SYNCED"))
                syncedCount++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, docRef.path)
            }
        }

        val pendingChats = localDb.chatDao().getPendingSync(companyId)
        for (msg in pendingChats) {
            val docRef = companySub(companyId, "chat_messages").document(msg.id)
            try {
                docRef.set(
                    mapOf(
                        "companyId" to companyId,
                        "userId" to uid,
                        "verticalId" to msg.verticalId,
                        "threadId" to msg.threadId,
                        "senderName" to msg.senderName,
                        "senderRole" to msg.senderRole,
                        "body" to msg.body,
                        "deleted" to msg.isDeleted,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                localDb.chatDao().upsert(msg.copy(userId = uid, syncStatus = "SYNCED"))
                syncedCount++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, docRef.path)
            }
        }

        val pendingBusinesses = localDb.businessDao().getPendingSync(companyId)
        for (biz in pendingBusinesses) {
            val docRef = companySub(companyId, "businesses").document(biz.id)
            try {
                val model = BusinessUnit(
                    id = biz.id,
                    companyId = companyId,
                    userId = uid,
                    verticalId = biz.verticalId,
                    name = biz.name,
                    sector = biz.sector,
                    branchLocation = biz.branchLocation,
                    description = biz.description,
                    deleted = biz.isDeleted
                )
                docRef.set(model.toCreateMap()).await()
                localDb.businessDao().upsert(biz.copy(userId = uid, syncStatus = "SYNCED"))
                syncedCount++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, docRef.path)
            }
        }

        val pendingFarmers = localDb.farmerDao().getPendingSync(companyId)
        for (farmer in pendingFarmers) {
            val docRef = companySub(companyId, "farmers").document(farmer.id)
            try {
                val normalized = if (farmer.userId.isBlank() || farmer.userId == "local_dev") farmer.copy(userId = uid) else farmer
                val model = normalized.toRemoteModel(companyId)
                if (normalized.syncStatus == "PENDING_CREATE") {
                    docRef.set(model.copy(userId = uid).toCreateMap()).await()
                } else {
                    val exists = docRef.get().await().exists()
                    if (exists) docRef.update(model.toUpdateMap()).await() else docRef.set(model.copy(userId = uid).toCreateMap()).await()
                }
                localDb.farmerDao().upsert(normalized.copy(syncStatus = "SYNCED"))
                syncedCount++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, docRef.path)
            }
        }

        val pendingSchedules = localDb.scheduleDao().getPendingSync(companyId)
        for (sched in pendingSchedules) {
            val docRef = companySub(companyId, "schedules").document(sched.id)
            try {
                val normalized = if (sched.userId.isBlank() || sched.userId == "local_dev") sched.copy(userId = uid) else sched
                val model = normalized.toRemoteModel(companyId)
                if (normalized.syncStatus == "PENDING_CREATE") {
                    docRef.set(model.copy(userId = uid).toCreateMap()).await()
                } else {
                    val exists = docRef.get().await().exists()
                    if (exists) docRef.update(model.toUpdateMap()).await() else docRef.set(model.copy(userId = uid).toCreateMap()).await()
                }
                localDb.scheduleDao().upsert(normalized.copy(syncStatus = "SYNCED"))
                syncedCount++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, docRef.path)
            }
        }
        return syncedCount
    }

    fun observeRemoteFarmersSync(companyId: String, userId: String): Flow<Int> = flow {
        require(companyId.isNotBlank()) { "Company ID must not be blank" }
        if (!isCloudAuthenticated()) return@flow
        val path = "companies/$companyId/farmers"
        emitAll(
            companySub(companyId, "farmers")
                .snapshots()
                .map { snapshot ->
                    val pendingIds = localDb.farmerDao().getPendingSync(companyId).map { it.id }.toSet()
                    val remote = snapshot.toObjects(
                        FarmerRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.id !in pendingIds }
                        .map { it.toEntity(companyId = companyId, syncStatus = "SYNCED") }
                    if (remote.isNotEmpty()) {
                        localDb.farmerDao().upsertAll(remote)
                    }
                    remote.size
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRemoteSchedulesSync(companyId: String, userId: String): Flow<Int> = flow {
        require(companyId.isNotBlank()) { "Company ID must not be blank" }
        if (!isCloudAuthenticated()) return@flow
        val path = "companies/$companyId/schedules"
        emitAll(
            companySub(companyId, "schedules")
                .snapshots()
                .map { snapshot ->
                    val pendingIds = localDb.scheduleDao().getPendingSync(companyId).map { it.id }.toSet()
                    val remote = snapshot.toObjects(
                        ScheduleRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.id !in pendingIds }
                        .map { it.toEntity(companyId = companyId, syncStatus = "SYNCED") }
                    if (remote.isNotEmpty()) {
                        localDb.scheduleDao().upsertAll(remote)
                    }
                    remote.size
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertFarmer(
        companyId: String,
        userId: String,
        existingId: String?,
        verticalId: Long,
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
        cropsJson: String
    ): Result<String> {
        val cleanName = fullName.trim().take(120)
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Farmer full name is required"))
        }
        val farmerId = existingId?.takeIf { it.isNotBlank() }
            ?: "farmer_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val existingLocal = localDb.farmerDao().getById(farmerId)
        val isCreate = existingLocal == null
        val nowMs = System.currentTimeMillis()

        val entity = CachedFarmerEntity(
            id = farmerId,
            companyId = companyId,
            userId = userId,
            verticalId = verticalId.coerceIn(1L, 1000L),
            fullName = cleanName,
            mobileNumber = SelfHealingEngine.sanitizePhone(mobileNumber),
            // Passwords/PINs are hashed via PBKDF2 in company_directory and NEVER stored in plaintext
            portalPin = "",
            photoUri = photoUri.trim().take(500),
            country = country.trim().take(60).ifBlank { "India" },
            state = state.trim().take(60).ifBlank { "Maharashtra" },
            district = district.trim().take(80),
            taluka = taluka.trim().take(80),
            village = village.trim().take(100),
            pinCode = SelfHealingEngine.sanitizePinCode(pinCode),
            latitude = latitude.coerceIn(-90.0, 90.0),
            longitude = longitude.coerceIn(-180.0, 180.0),
            dealerName = dealerName.trim().take(120),
            dealerOwner = dealerOwner.trim().take(80),
            dealerPhone = SelfHealingEngine.sanitizePhone(dealerPhone),
            cropsJson = cropsJson.take(8000).ifBlank { "[]" },
            isDeleted = false,
            createdAtEpochMs = existingLocal?.createdAtEpochMs ?: nowMs,
            updatedAtEpochMs = nowMs,
            syncStatus = if (isCreate) "PENDING_CREATE" else "PENDING_UPDATE"
        )
        localDb.farmerDao().upsert(entity)
        if (!isCloudAuthenticated()) {
            return Result.success(farmerId)
        }

        val docPath = "companies/$companyId/farmers/$farmerId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = companySub(companyId, "farmers").document(farmerId)
            val remote = entity.toRemoteModel(companyId)
            if (isCreate) {
                docRef.set(remote.toCreateMap()).await()
            } else {
                val remoteDoc = docRef.get().await()
                if (remoteDoc.exists()) docRef.update(remote.toUpdateMap()).await()
                else docRef.set(remote.toCreateMap()).await()
            }
            localDb.farmerDao().upsert(entity.copy(syncStatus = "SYNCED"))
            Result.success(farmerId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun softDeleteFarmer(companyId: String, userId: String, farmerId: String): Result<Unit> {
        val local = localDb.farmerDao().getById(farmerId)
            ?: return Result.failure(IllegalArgumentException("Farmer not found"))
        val updated = local.copy(
            isDeleted = true,
            updatedAtEpochMs = System.currentTimeMillis(),
            syncStatus = "PENDING_UPDATE"
        )
        localDb.farmerDao().upsert(updated)
        if (!isCloudAuthenticated()) {
            return Result.success(Unit)
        }
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            companySub(companyId, "farmers").document(farmerId)
                .update(mapOf("deleted" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
            localDb.farmerDao().upsert(updated.copy(syncStatus = "SYNCED"))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "companies/$companyId/farmers/$farmerId")
            Result.failure(e)
        }
    }

    suspend fun upsertSchedule(
        companyId: String,
        userId: String,
        existingId: String?,
        verticalId: Long,
        farmerId: String,
        farmerName: String,
        cropName: String,
        season: String,
        scheduleDateIso: String,
        dayNumber: Long,
        stepNumber: Long,
        method: String,
        productsJson: String,
        advisoryTip: String,
        isDone: Boolean
    ): Result<String> {
        val schedId = existingId?.takeIf { it.isNotBlank() }
            ?: "sched_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val existingLocal = localDb.scheduleDao().getById(schedId)
        val isCreate = existingLocal == null
        val nowMs = System.currentTimeMillis()

        val entity = CachedScheduleEntity(
            id = schedId,
            companyId = companyId,
            userId = userId,
            verticalId = verticalId.coerceIn(1L, 1000L),
            farmerId = farmerId.trim().take(128).ifBlank { "farmer_default" },
            farmerName = farmerName.trim().take(120).ifBlank { "Farmer" },
            cropName = cropName.trim().take(100).ifBlank { "Grapes" },
            season = season.trim().take(80),
            scheduleDateIso = SelfHealingEngine.sanitizeIsoDate(
                scheduleDateIso,
                com.example.model.todayIsoDate()
            ),
            dayNumber = dayNumber.coerceIn(-365L, 2000L),
            stepNumber = stepNumber.coerceIn(1L, 10000L),
            method = method.trim().take(80).ifBlank { "फवारणी (Spray)" },
            productsJson = productsJson.take(12000).ifBlank { "[]" },
            advisoryTip = advisoryTip.trim().take(1000),
            isDone = isDone,
            isDeleted = false,
            createdAtEpochMs = existingLocal?.createdAtEpochMs ?: nowMs,
            updatedAtEpochMs = nowMs,
            syncStatus = if (isCreate) "PENDING_CREATE" else "PENDING_UPDATE"
        )
        localDb.scheduleDao().upsert(entity)
        if (!isCloudAuthenticated()) {
            return Result.success(schedId)
        }

        val docPath = "companies/$companyId/schedules/$schedId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = companySub(companyId, "schedules").document(schedId)
            val remote = entity.toRemoteModel(companyId)
            if (isCreate) {
                docRef.set(remote.toCreateMap()).await()
            } else {
                val remoteDoc = docRef.get().await()
                if (remoteDoc.exists()) docRef.update(remote.toUpdateMap()).await()
                else docRef.set(remote.toCreateMap()).await()
            }
            localDb.scheduleDao().upsert(entity.copy(syncStatus = "SYNCED"))
            Result.success(schedId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleScheduleDone(companyId: String, userId: String, scheduleId: String, done: Boolean): Result<Unit> {
        val local = localDb.scheduleDao().getById(scheduleId)
            ?: return Result.failure(IllegalArgumentException("Schedule not found"))
        val updated = local.copy(
            isDone = done,
            updatedAtEpochMs = System.currentTimeMillis(),
            syncStatus = "PENDING_UPDATE"
        )
        localDb.scheduleDao().upsert(updated)
        if (!isCloudAuthenticated()) {
            return Result.success(Unit)
        }
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            companySub(companyId, "schedules").document(scheduleId)
                .update(mapOf("isDone" to done, "updatedAt" to FieldValue.serverTimestamp())).await()
            localDb.scheduleDao().upsert(updated.copy(syncStatus = "SYNCED"))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "companies/$companyId/schedules/$scheduleId")
            Result.failure(e)
        }
    }

    suspend fun softDeleteSchedule(companyId: String, userId: String, scheduleId: String): Result<Unit> {
        val local = localDb.scheduleDao().getById(scheduleId)
            ?: return Result.failure(IllegalArgumentException("Schedule not found"))
        val updated = local.copy(
            isDeleted = true,
            updatedAtEpochMs = System.currentTimeMillis(),
            syncStatus = "PENDING_UPDATE"
        )
        localDb.scheduleDao().upsert(updated)
        if (!isCloudAuthenticated()) {
            return Result.success(Unit)
        }
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            companySub(companyId, "schedules").document(scheduleId)
                .update(mapOf("deleted" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
            localDb.scheduleDao().upsert(updated.copy(syncStatus = "SYNCED"))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "companies/$companyId/schedules/$scheduleId")
            Result.failure(e)
        }
    }

    suspend fun upsertRecord(
        companyId: String,
        userId: String,
        existingId: String? = null,
        verticalId: Long,
        recordType: String,
        title: String,
        subtitle: String,
        locationName: String,
        latitude: Double,
        longitude: Double,
        amountInr: Double,
        quantity: Long,
        status: RecordStatus,
        branchName: String,
        notes: String?
    ): Result<String> {
        val recordId = existingId?.takeIf { it.isNotBlank() } ?: "rec_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val nowMs = System.currentTimeMillis()
        val existingLocal = localDb.recordDao().getById(recordId)
        val isCreate = existingLocal == null

        val entity = CachedRecordEntity(
            id = recordId,
            companyId = companyId,
            userId = userId,
            verticalId = verticalId.coerceIn(1L, 1000L),
            recordType = recordType.trim().take(40).ifBlank { VerticalType.fromId(verticalId).defaultRecordType },
            title = title.trim().take(120).ifBlank { "Operational Entry" },
            subtitle = subtitle.trim().take(200),
            locationName = locationName.trim().take(120),
            latitude = latitude.coerceIn(-90.0, 90.0),
            longitude = longitude.coerceIn(-180.0, 180.0),
            amountInr = amountInr.coerceIn(0.0, 100_000_000.0),
            quantity = quantity.coerceIn(0L, 1_000_000L),
            status = status.name,
            branchName = branchName.trim().take(120).ifBlank { VerticalType.fromId(verticalId).defaultBranch },
            notes = notes?.trim()?.take(4000)?.ifBlank { null },
            isDeleted = false,
            createdAtEpochMs = existingLocal?.createdAtEpochMs ?: nowMs,
            updatedAtEpochMs = nowMs,
            syncStatus = if (isCreate) "PENDING_CREATE" else "PENDING_UPDATE"
        )

        localDb.recordDao().upsert(entity)
        if (!isCloudAuthenticated()) {
            return Result.success(recordId)
        }

        val docPath = "companies/$companyId/records/$recordId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = companySub(companyId, "records").document(recordId)
            val remote = entity.toRemoteModel(companyId)
            if (isCreate) {
                docRef.set(remote.toCreateMap()).await()
            } else {
                val remoteDoc = docRef.get().await()
                if (remoteDoc.exists()) {
                    docRef.update(remote.toUpdateMap()).await()
                } else {
                    docRef.set(remote.toCreateMap()).await()
                }
            }
            localDb.recordDao().upsert(entity.copy(syncStatus = "SYNCED"))
            Result.success(recordId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun softDeleteOrRestoreRecord(
        companyId: String,
        userId: String,
        recordId: String,
        deleted: Boolean
    ): Result<Unit> {
        val local = localDb.recordDao().getById(recordId)
            ?: return Result.failure(IllegalArgumentException("Record not found locally"))
        val updated = local.copy(
            isDeleted = deleted,
            updatedAtEpochMs = System.currentTimeMillis(),
            syncStatus = "PENDING_UPDATE"
        )
        localDb.recordDao().upsert(updated)
        if (!isCloudAuthenticated()) {
            return Result.success(Unit)
        }

        val docPath = "companies/$companyId/records/$recordId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            companySub(companyId, "records").document(recordId)
                .update(
                    mapOf(
                        "deleted" to deleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            localDb.recordDao().upsert(updated.copy(syncStatus = "SYNCED"))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveUiOverride(
        companyId: String,
        userId: String,
        verticalId: Long,
        fieldKey: String,
        customLabel: String
    ): Result<Boolean> {
        val sanitizedKey = fieldKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)
        val remoteDocId = "v${verticalId}_${sanitizedKey}"
        val localId = "${companyId}_$remoteDocId"
        val cleanLabel = customLabel.trim().take(80)
        if (cleanLabel.isBlank()) {
            return Result.failure(IllegalArgumentException("Label cannot be empty"))
        }

        val entity = CachedUiOverrideEntity(
            id = localId,
            companyId = companyId,
            verticalId = verticalId,
            fieldKey = sanitizedKey,
            customLabel = cleanLabel,
            updatedByUid = userId,
            updatedAtEpochMs = System.currentTimeMillis(),
            syncedToCloud = false
        )
        localDb.uiOverrideDao().upsert(entity)
        if (!isCloudAuthenticated()) {
            return Result.success(false)
        }

        val docPath = "companies/$companyId/ui_overrides/$remoteDocId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = companySub(companyId, "ui_overrides").document(remoteDocId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "verticalId" to verticalId,
                        "fieldKey" to sanitizedKey,
                        "customLabel" to cleanLabel,
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "companyId" to companyId,
                        "tenantId" to TENANT_ID,
                        "verticalId" to verticalId,
                        "fieldKey" to sanitizedKey,
                        "customLabel" to cleanLabel,
                        "updatedByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            localDb.uiOverrideDao().upsert(entity.copy(syncedToCloud = true))
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.success(false)
        }
    }

    suspend fun resetUiOverride(overrideId: String) {
        localDb.uiOverrideDao().removeById(overrideId)
    }

    suspend fun sendChatMessage(
        companyId: String,
        userId: String,
        verticalId: Long,
        senderName: String,
        senderRole: String,
        body: String
    ): Result<Unit> {
        val cleanBody = body.trim().take(1000)
        if (cleanBody.isBlank()) return Result.failure(IllegalArgumentException("Message is empty"))
        val safeRole = if (
            senderRole in listOf("CONSULTANT", "CLIENT", "MANAGER", "FARMER", "DEALER", "AGRI_OFFICER", "DISPATCHER", "DRIVER", "STAFF")
        ) senderRole else "CONSULTANT"
        val messageId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val entity = CachedChatMessageEntity(
            id = messageId,
            companyId = companyId,
            userId = userId,
            verticalId = verticalId,
            threadId = "vertical_${verticalId}_hub",
            senderName = senderName.trim().take(80).ifBlank { "Durva Operator" },
            senderRole = safeRole,
            body = cleanBody,
            isDeleted = false,
            createdAtEpochMs = System.currentTimeMillis(),
            syncStatus = "PENDING_CREATE"
        )
        localDb.chatDao().upsert(entity)
        if (!isCloudAuthenticated()) {
            return Result.success(Unit)
        }

        val docPath = "companies/$companyId/chat_messages/$messageId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            companySub(companyId, "chat_messages").document(messageId).set(
                mapOf(
                    "companyId" to companyId,
                    "userId" to uid,
                    "verticalId" to verticalId,
                    "threadId" to entity.threadId,
                    "senderName" to entity.senderName,
                    "senderRole" to safeRole,
                    "body" to cleanBody,
                    "deleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            localDb.chatDao().upsert(entity.copy(syncStatus = "SYNCED"))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun buildBackupSnapshotJson(companyId: String, companyName: String, userId: String): String {
        val records = localDb.recordDao().getAllSnapshot(companyId)
        val farmers = localDb.farmerDao().getAllSnapshot(companyId)
        val schedules = localDb.scheduleDao().getAllSnapshot(companyId)
        val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US)
        val exportedAt = formatter.format(Date())
        val rows = JSONArray()
        records.forEach { r ->
            rows.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("company_id", companyId)
                    put("vertical_id", r.verticalId)
                    put("record_type", r.recordType)
                    put("title", r.title)
                    put("subtitle", r.subtitle)
                    put("location_name", r.locationName)
                    put("latitude", r.latitude)
                    put("longitude", r.longitude)
                    put("amount_inr", r.amountInr)
                    put("quantity", r.quantity)
                    put("status", r.status)
                    put("branch_name", r.branchName)
                    put("notes", r.notes ?: "")
                    put("is_deleted", r.isDeleted)
                    put("sync_status", r.syncStatus)
                    put("updated_at_epoch_ms", r.updatedAtEpochMs)
                }
            )
        }
        val farmerRows = JSONArray()
        farmers.forEach { f ->
            farmerRows.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("company_id", companyId)
                    put("vertical_id", f.verticalId)
                    put("full_name", f.fullName)
                    put("village", f.village)
                    put("taluka", f.taluka)
                    put("district", f.district)
                    put("dealer_name", f.dealerName)
                    put("crops_json", f.cropsJson)
                    put("is_deleted", f.isDeleted)
                    put("sync_status", f.syncStatus)
                }
            )
        }
        val scheduleRows = JSONArray()
        schedules.forEach { s ->
            scheduleRows.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("company_id", companyId)
                    put("vertical_id", s.verticalId)
                    put("farmer_id", s.farmerId)
                    put("crop_name", s.cropName)
                    put("schedule_date", s.scheduleDateIso)
                    put("day_number", s.dayNumber)
                    put("method", s.method)
                    put("products_json", s.productsJson)
                    put("is_done", s.isDone)
                    put("is_deleted", s.isDeleted)
                }
            )
        }
        val payload = JSONObject().apply {
            put("entity", companyName)
            put("tenant_id", TENANT_ID)
            put("company_id", companyId)
            put("user_id", userId)
            put("exported_at", exportedAt)
            put("record_count", records.size)
            put("farmer_count", farmers.size)
            put("schedule_count", schedules.size)
            put("records", rows)
            put("farmers", farmerRows)
            put("schedules", scheduleRows)
        }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(payload.toString().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        payload.put("sha256_integrity", digest)
        return payload.toString(2)
    }

    private fun OperationRecord.toEntity(companyId: String, syncStatus: String): CachedRecordEntity = CachedRecordEntity(
        id = id,
        companyId = companyId,
        userId = userId,
        verticalId = verticalId,
        recordType = recordType,
        title = title,
        subtitle = subtitle,
        locationName = locationName,
        latitude = latitude,
        longitude = longitude,
        amountInr = amountInr,
        quantity = quantity,
        status = status,
        branchName = branchName,
        notes = notes,
        isDeleted = deleted,
        createdAtEpochMs = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAtEpochMs = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
        syncStatus = syncStatus
    )

    private fun CachedRecordEntity.toRemoteModel(activeCompanyId: String): OperationRecord = OperationRecord(
        id = id,
        companyId = activeCompanyId,
        userId = userId,
        verticalId = verticalId,
        recordType = recordType,
        title = title,
        subtitle = subtitle,
        locationName = locationName,
        latitude = latitude,
        longitude = longitude,
        amountInr = amountInr,
        quantity = quantity,
        status = status,
        branchName = branchName,
        notes = notes,
        deleted = isDeleted
    )

    private fun FarmerRecord.toEntity(companyId: String, syncStatus: String): CachedFarmerEntity = CachedFarmerEntity(
        id = id,
        companyId = companyId,
        userId = userId,
        verticalId = verticalId,
        fullName = fullName,
        mobileNumber = mobileNumber,
        portalPin = "",
        photoUri = photoUri,
        country = country,
        state = state,
        district = district,
        taluka = taluka,
        village = village,
        pinCode = pinCode,
        latitude = latitude,
        longitude = longitude,
        dealerName = dealerName,
        dealerOwner = dealerOwner,
        dealerPhone = dealerPhone,
        cropsJson = cropsJson,
        isDeleted = deleted,
        createdAtEpochMs = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAtEpochMs = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
        syncStatus = syncStatus
    )

    private fun CachedFarmerEntity.toRemoteModel(activeCompanyId: String): FarmerRecord = FarmerRecord(
        id = id,
        companyId = activeCompanyId,
        userId = userId,
        verticalId = verticalId,
        fullName = fullName,
        mobileNumber = mobileNumber,
        portalPin = portalPin,
        photoUri = photoUri,
        country = country,
        state = state,
        district = district,
        taluka = taluka,
        village = village,
        pinCode = pinCode,
        latitude = latitude,
        longitude = longitude,
        dealerName = dealerName,
        dealerOwner = dealerOwner,
        dealerPhone = dealerPhone,
        cropsJson = cropsJson,
        deleted = isDeleted
    )

    private fun ScheduleRecord.toEntity(companyId: String, syncStatus: String): CachedScheduleEntity = CachedScheduleEntity(
        id = id,
        companyId = companyId,
        userId = userId,
        verticalId = verticalId,
        farmerId = farmerId,
        farmerName = farmerName,
        cropName = cropName,
        season = season,
        scheduleDateIso = scheduleDateIso,
        dayNumber = dayNumber,
        stepNumber = stepNumber,
        method = method,
        productsJson = productsJson,
        advisoryTip = advisoryTip,
        isDone = isDone,
        isDeleted = deleted,
        createdAtEpochMs = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
        updatedAtEpochMs = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
        syncStatus = syncStatus
    )

    private fun CachedScheduleEntity.toRemoteModel(activeCompanyId: String): ScheduleRecord = ScheduleRecord(
        id = id,
        companyId = activeCompanyId,
        userId = userId,
        verticalId = verticalId,
        farmerId = farmerId,
        farmerName = farmerName,
        cropName = cropName,
        season = season,
        scheduleDateIso = scheduleDateIso,
        dayNumber = dayNumber,
        stepNumber = stepNumber,
        method = method,
        productsJson = productsJson,
        advisoryTip = advisoryTip,
        isDone = isDone,
        deleted = isDeleted
    )

    companion object {
        const val TENANT_ID = "ps_durva_kavach"
        const val ADMIN_EMAIL = "primeshrivardhan@gmail.com"
    }
}
