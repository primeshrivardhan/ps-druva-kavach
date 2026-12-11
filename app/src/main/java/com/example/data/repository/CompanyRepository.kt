package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.local.CachedFarmerEntity
import com.example.data.local.DurvaDatabase
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.model.ActiveCompanySession
import com.example.model.AppModulePermission
import com.example.model.BusinessUnit
import com.example.model.CompanyDirectoryEntry
import com.example.model.CompanyLoginAliasEntry
import com.example.model.CompanyMember
import com.example.model.CompanyProfile
import com.example.model.CompanyStaffAccount
import com.example.model.FarmerRecord
import com.example.model.OperationRecord
import com.example.model.PendingCredentialSyncStore
import com.example.model.ScheduleRecord
import com.example.model.UserRole
import com.example.util.CompanyCrypto
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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
import java.util.UUID

data class CompanyLoginMatch(
    val companyId: String,
    val companyName: String,
    val directoryKey: String,
    val loginId: String,
    val displayName: String,
    val role: String
)

class MultipleCompanyMatchesException(
    val matches: List<CompanyLoginMatch>
) : IllegalStateException("हा Login ID एकापेक्षा जास्त कंपन्यांमध्ये आहे. कृपया कंपनी निवडा.")

data class FarmerCredentialSyncResult(
    val generatedPassword: String? = null
)

class CompanyRepository(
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

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Google authentication required first.")

    suspend fun hasUnmigratedLocalData(): Boolean {
        return localDb.farmerDao().getUnlinkedFarmers().isNotEmpty() ||
            localDb.scheduleDao().getUnlinkedSchedules().isNotEmpty() ||
            localDb.recordDao().getUnlinkedRecords().isNotEmpty() ||
            localDb.businessDao().getUnlinkedBusinesses().isNotEmpty()
    }

    suspend fun createCompanyProfile(
        companyName: String,
        branchLocation: String,
        loginId: String,
        password: String,
        migrateExistingData: Boolean
    ): Result<ActiveCompanySession> {
        val cleanName = companyName.trim().take(100)
        val cleanBranch = branchLocation.trim().take(120).ifBlank { "Maharashtra" }
        val normalizedLogin = CompanyCrypto.normalizeLoginId(loginId).take(50)
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("कृपया कंपनीचे नाव टाका."))
        }
        if (normalizedLogin.length < 3) {
            return Result.failure(IllegalArgumentException("Login ID किमान 3 अक्षरांचा असावा."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("पासवर्ड किमान 6 अक्षरांचा असावा."))
        }

        return try {
            val uid = requireUserId()
            val companyId = "comp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val directoryKey = CompanyCrypto.directoryKeyForCompanyLoginId(companyId, normalizedLogin)
            val salt = CompanyCrypto.generateSaltBase64()
            val hash = CompanyCrypto.hashPassword(password, salt)
            val operatorName = (auth.currentUser?.displayName ?: "$cleanName Admin").trim().take(80)

            val companyProfile = CompanyProfile(
                companyId = companyId,
                name = cleanName,
                branchLocation = cleanBranch,
                loginId = normalizedLogin,
                ownerUid = uid,
                deleted = false
            )
            db.collection("companies").document(companyId).set(companyProfile.toCreateMap()).await()

            val dirEntry = CompanyDirectoryEntry(
                companyId = companyId,
                companyName = cleanName,
                loginId = normalizedLogin,
                accountType = "COMPANY_ADMIN",
                staffId = "admin",
                displayName = operatorName,
                role = UserRole.SUPER_ADMIN.name,
                allowedModules = AppModulePermission.ALL_KEYS,
                passwordSalt = salt,
                passwordHash = hash,
                active = true,
                createdByUid = uid
            )
            db.collection("company_directory").document(directoryKey).set(dirEntry.toCreateMap()).await()

            val member = CompanyMember(
                userId = uid,
                companyId = companyId,
                directoryKey = directoryKey,
                passwordHash = hash,
                loginId = normalizedLogin,
                displayName = operatorName,
                accountType = "COMPANY_ADMIN",
                staffId = "admin",
                role = UserRole.SUPER_ADMIN.name,
                allowedModules = AppModulePermission.ALL_KEYS,
                active = true
            )
            db.collection("companies").document(companyId)
                .collection("members").document(uid)
                .set(member.toCreateMap()).await()

            writeLoginAliasEntry(
                normalizedLoginId = normalizedLogin,
                companyId = companyId,
                companyName = cleanName,
                directoryKey = directoryKey,
                staffId = "admin",
                active = true
            )

            if (migrateExistingData) {
                migrateLegacyDataToCompany(uid, companyId)
            }

            saveUserSessionPointer(uid, companyId, directoryKey)

            Result.success(
                ActiveCompanySession(
                    uid = uid,
                    companyId = companyId,
                    companyName = cleanName,
                    branchLocation = cleanBranch,
                    loginId = normalizedLogin,
                    directoryKey = directoryKey,
                    accountType = "COMPANY_ADMIN",
                    staffId = "admin",
                    displayName = operatorName,
                    role = UserRole.SUPER_ADMIN.name,
                    allowedModules = AppModulePermission.ALL_KEYS,
                    active = true,
                    verifiedPasswordHash = hash
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "companies")
            Result.failure(e)
        }
    }

    private suspend fun writeLoginAliasEntry(
        normalizedLoginId: String,
        companyId: String,
        companyName: String,
        directoryKey: String,
        staffId: String,
        active: Boolean
    ) {
        if (normalizedLoginId.isBlank() || companyId.isBlank() || directoryKey.isBlank()) return
        val aliasKey = CompanyCrypto.aliasKeyForLoginId(normalizedLoginId)
        val entry = CompanyLoginAliasEntry(
            aliasKey = aliasKey,
            companyId = companyId,
            companyName = companyName,
            directoryKey = directoryKey,
            staffId = staffId,
            active = active
        )
        db.collection("login_aliases").document(aliasKey)
            .collection("entries").document(companyId)
            .set(entry.toWriteMap())
            .await()
    }

    private suspend fun resolveLoginCandidates(
        lookupIds: List<String>,
        preferredCompanyId: String? = null
    ): List<Pair<String, CompanyDirectoryEntry>> {
        val candidates = linkedMapOf<String, CompanyDirectoryEntry>()
        for (normId in lookupIds) {
            val aliasKey = CompanyCrypto.aliasKeyForLoginId(normId)
            if (!preferredCompanyId.isNullOrBlank()) {
                val scopedKey = CompanyCrypto.directoryKeyForCompanyLoginId(preferredCompanyId, normId)
                runCatching { db.collection("company_directory").document(scopedKey).get().await() }
                    .getOrNull()
                    ?.takeIf { it.exists() }
                    ?.toObject(CompanyDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.let { candidates[scopedKey] = it }

                runCatching {
                    db.collection("login_aliases").document(aliasKey)
                        .collection("entries").document(preferredCompanyId).get().await()
                }.getOrNull()?.let { aliasSnap ->
                    val dirKey = aliasSnap.getString("directoryKey").orEmpty()
                    if (dirKey.isNotBlank() && dirKey !in candidates) {
                        runCatching { db.collection("company_directory").document(dirKey).get().await() }
                            .getOrNull()
                            ?.takeIf { it.exists() }
                            ?.toObject(CompanyDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.let { candidates[dirKey] = it }
                    }
                }
            } else {
                val aliasEntries = runCatching {
                    db.collection("login_aliases").document(aliasKey)
                        .collection("entries")
                        .whereEqualTo("active", true)
                        .get()
                        .await()
                        .toObjects(CompanyLoginAliasEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.getOrDefault(emptyList())

                for (alias in aliasEntries) {
                    val dirKey = alias.directoryKey.ifBlank {
                        if (alias.companyId.isNotBlank()) CompanyCrypto.directoryKeyForCompanyLoginId(alias.companyId, normId) else ""
                    }
                    if (dirKey.isNotBlank() && dirKey !in candidates) {
                        runCatching { db.collection("company_directory").document(dirKey).get().await() }
                            .getOrNull()
                            ?.takeIf { it.exists() }
                            ?.toObject(CompanyDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.let { candidates[dirKey] = it }
                    }
                }
            }

            // Legacy unscoped fallback for older company/farmer records created before scoped aliases
            if (aliasKey !in candidates) {
                runCatching { db.collection("company_directory").document(aliasKey).get().await() }
                    .getOrNull()
                    ?.takeIf { it.exists() }
                    ?.toObject(CompanyDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.let { entry ->
                        if (preferredCompanyId.isNullOrBlank() || entry.companyId == preferredCompanyId) {
                            candidates[aliasKey] = entry
                        }
                    }
            }
        }
        return candidates.entries.map { it.key to it.value }
    }

    suspend fun loginToCompanyProfile(
        loginId: String,
        password: String,
        migrateExistingData: Boolean,
        preferredCompanyId: String? = null
    ): Result<ActiveCompanySession> {
        val normalizedLogin = CompanyCrypto.normalizeLoginId(loginId).take(50)
        val normalizedMobile = CompanyCrypto.normalizeFarmerMobileLoginId(loginId).take(50)
        val lookupIds = buildList {
            if (normalizedLogin.length >= 3) add(normalizedLogin)
            if (normalizedMobile.length >= 6 && normalizedMobile != normalizedLogin) add(normalizedMobile)
        }
        if (lookupIds.isEmpty() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("कृपया वैध Login ID आणि Password टाका."))
        }

        return try {
            val uid = requireUserId()
            val candidates = resolveLoginCandidates(lookupIds, preferredCompanyId)
            if (candidates.isEmpty()) {
                return Result.failure(IllegalStateException("हा Login ID किंवा कंपनी प्रोफाइल सापडले नाही."))
            }

            val activeCandidates = candidates.filter { it.second.active }
            if (activeCandidates.isEmpty()) {
                return Result.failure(IllegalStateException("हे लॉगिन खाते कंपनी अॅडमिनने तात्पुरते बंद केले आहे."))
            }

            val verifiedMatches = mutableListOf<Pair<String, CompanyDirectoryEntry>>()
            for ((dirKey, entry) in activeCandidates) {
                val ok = CompanyCrypto.verifyPassword(
                    password = password,
                    saltBase64 = entry.passwordSalt,
                    expectedHashBase64 = entry.passwordHash
                )
                if (ok) {
                    verifiedMatches.add(dirKey to entry)
                }
            }

            if (verifiedMatches.isEmpty()) {
                return Result.failure(IllegalArgumentException("चुकीचा Password. कृपया पुन्हा प्रयत्न करा."))
            }

            if (verifiedMatches.size > 1 && preferredCompanyId.isNullOrBlank()) {
                val companyMatches = verifiedMatches.distinctBy { it.second.companyId }.map { (dirKey, entry) ->
                    CompanyLoginMatch(
                        companyId = entry.companyId,
                        companyName = entry.companyName.ifBlank { "PS Durva Kavach" },
                        directoryKey = dirKey,
                        loginId = entry.loginId,
                        displayName = entry.displayName,
                        role = entry.role
                    )
                }
                if (companyMatches.size > 1) {
                    return Result.failure(MultipleCompanyMatchesException(companyMatches))
                }
            }

            val (directoryKey, entry) = verifiedMatches.first()
            val sanitizedModules = AppModulePermission.sanitizeList(entry.allowedModules)
            val memberRef = db.collection("companies").document(entry.companyId)
                .collection("members").document(uid)
            val memberSnap = memberRef.get().await()
            val member = CompanyMember(
                userId = uid,
                companyId = entry.companyId,
                directoryKey = directoryKey,
                passwordHash = entry.passwordHash,
                loginId = entry.loginId,
                displayName = entry.displayName,
                accountType = entry.accountType,
                staffId = entry.staffId,
                role = entry.role,
                allowedModules = sanitizedModules,
                active = true
            )
            if (memberSnap.exists()) {
                memberRef.update(member.toRefreshMap()).await()
            } else {
                memberRef.set(member.toCreateMap()).await()
            }

            val companySnap = runCatching {
                db.collection("companies").document(entry.companyId).get().await()
            }.getOrNull()
            val companyProfile = companySnap?.toObject(CompanyProfile::class.java)

            if (migrateExistingData) {
                migrateLegacyDataToCompany(uid, entry.companyId)
            }

            saveUserSessionPointer(uid, entry.companyId, directoryKey)

            Result.success(
                ActiveCompanySession(
                    uid = uid,
                    companyId = entry.companyId,
                    companyName = companyProfile?.name?.ifBlank { entry.companyName } ?: entry.companyName,
                    branchLocation = companyProfile?.branchLocation?.ifBlank { "Maharashtra" } ?: "Maharashtra",
                    loginId = entry.loginId,
                    directoryKey = directoryKey,
                    accountType = entry.accountType,
                    staffId = entry.staffId,
                    displayName = entry.displayName,
                    role = entry.role,
                    allowedModules = sanitizedModules,
                    active = true,
                    verifiedPasswordHash = entry.passwordHash
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "company_directory")
            Result.failure(e)
        }
    }

    private suspend fun saveUserSessionPointer(
        uid: String,
        companyId: String,
        directoryKey: String
    ) {
        if (uid.isBlank() || companyId.isBlank() || directoryKey.isBlank()) return
        runCatching {
            db.collection("user_sessions").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "companyId" to companyId,
                    "directoryKey" to directoryKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun clearUserSessionPointer(uid: String) {
        if (uid.isBlank() || auth.currentUser == null) return
        runCatching {
            db.collection("user_sessions").document(uid).delete().await()
        }
    }

    /**
     * Automatically restores the user's existing company session from Firestore after a new APK
     * install or app data reset so they never have to re-register an existing company.
     */
    suspend fun restoreExistingSessionFromCloud(uid: String): ActiveCompanySession? {
        if (uid.isBlank() || auth.currentUser?.uid != uid) return null
        return runCatching {
            val pointerSnap = runCatching {
                db.collection("user_sessions").document(uid).get().await()
            }.getOrNull()

            var companyId = pointerSnap?.getString("companyId").orEmpty()
            var directoryKey = pointerSnap?.getString("directoryKey").orEmpty()

            if (companyId.isBlank() || directoryKey.isBlank()) {
                val ownedComp = db.collection("companies")
                    .whereEqualTo("ownerUid", uid)
                    .get()
                    .await()
                    .toObjects(CompanyProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .firstOrNull { !it.deleted && it.loginId.isNotBlank() }

                if (ownedComp != null) {
                    companyId = ownedComp.companyId.ifBlank { ownedComp.id }
                    val scopedKey = CompanyCrypto.directoryKeyForCompanyLoginId(companyId, ownedComp.loginId)
                    val scopedExists = runCatching {
                        db.collection("company_directory").document(scopedKey).get().await().exists()
                    }.getOrDefault(false)
                    directoryKey = if (scopedExists) scopedKey else CompanyCrypto.directoryKeyForLoginId(ownedComp.loginId)
                }
            }

            if (companyId.isBlank() || directoryKey.isBlank()) return@runCatching null

            val dirSnap = db.collection("company_directory").document(directoryKey).get().await()
            val entry = dirSnap.toObject(
                CompanyDirectoryEntry::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return@runCatching null

            if (!entry.active) return@runCatching null

            val sanitizedModules = AppModulePermission.sanitizeList(entry.allowedModules)
            val memberRef = db.collection("companies").document(companyId)
                .collection("members").document(uid)
            val memberSnap = memberRef.get().await()
            val member = CompanyMember(
                userId = uid,
                companyId = companyId,
                directoryKey = directoryKey,
                passwordHash = entry.passwordHash,
                loginId = entry.loginId,
                displayName = entry.displayName,
                accountType = entry.accountType,
                staffId = entry.staffId,
                role = entry.role,
                allowedModules = sanitizedModules,
                active = true
            )
            if (memberSnap.exists()) {
                memberRef.update(member.toRefreshMap()).await()
            } else {
                memberRef.set(member.toCreateMap()).await()
            }

            val compSnap = runCatching {
                db.collection("companies").document(companyId).get().await()
            }.getOrNull()
            val comp = compSnap?.toObject(CompanyProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            saveUserSessionPointer(uid, companyId, directoryKey)

            ActiveCompanySession(
                uid = uid,
                companyId = companyId,
                companyName = comp?.name?.ifBlank { entry.companyName } ?: entry.companyName,
                branchLocation = comp?.branchLocation?.ifBlank { "Maharashtra" } ?: "Maharashtra",
                loginId = entry.loginId,
                directoryKey = directoryKey,
                accountType = entry.accountType,
                staffId = entry.staffId,
                displayName = entry.displayName,
                role = entry.role,
                allowedModules = sanitizedModules,
                active = true,
                isMonitorOnly = false,
                verifiedPasswordHash = entry.passwordHash
            )
        }.getOrNull()
    }

    fun isMasterAdminUser(): Boolean =
        auth.currentUser?.email == EcosystemRepository.ADMIN_EMAIL

    fun observeAllCompaniesForMasterAdmin(): Flow<List<CompanyProfile>> = flow {
        if (!isMasterAdminUser()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("companies")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CompanyProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { !it.deleted }
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun openCompanyForMasterAdminMonitor(
        uid: String,
        company: CompanyProfile
    ): Result<ActiveCompanySession> {
        val targetCompanyId = company.companyId.ifBlank { company.id }
        if (targetCompanyId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid company ID"))
        }
        return try {
            val memberSnap = runCatching {
                db.collection("companies").document(targetCompanyId)
                    .collection("members").document(uid).get().await()
            }.getOrNull()

            if (memberSnap != null && memberSnap.exists()) {
                val m = memberSnap.toObject(CompanyMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (m != null && m.active) {
                    saveUserSessionPointer(uid, targetCompanyId, m.directoryKey)
                    return Result.success(
                        ActiveCompanySession(
                            uid = uid,
                            companyId = targetCompanyId,
                            companyName = company.name,
                            branchLocation = company.branchLocation,
                            loginId = m.loginId,
                            directoryKey = m.directoryKey,
                            accountType = m.accountType,
                            staffId = m.staffId,
                            displayName = m.displayName,
                            role = m.role,
                            allowedModules = AppModulePermission.sanitizeList(m.allowedModules),
                            active = true,
                            isMonitorOnly = false
                        )
                    )
                }
            }

            if (company.ownerUid == uid && company.loginId.isNotBlank()) {
                val scopedKey = CompanyCrypto.directoryKeyForCompanyLoginId(targetCompanyId, company.loginId)
                val scopedSnap = db.collection("company_directory").document(scopedKey).get().await()
                val (directoryKey, dirSnap) = if (scopedSnap.exists()) {
                    scopedKey to scopedSnap
                } else {
                    val legacyKey = CompanyCrypto.directoryKeyForLoginId(company.loginId)
                    legacyKey to db.collection("company_directory").document(legacyKey).get().await()
                }
                val entry = dirSnap.toObject(CompanyDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (entry != null && entry.active) {
                    val member = CompanyMember(
                        userId = uid,
                        companyId = targetCompanyId,
                        directoryKey = directoryKey,
                        passwordHash = entry.passwordHash,
                        loginId = entry.loginId,
                        displayName = entry.displayName,
                        accountType = entry.accountType,
                        staffId = entry.staffId,
                        role = entry.role,
                        allowedModules = AppModulePermission.sanitizeList(entry.allowedModules),
                        active = true
                    )
                    db.collection("companies").document(targetCompanyId)
                        .collection("members").document(uid)
                        .set(member.toCreateMap()).await()
                    saveUserSessionPointer(uid, targetCompanyId, directoryKey)
                    return Result.success(
                        ActiveCompanySession(
                            uid = uid,
                            companyId = targetCompanyId,
                            companyName = company.name,
                            branchLocation = company.branchLocation,
                            loginId = entry.loginId,
                            directoryKey = directoryKey,
                            accountType = entry.accountType,
                            staffId = entry.staffId,
                            displayName = entry.displayName,
                            role = entry.role,
                            allowedModules = AppModulePermission.sanitizeList(entry.allowedModules),
                            active = true,
                            isMonitorOnly = false,
                            verifiedPasswordHash = entry.passwordHash
                        )
                    )
                }
            }

            if (!isMasterAdminUser()) {
                return Result.failure(IllegalStateException("Master Admin permission required"))
            }

            Result.success(
                ActiveCompanySession(
                    uid = uid,
                    companyId = targetCompanyId,
                    companyName = company.name,
                    branchLocation = company.branchLocation,
                    loginId = company.loginId,
                    directoryKey = "",
                    accountType = "COMPANY_ADMIN",
                    staffId = "master_monitor",
                    displayName = auth.currentUser?.displayName?.ifBlank { "Master Admin" } ?: "Master Admin",
                    role = UserRole.SUPER_ADMIN.name,
                    allowedModules = AppModulePermission.ALL_KEYS,
                    active = true,
                    isMonitorOnly = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refreshSessionFromCloud(session: ActiveCompanySession): Result<ActiveCompanySession> {
        if (auth.currentUser == null) return Result.success(session)
        if (session.isMonitorOnly || session.directoryKey.isBlank()) return Result.success(session)
        return try {
            val uid = requireUserId()
            if (uid != session.uid) return Result.failure(IllegalStateException("UID mismatch"))
            val dirSnap = db.collection("company_directory").document(session.directoryKey).get().await()
            val dir = dirSnap.toObject(CompanyDirectoryEntry::class.java)
                ?: return Result.success(session)
            val passwordChanged = session.verifiedPasswordHash.isNotBlank() &&
                dir.passwordHash != session.verifiedPasswordHash
            if (!dir.active || passwordChanged) {
                return Result.success(session.copy(active = false))
            }
            val compSnap = db.collection("companies").document(session.companyId).get().await()
            val comp = compSnap.toObject(CompanyProfile::class.java)
            val sanitizedModules = AppModulePermission.sanitizeList(dir.allowedModules)

            val refreshed = session.copy(
                companyName = comp?.name?.ifBlank { dir.companyName } ?: dir.companyName,
                branchLocation = comp?.branchLocation?.ifBlank { session.branchLocation } ?: session.branchLocation,
                loginId = dir.loginId.ifBlank { session.loginId },
                displayName = dir.displayName.ifBlank { session.displayName },
                role = dir.role.ifBlank { session.role },
                allowedModules = sanitizedModules,
                active = dir.active,
                verifiedPasswordHash = dir.passwordHash
            )
            if (refreshed.role != session.role ||
                refreshed.allowedModules != session.allowedModules ||
                refreshed.displayName != session.displayName
            ) {
                val member = CompanyMember(
                    userId = uid,
                    companyId = session.companyId,
                    directoryKey = session.directoryKey,
                    passwordHash = dir.passwordHash,
                    loginId = refreshed.loginId,
                    displayName = refreshed.displayName,
                    accountType = dir.accountType.ifBlank { session.accountType },
                    staffId = dir.staffId.ifBlank { session.staffId },
                    role = refreshed.role,
                    allowedModules = sanitizedModules,
                    active = true
                )
                runCatching {
                    db.collection("companies").document(session.companyId)
                        .collection("members").document(uid)
                        .update(member.toRefreshMap()).await()
                }
            }
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeDirectorySession(session: ActiveCompanySession): Flow<ActiveCompanySession?> = flow {
        if (auth.currentUser == null || session.isMonitorOnly || session.directoryKey.isBlank()) {
            return@flow
        }
        val path = "company_directory/${session.directoryKey}"
        emitAll(
            db.collection("company_directory").document(session.directoryKey)
                .snapshots()
                .map { dirSnap ->
                    if (!dirSnap.exists()) return@map null
                    val dir = dirSnap.toObject(
                        CompanyDirectoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: return@map null
                    val passwordChanged = session.verifiedPasswordHash.isNotBlank() &&
                        dir.passwordHash != session.verifiedPasswordHash
                    if (!dir.active || passwordChanged) {
                        return@map session.copy(active = false)
                    }
                    val sanitizedModules = AppModulePermission.sanitizeList(dir.allowedModules)
                    val updated = session.copy(
                        companyName = dir.companyName.ifBlank { session.companyName },
                        loginId = dir.loginId.ifBlank { session.loginId },
                        displayName = dir.displayName.ifBlank { session.displayName },
                        role = dir.role.ifBlank { session.role },
                        allowedModules = sanitizedModules,
                        active = dir.active,
                        verifiedPasswordHash = dir.passwordHash
                    )
                    val member = CompanyMember(
                        userId = session.uid,
                        companyId = session.companyId,
                        directoryKey = session.directoryKey,
                        passwordHash = dir.passwordHash,
                        loginId = updated.loginId,
                        displayName = updated.displayName,
                        accountType = dir.accountType.ifBlank { session.accountType },
                        staffId = dir.staffId.ifBlank { session.staffId },
                        role = updated.role,
                        allowedModules = sanitizedModules,
                        active = true
                    )
                    runCatching {
                        db.collection("companies").document(session.companyId)
                            .collection("members").document(session.uid)
                            .update(member.toRefreshMap()).await()
                    }
                    updated
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val ex = fsErr ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == session.uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                }
        )
    }

    suspend fun createStaffUser(
        companyId: String,
        companyName: String,
        displayName: String,
        loginId: String,
        password: String,
        role: UserRole,
        allowedModules: List<String>
    ): Result<CompanyStaffAccount> {
        val cleanName = displayName.trim().take(80)
        val normalizedLogin = CompanyCrypto.normalizeLoginId(loginId).take(50)
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("युजरचे नाव आवश्यक आहे."))
        }
        if (normalizedLogin.length < 3) {
            return Result.failure(IllegalArgumentException("Login ID किमान 3 अक्षरांचा असावा."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password किमान 6 अक्षरांचा असावा."))
        }

        return try {
            val uid = requireUserId()
            val directoryKey = CompanyCrypto.directoryKeyForCompanyLoginId(companyId, normalizedLogin)
            val aliasKey = CompanyCrypto.aliasKeyForLoginId(normalizedLogin)

            val existingScoped = db.collection("company_directory").document(directoryKey).get().await()
            val existingAlias = runCatching {
                db.collection("login_aliases").document(aliasKey)
                    .collection("entries").document(companyId).get().await()
            }.getOrNull()
            val existingLegacy = runCatching {
                db.collection("company_directory").document(aliasKey).get().await()
            }.getOrNull()

            val scopedActive = existingScoped.exists() && (existingScoped.getBoolean("active") == true)
            val aliasActive = existingAlias?.exists() == true && (existingAlias.getBoolean("active") == true)
            val legacySameCompanyActive = existingLegacy?.exists() == true &&
                existingLegacy.getString("companyId") == companyId &&
                (existingLegacy.getBoolean("active") == true)

            if (scopedActive || aliasActive || legacySameCompanyActive) {
                return Result.failure(IllegalStateException("हा Login ID या कंपनीमध्ये आधीच वापरात आहे."))
            }

            val staffId = "staff_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val safeRole = if (role == UserRole.SUPER_ADMIN) UserRole.AGRI_MANAGER else role
            val cleanModules = AppModulePermission.sanitizeList(allowedModules)
            val salt = CompanyCrypto.generateSaltBase64()
            val hash = CompanyCrypto.hashPassword(password, salt)

            val docRef = db.collection("company_directory").document(directoryKey)
            if (existingScoped.exists()) {
                docRef.update(
                    mapOf(
                        "companyName" to companyName.trim().take(100).ifBlank { "PS Durva Kavach" },
                        "staffId" to staffId,
                        "displayName" to cleanName,
                        "role" to safeRole.name,
                        "allowedModules" to cleanModules,
                        "passwordSalt" to salt,
                        "passwordHash" to hash,
                        "active" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val dirEntry = CompanyDirectoryEntry(
                    companyId = companyId,
                    companyName = companyName,
                    loginId = normalizedLogin,
                    accountType = "STAFF",
                    staffId = staffId,
                    displayName = cleanName,
                    role = safeRole.name,
                    allowedModules = cleanModules,
                    passwordSalt = salt,
                    passwordHash = hash,
                    active = true,
                    createdByUid = uid
                )
                docRef.set(dirEntry.toCreateMap()).await()
            }

            writeLoginAliasEntry(
                normalizedLoginId = normalizedLogin,
                companyId = companyId,
                companyName = companyName,
                directoryKey = directoryKey,
                staffId = staffId,
                active = true
            )

            val staffAccount = CompanyStaffAccount(
                staffId = staffId,
                companyId = companyId,
                loginId = normalizedLogin,
                directoryKey = directoryKey,
                displayName = cleanName,
                role = safeRole.name,
                allowedModules = cleanModules,
                active = true,
                createdByUid = uid
            )
            db.collection("companies").document(companyId)
                .collection("staff_accounts").document(staffId)
                .set(staffAccount.toCreateMap()).await()

            Result.success(staffAccount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "companies/$companyId/staff_accounts")
            Result.failure(e)
        }
    }

    suspend fun updateStaffPermissions(
        companyId: String,
        staff: CompanyStaffAccount,
        active: Boolean,
        role: UserRole,
        allowedModules: List<String>
    ): Result<Unit> {
        return try {
            requireUserId()
            val safeRole = if (role == UserRole.SUPER_ADMIN) UserRole.AGRI_MANAGER else role
            val cleanModules = AppModulePermission.sanitizeList(allowedModules)
            db.collection("company_directory").document(staff.directoryKey)
                .update(
                    mapOf(
                        "active" to active,
                        "role" to safeRole.name,
                        "allowedModules" to cleanModules,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            if (staff.loginId.isNotBlank()) {
                val aliasKey = CompanyCrypto.aliasKeyForLoginId(staff.loginId)
                val aliasRef = db.collection("login_aliases").document(aliasKey)
                    .collection("entries").document(companyId)
                runCatching {
                    if (aliasRef.get().await().exists()) {
                        aliasRef.update(
                            mapOf(
                                "active" to active,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            db.collection("companies").document(companyId)
                .collection("staff_accounts").document(staff.staffId)
                .update(
                    mapOf(
                        "active" to active,
                        "role" to safeRole.name,
                        "allowedModules" to cleanModules,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "companies/$companyId/staff_accounts/${staff.staffId}")
            Result.failure(e)
        }
    }

    suspend fun isFarmerMobileAvailableInCompany(
        companyId: String,
        mobileNumber: String,
        excludeFarmerId: String? = null
    ): Boolean {
        val normalizedMobile = CompanyCrypto.normalizeFarmerMobileLoginId(mobileNumber).take(50)
        if (companyId.isBlank() || normalizedMobile.length < 6 || auth.currentUser == null) return true
        val safeStaffId = excludeFarmerId?.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")?.take(120)

        val aliasKey = CompanyCrypto.aliasKeyForLoginId(normalizedMobile)
        val scopedKey = CompanyCrypto.directoryKeyForCompanyLoginId(companyId, normalizedMobile)

        val aliasSnap = runCatching {
            db.collection("login_aliases").document(aliasKey)
                .collection("entries").document(companyId).get().await()
        }.getOrNull()
        if (aliasSnap != null && aliasSnap.exists() && aliasSnap.getBoolean("active") == true) {
            val ownerStaff = aliasSnap.getString("staffId").orEmpty()
            if (safeStaffId.isNullOrBlank() || ownerStaff != safeStaffId) return false
        }

        val scopedSnap = runCatching {
            db.collection("company_directory").document(scopedKey).get().await()
        }.getOrNull()
        if (scopedSnap != null && scopedSnap.exists() && scopedSnap.getBoolean("active") == true) {
            val ownerStaff = scopedSnap.getString("staffId").orEmpty()
            if (safeStaffId.isNullOrBlank() || ownerStaff != safeStaffId) return false
        }

        val legacySnap = runCatching {
            db.collection("company_directory").document(aliasKey).get().await()
        }.getOrNull()
        if (legacySnap != null && legacySnap.exists() &&
            legacySnap.getString("companyId") == companyId &&
            legacySnap.getBoolean("active") == true
        ) {
            val ownerStaff = legacySnap.getString("staffId").orEmpty()
            if (safeStaffId.isNullOrBlank() || ownerStaff != safeStaffId) return false
        }

        return true
    }

    private suspend fun deactivateSpecificLoginSlot(
        companyId: String,
        rawLoginId: String,
        expectedStaffId: String
    ) {
        val norm = CompanyCrypto.normalizeFarmerMobileLoginId(rawLoginId).take(50)
        if (norm.length < 6 || companyId.isBlank()) return
        val aliasKey = CompanyCrypto.aliasKeyForLoginId(norm)
        val scopedKey = CompanyCrypto.directoryKeyForCompanyLoginId(companyId, norm)

        listOf(scopedKey, aliasKey).distinct().forEach { dirKey ->
            runCatching {
                val docRef = db.collection("company_directory").document(dirKey)
                val snap = docRef.get().await()
                if (snap.exists() &&
                    snap.getString("companyId") == companyId &&
                    snap.getString("accountType") == "STAFF" &&
                    snap.getString("staffId") == expectedStaffId &&
                    snap.getBoolean("active") == true
                ) {
                    docRef.update(
                        mapOf(
                            "active" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }

        runCatching {
            val aliasRef = db.collection("login_aliases").document(aliasKey)
                .collection("entries").document(companyId)
            val snap = aliasRef.get().await()
            if (snap.exists() &&
                snap.getString("staffId") == expectedStaffId &&
                snap.getBoolean("active") == true
            ) {
                aliasRef.update(
                    mapOf(
                        "active" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    /**
     * Provisions or updates a company-scoped Farmer Portal login entry in `company_directory`
     * + `login_aliases` using only salted PBKDF2 hashes (never plaintext passwords).
     */
    suspend fun syncFarmerLoginDirectoryEntry(
        companyId: String,
        companyName: String,
        farmerId: String,
        farmerName: String,
        previousMobileNumber: String = "",
        mobileNumber: String,
        preHashedSalt: String = "",
        preHashedHash: String = "",
        preserveExistingPasswordIfPresent: Boolean = true,
        rawPasswordIfKnown: String = "",
        allowedModules: List<String> = listOf(AppModulePermission.SCHEDULE.key)
    ): Result<FarmerCredentialSyncResult> {
        if (companyId.isBlank() || farmerId.isBlank()) {
            return Result.success(FarmerCredentialSyncResult())
        }
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Google authentication required first."))

        return try {
            val safeStaffId = farmerId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            val prevNorm = CompanyCrypto.normalizeFarmerMobileLoginId(previousMobileNumber).take(50)
            val newNorm = CompanyCrypto.normalizeFarmerMobileLoginId(mobileNumber).take(50)

            // If Admin changed mobile number or cleared it, deactivate old mobile login slot immediately
            if (prevNorm.length >= 6 && prevNorm != newNorm) {
                deactivateSpecificLoginSlot(companyId, prevNorm, safeStaffId)
            }

            if (newNorm.length < 6) {
                return Result.success(FarmerCredentialSyncResult())
            }

            val scopedKey = CompanyCrypto.directoryKeyForCompanyLoginId(companyId, newNorm)
            val aliasKey = CompanyCrypto.aliasKeyForLoginId(newNorm)
            val scopedRef = db.collection("company_directory").document(scopedKey)
            val legacyRef = db.collection("company_directory").document(aliasKey)

            val existingScoped = scopedRef.get().await()
            val existingLegacy = if (scopedKey != aliasKey) {
                runCatching { legacyRef.get().await() }.getOrNull()
            } else {
                null
            }

            val safeDisplayName = farmerName.trim().ifBlank { "Farmer $newNorm" }.take(80)
            val safeCompanyName = companyName.trim().ifBlank { "PS Durva Kavach" }.take(100)
            val safeModules = AppModulePermission.sanitizeList(allowedModules)

            var generatedPwd: String? = null
            val existingSaltFromCloud = when {
                existingScoped.exists() -> existingScoped.getString("passwordSalt").orEmpty()
                existingLegacy?.exists() == true &&
                    existingLegacy.getString("companyId") == companyId &&
                    existingLegacy.getString("staffId") == safeStaffId ->
                    existingLegacy.getString("passwordSalt").orEmpty()
                else -> ""
            }
            val existingHashFromCloud = when {
                existingScoped.exists() -> existingScoped.getString("passwordHash").orEmpty()
                existingLegacy?.exists() == true &&
                    existingLegacy.getString("companyId") == companyId &&
                    existingLegacy.getString("staffId") == safeStaffId ->
                    existingLegacy.getString("passwordHash").orEmpty()
                else -> ""
            }

            val (salt, hash) = when {
                preHashedSalt.isNotBlank() && preHashedHash.isNotBlank() ->
                    preHashedSalt to preHashedHash
                rawPasswordIfKnown.trim().length >= 6 -> {
                    val s = CompanyCrypto.generateSaltBase64()
                    s to CompanyCrypto.hashPassword(rawPasswordIfKnown.trim(), s)
                }
                preserveExistingPasswordIfPresent &&
                    existingSaltFromCloud.length >= 12 &&
                    existingHashFromCloud.length >= 32 ->
                    existingSaltFromCloud to existingHashFromCloud
                else -> {
                    val pwd = CompanyCrypto.generateUniqueUserPassword()
                    generatedPwd = pwd
                    val s = CompanyCrypto.generateSaltBase64()
                    s to CompanyCrypto.hashPassword(pwd, s)
                }
            }

            if (!existingScoped.exists()) {
                val entry = CompanyDirectoryEntry(
                    companyId = companyId,
                    companyName = safeCompanyName,
                    loginId = newNorm,
                    accountType = "STAFF",
                    staffId = safeStaffId,
                    displayName = safeDisplayName,
                    role = UserRole.CLIENT.name,
                    allowedModules = safeModules,
                    passwordSalt = salt,
                    passwordHash = hash,
                    active = true,
                    createdByUid = uid
                )
                scopedRef.set(entry.toCreateMap()).await()
            } else {
                val existingCompanyId = existingScoped.getString("companyId").orEmpty()
                val existingStaffId = existingScoped.getString("staffId").orEmpty()
                val existingAccountType = existingScoped.getString("accountType").orEmpty()
                val existingActive = existingScoped.getBoolean("active") ?: true

                if (existingCompanyId != companyId || existingAccountType != "STAFF") {
                    return Result.failure(IllegalStateException("हा मोबाईल नंबर ($newNorm) आधीच वापरात आहे."))
                }
                if (existingActive && existingStaffId != safeStaffId) {
                    return Result.failure(IllegalStateException("हा मोबाईल नंबर ($newNorm) आधीच दुसऱ्या शेतकऱ्यासाठी नोंदलेला आहे."))
                }

                scopedRef.update(
                    mapOf(
                        "companyName" to safeCompanyName,
                        "staffId" to safeStaffId,
                        "displayName" to safeDisplayName,
                        "role" to UserRole.CLIENT.name,
                        "allowedModules" to safeModules,
                        "passwordSalt" to salt,
                        "passwordHash" to hash,
                        "active" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Retire unscoped legacy doc if we migrated this farmer to a company-scoped doc
            if (existingLegacy != null &&
                existingLegacy.exists() &&
                existingLegacy.getString("companyId") == companyId &&
                existingLegacy.getString("staffId") == safeStaffId &&
                (existingLegacy.getBoolean("active") == true)
            ) {
                runCatching {
                    legacyRef.update(
                        mapOf(
                            "active" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            writeLoginAliasEntry(
                normalizedLoginId = newNorm,
                companyId = companyId,
                companyName = safeCompanyName,
                directoryKey = scopedKey,
                staffId = safeStaffId,
                active = true
            )

            Result.success(FarmerCredentialSyncResult(generatedPassword = generatedPwd))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deactivateFarmerLoginEntry(
        companyId: String,
        farmerId: String,
        mobileNumber: String
    ): Result<Unit> {
        if (companyId.isBlank() || farmerId.isBlank()) return Result.success(Unit)
        if (auth.currentUser == null) return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            val safeStaffId = farmerId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            deactivateSpecificLoginSlot(companyId, mobileNumber, safeStaffId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun processPendingCredentialSyncs(
        context: Context,
        companyId: String,
        companyName: String
    ): Int {
        if (auth.currentUser == null || companyId.isBlank()) return 0
        val queue = PendingCredentialSyncStore.loadQueue(context, companyId)
        if (queue.isEmpty()) return 0
        var processed = 0
        for (item in queue) {
            val res = if (!item.active) {
                deactivateFarmerLoginEntry(
                    companyId = companyId,
                    farmerId = item.farmerId,
                    mobileNumber = item.newLoginId.ifBlank { item.previousLoginId }
                ).map { FarmerCredentialSyncResult() }
            } else {
                syncFarmerLoginDirectoryEntry(
                    companyId = companyId,
                    companyName = companyName.ifBlank { item.companyName },
                    farmerId = item.farmerId,
                    farmerName = item.displayName,
                    previousMobileNumber = item.previousLoginId,
                    mobileNumber = item.newLoginId,
                    preHashedSalt = item.passwordSalt,
                    preHashedHash = item.passwordHash,
                    preserveExistingPasswordIfPresent = item.preserveExistingPasswordIfPresent,
                    allowedModules = item.allowedModules
                )
            }
            if (res.isSuccess || res.exceptionOrNull() is IllegalStateException) {
                PendingCredentialSyncStore.remove(context, companyId, item.farmerId)
                processed++
            }
        }
        return processed
    }

    /**
     * Migrates any legacy local farmers that still carry a pre-existing plaintext `portalPin`
     * into PBKDF2-hashed `company_directory` + `login_aliases` entries and reports synced IDs
     * so the ViewModel can scrub legacy `portalPin` from SQLite immediately.
     */
    suspend fun syncMissingFarmerLoginEntries(
        companyId: String,
        companyName: String,
        farmers: List<CachedFarmerEntity>
    ): Set<String> {
        if (auth.currentUser == null || companyId.isBlank() || farmers.isEmpty()) return emptySet()

        val verifiedFarmerIds = HashSet<String>()
        val seenMobiles = HashSet<String>()
        val safeCompanyName = companyName.trim().ifBlank { "PS Durva Kavach" }.take(100)

        for (farmer in farmers) {
            if (farmer.isDeleted || farmer.id.isBlank()) continue
            val normalizedMobile = CompanyCrypto.normalizeFarmerMobileLoginId(farmer.mobileNumber).take(50)
            val cleanPassword = farmer.portalPin.trim()
            if (normalizedMobile.length < 6 || cleanPassword.length < 6) continue
            if (!seenMobiles.add(normalizedMobile)) {
                verifiedFarmerIds.add(farmer.id)
                continue
            }

            val res = syncFarmerLoginDirectoryEntry(
                companyId = companyId,
                companyName = safeCompanyName,
                farmerId = farmer.id,
                farmerName = farmer.fullName,
                mobileNumber = normalizedMobile,
                rawPasswordIfKnown = cleanPassword,
                preserveExistingPasswordIfPresent = true
            )
            if (res.isSuccess || res.exceptionOrNull() is IllegalStateException) {
                verifiedFarmerIds.add(farmer.id)
            }
        }
        return verifiedFarmerIds
    }

    suspend fun loginFarmerWithMobile(
        mobileNumber: String,
        password: String,
        preferredCompanyId: String? = null
    ): Result<ActiveCompanySession> {
        val normalizedMobile = CompanyCrypto.normalizeFarmerMobileLoginId(mobileNumber).take(50)
        val cleanPassword = password.trim()
        if (normalizedMobile.length < 6) {
            return Result.failure(IllegalArgumentException("कृपया वैध 10 अंकी शेतकरी मोबाईल नंबर टाका."))
        }
        if (cleanPassword.isBlank()) {
            return Result.failure(IllegalArgumentException("कृपया पासवर्ड / PIN टाका."))
        }
        return loginToCompanyProfile(
            loginId = normalizedMobile,
            password = cleanPassword,
            migrateExistingData = false,
            preferredCompanyId = preferredCompanyId
        )
    }

    fun observeStaffAccounts(companyId: String): Flow<List<CompanyStaffAccount>> = flow {
        require(companyId.isNotBlank())
        if (auth.currentUser == null) {
            emit(emptyList())
            return@flow
        }
        val path = "companies/$companyId/staff_accounts"
        emitAll(
            db.collection("companies").document(companyId).collection("staff_accounts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CompanyStaffAccount::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    /**
     * Safely migrates any unlinked local Room records or legacy /users/{uid}/... cloud records
     * into /companies/{companyId}/... without deleting or overwriting existing cloud docs.
     */
    suspend fun migrateLegacyDataToCompany(uid: String, companyId: String): Int {
        var migrated = 0

        // 1. Migrate unlinked local Room businesses (tag with companyId & upload if absent)
        val unlinkedBusinesses = localDb.businessDao().getUnlinkedBusinesses()
        val remoteBusinesses = runCatching {
            db.collection("companies").document(companyId).collection("businesses").get().await()
                .toObjects(BusinessUnit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }.getOrDefault(emptyList())
        val existingVerticals = remoteBusinesses.map { it.verticalId }.toSet()

        for (biz in unlinkedBusinesses) {
            if (biz.id.startsWith("local_default_biz_") && biz.verticalId in existingVerticals) {
                continue
            }
            val targetId = when {
                biz.id.startsWith("local_default_") -> biz.id.replaceFirst("local_default_", "${companyId}_").take(100)
                biz.id.startsWith("biz_") && !biz.id.contains(companyId) -> "${companyId}_${biz.id}".take(100)
                else -> biz.id
            }
            val tagged = biz.copy(id = targetId, companyId = companyId, userId = uid, syncStatus = "PENDING_CREATE")
            localDb.businessDao().upsert(tagged)
            runCatching {
                val docRef = db.collection("companies").document(companyId).collection("businesses").document(targetId)
                if (!docRef.get().await().exists()) {
                    val model = BusinessUnit(
                        id = targetId,
                        companyId = companyId,
                        userId = uid,
                        verticalId = tagged.verticalId,
                        name = tagged.name,
                        sector = tagged.sector,
                        branchLocation = tagged.branchLocation,
                        description = tagged.description,
                        deleted = tagged.isDeleted
                    )
                    docRef.set(model.toCreateMap()).await()
                }
                localDb.businessDao().upsert(tagged.copy(syncStatus = "SYNCED"))
                migrated++
            }
        }

        // 2. Migrate unlinked local farmers (never upload or retain plaintext portalPin)
        val unlinkedFarmers = localDb.farmerDao().getUnlinkedFarmers()
        for (farmer in unlinkedFarmers) {
            val tagged = farmer.copy(companyId = companyId, userId = uid, portalPin = "", syncStatus = "PENDING_CREATE")
            localDb.farmerDao().upsert(tagged)
            runCatching {
                val docRef = db.collection("companies").document(companyId).collection("farmers").document(tagged.id)
                if (!docRef.get().await().exists()) {
                    val model = FarmerRecord(
                        id = tagged.id,
                        companyId = companyId,
                        userId = uid,
                        verticalId = tagged.verticalId,
                        fullName = tagged.fullName,
                        mobileNumber = tagged.mobileNumber,
                        portalPin = "",
                        photoUri = tagged.photoUri,
                        country = tagged.country,
                        state = tagged.state,
                        district = tagged.district,
                        taluka = tagged.taluka,
                        village = tagged.village,
                        pinCode = tagged.pinCode,
                        latitude = tagged.latitude,
                        longitude = tagged.longitude,
                        dealerName = tagged.dealerName,
                        dealerOwner = tagged.dealerOwner,
                        dealerPhone = tagged.dealerPhone,
                        cropsJson = tagged.cropsJson,
                        deleted = tagged.isDeleted
                    )
                    docRef.set(model.toCreateMap()).await()
                }
                localDb.farmerDao().upsert(tagged.copy(syncStatus = "SYNCED"))
                migrated++
            }
        }

        // 3. Migrate unlinked local schedules
        val unlinkedSchedules = localDb.scheduleDao().getUnlinkedSchedules()
        for (sched in unlinkedSchedules) {
            val tagged = sched.copy(companyId = companyId, userId = uid, syncStatus = "PENDING_CREATE")
            localDb.scheduleDao().upsert(tagged)
            runCatching {
                val docRef = db.collection("companies").document(companyId).collection("schedules").document(tagged.id)
                if (!docRef.get().await().exists()) {
                    val model = ScheduleRecord(
                        id = tagged.id,
                        companyId = companyId,
                        userId = uid,
                        verticalId = tagged.verticalId,
                        farmerId = tagged.farmerId,
                        farmerName = tagged.farmerName,
                        cropName = tagged.cropName,
                        season = tagged.season,
                        scheduleDateIso = tagged.scheduleDateIso,
                        dayNumber = tagged.dayNumber,
                        stepNumber = tagged.stepNumber,
                        method = tagged.method,
                        productsJson = tagged.productsJson,
                        advisoryTip = tagged.advisoryTip,
                        isDone = tagged.isDone,
                        deleted = tagged.isDeleted
                    )
                    docRef.set(model.toCreateMap()).await()
                }
                localDb.scheduleDao().upsert(tagged.copy(syncStatus = "SYNCED"))
                migrated++
            }
        }

        // 4. Migrate unlinked local records (dealers, products, consultants, operations)
        val unlinkedRecords = localDb.recordDao().getUnlinkedRecords()
        for (rec in unlinkedRecords) {
            val tagged = rec.copy(companyId = companyId, userId = uid, syncStatus = "PENDING_CREATE")
            localDb.recordDao().upsert(tagged)
            runCatching {
                val docRef = db.collection("companies").document(companyId).collection("records").document(tagged.id)
                if (!docRef.get().await().exists()) {
                    val model = OperationRecord(
                        id = tagged.id,
                        companyId = companyId,
                        userId = uid,
                        verticalId = tagged.verticalId,
                        recordType = tagged.recordType,
                        title = tagged.title,
                        subtitle = tagged.subtitle,
                        locationName = tagged.locationName,
                        latitude = tagged.latitude,
                        longitude = tagged.longitude,
                        amountInr = tagged.amountInr,
                        quantity = tagged.quantity,
                        status = tagged.status,
                        branchName = tagged.branchName,
                        notes = tagged.notes,
                        deleted = tagged.isDeleted
                    )
                    docRef.set(model.toCreateMap()).await()
                }
                localDb.recordDao().upsert(tagged.copy(syncStatus = "SYNCED"))
                migrated++
            }
        }

        // 5. Pull any legacy cloud records from /users/{uid}/... that are not yet in /companies/{companyId}/...
        runCatching {
            val legacyFarmers = db.collection("users").document(uid).collection("farmers").get().await()
                .toObjects(FarmerRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            for (f in legacyFarmers) {
                val targetRef = db.collection("companies").document(companyId).collection("farmers").document(f.id)
                if (!targetRef.get().await().exists()) {
                    targetRef.set(f.copy(companyId = companyId, userId = uid).toCreateMap()).await()
                    migrated++
                }
            }
        }
        runCatching {
            val legacySchedules = db.collection("users").document(uid).collection("schedules").get().await()
                .toObjects(ScheduleRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            for (s in legacySchedules) {
                val targetRef = db.collection("companies").document(companyId).collection("schedules").document(s.id)
                if (!targetRef.get().await().exists()) {
                    targetRef.set(s.copy(companyId = companyId, userId = uid).toCreateMap()).await()
                    migrated++
                }
            }
        }
        runCatching {
            val legacyRecords = db.collection("users").document(uid).collection("records").get().await()
                .toObjects(OperationRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            for (r in legacyRecords) {
                val targetRef = db.collection("companies").document(companyId).collection("records").document(r.id)
                if (!targetRef.get().await().exists()) {
                    targetRef.set(r.copy(companyId = companyId, userId = uid).toCreateMap()).await()
                    migrated++
                }
            }
        }
        runCatching {
            val legacyBusinesses = db.collection("users").document(uid).collection("businesses").get().await()
                .toObjects(BusinessUnit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            for (b in legacyBusinesses) {
                val targetId = if (b.id.startsWith("biz_") && !b.id.contains(companyId)) {
                    "${companyId}_${b.id}".take(100)
                } else {
                    b.id
                }
                val targetRef = db.collection("companies").document(companyId).collection("businesses").document(targetId)
                if (!targetRef.get().await().exists()) {
                    targetRef.set(b.copy(id = targetId, companyId = companyId, userId = uid).toCreateMap()).await()
                    migrated++
                }
            }
        }

        return migrated
    }
}
