package com.d4viddf.hyperbridge.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import com.d4viddf.hyperbridge.service.capsule.NoticeLevel
import com.d4viddf.hyperbridge.data.db.AppSetting
import com.d4viddf.hyperbridge.data.db.SettingsDao
import com.d4viddf.hyperbridge.data.db.SettingsKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppPreferencesCacheTest {

    private class FakeSettingsDao : SettingsDao {
        val settingsMap = mutableMapOf<String, String>()
        val flow = MutableStateFlow<List<AppSetting>>(emptyList())

        override fun getSettingFlow(key: String): Flow<String?> =
            flow { emit(settingsMap[key]) }

        override suspend fun getSetting(key: String): String? =
            settingsMap[key]

        override suspend fun insert(setting: AppSetting) {
            settingsMap[setting.key] = setting.value
            flow.value = settingsMap.map { AppSetting(it.key, it.value) }
        }

        override suspend fun delete(key: String) {
            settingsMap.remove(key)
            flow.value = settingsMap.map { AppSetting(it.key, it.value) }
        }

        override fun getAllFlow(): Flow<List<AppSetting>> = flow

        override suspend fun getAllSync(): List<AppSetting> =
            settingsMap.map { AppSetting(it.key, it.value) }

        override suspend fun insertAll(settings: List<AppSetting>) {
            settings.forEach { settingsMap[it.key] = it.value }
            flow.value = settingsMap.map { AppSetting(it.key, it.value) }
        }
    }

    private lateinit var fakeDao: FakeSettingsDao
    private lateinit var preferences: AppPreferences

    @Before
    fun setUp() {
        fakeDao = FakeSettingsDao()
        preferences = AppPreferences(
            dao = fakeDao,
            legacyDataStore = null,
            context = null,
            scope = CoroutineScope(Dispatchers.Unconfined)
        )
        preferences.clearCacheForTesting()
    }

    @Test
    fun isAppAllowedSyncEvaluatesInMemoryImmediately() {
        assertFalse(preferences.isAppAllowedSync("com.whatsapp"))

        preferences.putInCacheForTesting(SettingsKeys.ALLOWED_PACKAGES, "com.whatsapp,com.telegram")
        assertTrue(preferences.isAppAllowedSync("com.whatsapp"))
        assertTrue(preferences.isAppAllowedSync("com.telegram"))
        assertFalse(preferences.isAppAllowedSync("com.other.app"))

        preferences.putInCacheForTesting(SettingsKeys.ALLOWED_PACKAGES, "com.telegram")
        assertFalse(preferences.isAppAllowedSync("com.whatsapp"))
        assertTrue(preferences.isAppAllowedSync("com.telegram"))
    }

    @Test
    fun isBlockedTermFastChecksBothAppSpecificAndGlobalTermsCaseInsensitively() {
        preferences.putInCacheForTesting(SettingsKeys.GLOBAL_BLOCKED_TERMS, "promo,discount")
        preferences.putInCacheForTesting("config_com.shopping.app_blocked", "sale,clearance")

        assertTrue(preferences.isBlockedTermFast("com.other.app", "Special Promo!", "Check it out"))
        assertTrue(preferences.isBlockedTermFast("com.other.app", "Special Offer", "Get your DISCOUNT now"))
        assertFalse(preferences.isBlockedTermFast("com.other.app", "Hello", "Normal text"))

        assertTrue(preferences.isBlockedTermFast("com.shopping.app", "Summer SALE", "Items are 50% off"))
        assertTrue(preferences.isBlockedTermFast("com.shopping.app", "Clearance Event", "Everything must go"))
        assertFalse(preferences.isBlockedTermFast("com.other.app", "Summer Sale", "Not blocked for other apps"))
    }

    @Test
    fun isDndModeEnabledAndAutoDetectDndReadFast() {
        assertFalse(preferences.isDndModeEnabledSync())
        assertFalse(preferences.autoDetectDndSync())

        preferences.putInCacheForTesting("dnd_mode_enabled", "true")
        preferences.putInCacheForTesting("auto_detect_dnd", "true")

        assertTrue(preferences.isDndModeEnabledSync())
        assertTrue(preferences.autoDetectDndSync())
    }

    @Test
    fun toggleAppsBulkEnablesAndDisablesCorrectly() = kotlinx.coroutines.runBlocking {
        preferences.toggleApps(listOf("com.app1", "com.app2"), true)
        assertTrue(preferences.isBridgeAllAppsEnabledSync())
        assertTrue(preferences.isAppAllowedSync("com.app1"))
        assertTrue(preferences.isAppAllowedSync("com.app2"))

        // Disabling one app individually clears bridge-all-apps flag
        preferences.toggleApp("com.app1", false)
        assertFalse(preferences.isBridgeAllAppsEnabledSync())
        assertFalse(preferences.isAppAllowedSync("com.app1"))
        assertTrue(preferences.isAppAllowedSync("com.app2"))

        // Bulk disable
        preferences.toggleApps(listOf("com.app2"), false)
        assertFalse(preferences.isBridgeAllAppsEnabledSync())
        assertFalse(preferences.isAppAllowedSync("com.app2"))
    }

    @Test
    fun autoAddNewAppsOptionDefaultsToTrueAndUpdates() = kotlinx.coroutines.runBlocking {
        assertTrue(preferences.isAutoAddNewAppsEnabledSync())

        preferences.setAutoAddNewApps(false)
        assertFalse(preferences.isAutoAddNewAppsEnabledSync())

        preferences.setAutoAddNewApps(true)
        assertTrue(preferences.isAutoAddNewAppsEnabledSync())
    }

    @Test
    fun isAppAllowedSyncOnlyAllowsAppsInAllowedPackagesEvenIfBridgeAllEnabled() = kotlinx.coroutines.runBlocking {
        preferences.setBridgeAllAppsEnabled(true)
        assertTrue(preferences.isBridgeAllAppsEnabledSync())
        assertFalse(preferences.isAppAllowedSync("com.unbridged.phone.service"))

        preferences.toggleApp("com.unbridged.phone.service", true)
        assertTrue(preferences.isAppAllowedSync("com.unbridged.phone.service"))
    }

    @Test
    fun chargingDesignDefaultsAndUpdatesCorrectly() = kotlinx.coroutines.runBlocking {
        val defaultDesign = preferences.getChargingDesignSync()
        assertEquals(com.d4viddf.hyperbridge.models.ChargingLeftDesign.CHARGING_SPEED, defaultDesign.left)
        assertEquals(com.d4viddf.hyperbridge.models.ChargingRightDesign.BATTERY_PERCENTAGE, defaultDesign.right)
        assertTrue(defaultDesign.showExpandedProgressBar)

        preferences.setChargingLeftDesign(com.d4viddf.hyperbridge.models.ChargingLeftDesign.REMAINING_TIME)
        preferences.setChargingRightDesign(com.d4viddf.hyperbridge.models.ChargingRightDesign.PROGRESS_CIRCLE)
        preferences.setChargingExpandedProgressBar(false)

        val updatedDesign = preferences.getChargingDesignSync()
        assertEquals(com.d4viddf.hyperbridge.models.ChargingLeftDesign.REMAINING_TIME, updatedDesign.left)
        assertEquals(com.d4viddf.hyperbridge.models.ChargingRightDesign.PROGRESS_CIRCLE, updatedDesign.right)
        assertFalse(updatedDesign.showExpandedProgressBar)
    }

    @Test
    fun aSettingChangeNeverLeavesTheOthersMissing() = kotlinx.coroutines.runBlocking {
        fakeDao.insert(AppSetting(SettingsKeys.ALLOWED_PACKAGES, "com.whatsapp"))
        val stop = java.util.concurrent.atomic.AtomicBoolean(false)
        val missing = java.util.concurrent.atomic.AtomicInteger()
        val reader = kotlin.concurrent.thread {
            while (!stop.get()) if (!preferences.isAppAllowedSync("com.whatsapp")) missing.incrementAndGet()
        }
        repeat(20_000) { fakeDao.insert(AppSetting("other", it.toString())) }
        stop.set(true)
        reader.join()
        assertEquals(0, missing.get())
    }

    @Test
    fun aDeletedSettingLeavesTheCache() = kotlinx.coroutines.runBlocking {
        fakeDao.insert(AppSetting("dnd_mode_enabled", "true"))
        assertTrue(preferences.isDndModeEnabledSync())
        fakeDao.delete("dnd_mode_enabled")
        assertFalse(preferences.isDndModeEnabledSync())
    }

    @Test
    fun knownAppsAreEnabledOnlyOnce() = kotlinx.coroutines.runBlocking {
        fakeDao.settingsMap[SettingsKeys.ALLOWED_PACKAGES] = "a"
        assertEquals(setOf("b"), preferences.enableKnownAppsOnce(listOf("a", "b")))
        assertEquals("a,b", fakeDao.settingsMap[SettingsKeys.ALLOWED_PACKAGES])
        preferences.toggleApp("b", false)
        assertEquals(emptySet<String>(), preferences.enableKnownAppsOnce(listOf("a", "b")))
        assertEquals("a", fakeDao.settingsMap[SettingsKeys.ALLOWED_PACKAGES])
    }

    @Test
    fun socialAdsAreHiddenUnlessTheUserSaysSo() {
        assertTrue(preferences.hidesSocialAdsSync())
        preferences.putInCacheForTesting(SettingsKeys.HIDE_SOCIAL_ADS, "PLAID")
        assertTrue(preferences.hidesSocialAdsSync())
        preferences.putInCacheForTesting(SettingsKeys.HIDE_SOCIAL_ADS, "false")
        assertFalse(preferences.hidesSocialAdsSync())
    }

    @Test
    fun theOrderOfTheCapsuleMovesOneStepAtATimeAndGoesBack() = kotlinx.coroutines.runBlocking {
        val usual = preferences.noticeOrderFlow.first()
        preferences.moveNoticeLevel(NoticeLevel.MUSIC, -1)
        assertEquals(usual.indexOf(NoticeLevel.MUSIC) - 1, preferences.noticeOrderFlow.first().indexOf(NoticeLevel.MUSIC))
        preferences.moveNoticeLevel(NoticeLevel.WORK, -1)
        assertEquals("nothing goes before the calls", NoticeLevel.CALL, preferences.noticeOrderFlow.first().first())
        preferences.moveNoticeLevel(NoticeLevel.BACKGROUND, 1)
        assertEquals(NoticeLevel.BACKGROUND, preferences.noticeOrderFlow.first().last())
        preferences.resetNoticeOrder()
        assertEquals(usual, preferences.noticeOrderFlow.first())
    }

    @Test
    fun transfersAreShownUntilTheUserTurnsThemOff() = kotlinx.coroutines.runBlocking {
        assertTrue(preferences.showsTransfersSync())
        preferences.setShowTransfers(false)
        assertFalse(preferences.showsTransfersSync())
        assertFalse(preferences.showTransfersFlow.first())
    }

    @Test
    fun theHotspotIsShownInMbpsUntilTheUserChanges() = kotlinx.coroutines.runBlocking {
        assertTrue(preferences.hotspotIslandFlow.first())
        assertTrue(preferences.hotspotMbpsFlow.first())
        preferences.setHotspotIsland(false)
        preferences.setHotspotMbps(false)
        assertFalse(preferences.hotspotIslandFlow.first())
        assertFalse(preferences.hotspotMbpsFlow.first())
    }

    @Test
    fun theDetailsOfChargingAreOffUntilTheUserWantsThem() = kotlinx.coroutines.runBlocking {
        assertFalse(preferences.chargingDesignFlow.first().showDetails)
        preferences.setChargingDetails(true)
        assertTrue(preferences.chargingDesignFlow.first().showDetails)
        assertTrue(preferences.getChargingDesignSync().showDetails)
    }

    @Test
    fun noAppIsFollowedUntilTheUserAllowsIt() = kotlinx.coroutines.runBlocking {
        assertTrue(preferences.getTripAppsSync().isEmpty())
        preferences.setTripApp("sinet.startup.inDriver", true)
        assertTrue("sinet.startup.inDriver" in preferences.getTripAppsSync())
        preferences.setTripApp("sinet.startup.inDriver", false)
        assertTrue(preferences.getTripAppsSync().isEmpty())
    }
}
