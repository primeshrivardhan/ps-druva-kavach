package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CachedFarmerEntity
import com.example.data.local.DurvaDatabase
import com.example.data.repository.EcosystemRepository
import com.example.model.ActiveCompanySession
import com.example.model.AppModulePermission
import com.example.model.CompanySessionStore
import com.example.model.FarmerRecord
import com.example.model.PendingCredentialSyncStore
import com.example.model.PendingFarmerCredentialSync
import com.example.model.UserRole
import com.example.util.CompanyCrypto
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UserLoginSystemRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: DurvaDatabase
    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var repository: EcosystemRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        db = Room.inMemoryDatabaseBuilder(context, DurvaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        firestore = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        auth = FirebaseAuth.getInstance()
        repository = EcosystemRepository(db = firestore, localDb = db, auth = auth)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `crypto generates unique unambiguous passwords and company-scoped keys`() = runTest {
        val generated = (1..20).map { CompanyCrypto.generateUniqueUserPassword() }
        assertTrue(generated.all { it.length == 8 && it.none { ch -> ch in listOf('0', '1', 'I', 'O') } })
        assertTrue(generated.toSet().size > 15)

        val n1 = CompanyCrypto.normalizeFarmerMobileLoginId("+91 98765 43210")
        val n2 = CompanyCrypto.normalizeFarmerMobileLoginId("09876543210")
        val n3 = CompanyCrypto.normalizeFarmerMobileLoginId("9876543210")
        assertEquals("9876543210", n1)
        assertEquals(n1, n2)
        assertEquals(n1, n3)

        val keyCompA = CompanyCrypto.directoryKeyForCompanyLoginId("comp_A", n1)
        val keyCompB = CompanyCrypto.directoryKeyForCompanyLoginId("comp_B", n1)
        assertNotEquals(keyCompA, keyCompB)
        assertEquals(64, keyCompA.length)
        assertEquals(64, keyCompB.length)

        val salt = CompanyCrypto.generateSaltBase64()
        val hash = CompanyCrypto.hashPassword("TESTPASS99", salt)
        assertTrue(CompanyCrypto.verifyPassword("TESTPASS99", salt, hash))
        assertFalse(CompanyCrypto.verifyPassword("WRONGPASS", salt, hash))
    }

    @Test
    fun `farmer persistence strips plaintext portalPin and prevents duplicate mobile within same company`() = runTest {
        val save1 = repository.upsertFarmer(
            companyId = "comp_alpha",
            userId = "uid_1",
            existingId = "farmer_1",
            verticalId = 1L,
            fullName = "Ramesh Patil",
            mobileNumber = "+919876543210",
            portalPin = "SECRET99",
            photoUri = "",
            country = "India",
            state = "Maharashtra",
            district = "Sangli",
            taluka = "Miraj",
            village = "Kupwad",
            pinCode = "416436",
            latitude = 16.85,
            longitude = 74.58,
            dealerName = "",
            dealerOwner = "",
            dealerPhone = "",
            cropsJson = "[]"
        )
        assertTrue(save1.isSuccess)

        val stored = repository.getLocalFarmerById("farmer_1")
        assertNotNull(stored)
        assertEquals("", stored!!.portalPin)

        // Remote maps must also never emit plaintext portalPin
        val record = FarmerRecord(
            id = "farmer_1",
            companyId = "comp_alpha",
            userId = "uid_1",
            fullName = "Ramesh Patil",
            mobileNumber = "9876543210",
            portalPin = "SHOULD_NOT_LEAK"
        )
        assertFalse(record.toCreateMap().containsKey("portalPin"))
        assertEquals("", record.toUpdateMap()["portalPin"])

        // Same mobile (formatted differently) in same company is flagged as duplicate for a new farmer
        val dupForNew = repository.findDuplicateFarmerByMobile(
            companyId = "comp_alpha",
            mobileNumber = "09876543210",
            excludeFarmerId = "farmer_2"
        )
        assertNotNull(dupForNew)
        assertEquals("farmer_1", dupForNew!!.id)

        // Editing the same farmer with their own mobile is allowed
        val selfCheck = repository.findDuplicateFarmerByMobile(
            companyId = "comp_alpha",
            mobileNumber = "9876543210",
            excludeFarmerId = "farmer_1"
        )
        assertNull(selfCheck)

        // Same mobile in a different company (comp_beta) is completely isolated and allowed
        val otherCompanyCheck = repository.findDuplicateFarmerByMobile(
            companyId = "comp_beta",
            mobileNumber = "9876543210",
            excludeFarmerId = "farmer_other_1"
        )
        assertNull(otherCompanyCheck)
    }

    @Test
    fun `legacy farmer plaintext portalPin is scrubbed after directory backfill`() = runTest {
        db.farmerDao().upsert(
            CachedFarmerEntity(
                id = "farmer_legacy",
                companyId = "comp_alpha",
                userId = "uid_1",
                verticalId = 1L,
                fullName = "Legacy Farmer",
                mobileNumber = "9123456789",
                portalPin = "123456",
                photoUri = "",
                country = "India",
                state = "Maharashtra",
                district = "Pune",
                taluka = "Baramati",
                village = "Malegaon",
                pinCode = "413115",
                latitude = 18.15,
                longitude = 74.58,
                dealerName = "",
                dealerOwner = "",
                dealerPhone = "",
                cropsJson = "[]",
                isDeleted = false,
                createdAtEpochMs = 1L,
                updatedAtEpochMs = 1L,
                syncStatus = "SYNCED"
            )
        )
        assertEquals("123456", repository.getLocalFarmerById("farmer_legacy")?.portalPin)
        repository.clearLegacyFarmerPin("farmer_legacy")
        assertEquals("", repository.getLocalFarmerById("farmer_legacy")?.portalPin)
    }

    @Test
    fun `offline credential queue and session store preserve hashes without plaintext secrets`() = runTest {
        val salt = CompanyCrypto.generateSaltBase64()
        val hash = CompanyCrypto.hashPassword("KAVACH77", salt)

        PendingCredentialSyncStore.enqueue(
            context,
            PendingFarmerCredentialSync(
                companyId = "comp_alpha",
                companyName = "PS Durva Kavach",
                farmerId = "farmer_q1",
                displayName = "Suresh",
                previousLoginId = "",
                newLoginId = "9876500001",
                passwordSalt = salt,
                passwordHash = hash,
                preserveExistingPasswordIfPresent = false,
                allowedModules = listOf(AppModulePermission.SCHEDULE.key),
                active = true
            )
        )
        val loaded = PendingCredentialSyncStore.loadQueue(context, "comp_alpha")
        assertEquals(1, loaded.size)
        assertEquals(salt, loaded.first().passwordSalt)
        assertEquals(hash, loaded.first().passwordHash)
        assertEquals("9876500001", loaded.first().newLoginId)

        PendingCredentialSyncStore.remove(context, "comp_alpha", "farmer_q1")
        assertTrue(PendingCredentialSyncStore.loadQueue(context, "comp_alpha").isEmpty())

        val session = ActiveCompanySession(
            uid = "uid_device_2",
            companyId = "comp_alpha",
            companyName = "PS Durva Kavach",
            branchLocation = "Sangli",
            loginId = "9876500001",
            directoryKey = CompanyCrypto.directoryKeyForCompanyLoginId("comp_alpha", "9876500001"),
            accountType = "STAFF",
            staffId = "farmer_q1",
            displayName = "Suresh",
            role = UserRole.CLIENT.name,
            allowedModules = listOf(AppModulePermission.SCHEDULE.key),
            active = true,
            isMonitorOnly = false,
            verifiedPasswordHash = hash
        )
        CompanySessionStore.saveSession(context, session)
        val restored = CompanySessionStore.loadSession(context, "uid_device_2")
        assertEquals(hash, restored?.verifiedPasswordHash)
        assertTrue(restored?.isFarmerPortal == true)
    }
}
