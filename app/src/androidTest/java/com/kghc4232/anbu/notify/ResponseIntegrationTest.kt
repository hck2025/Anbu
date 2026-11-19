package com.kghc4232.anbu.notify

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performClick
import com.kghc4232.anbu.AnbuApplication
import com.kghc4232.anbu.data.db.*
import com.kghc4232.anbu.data.settings.SettingsRepository
import com.kghc4232.anbu.logic.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.ZoneId

class ResponseIntegrationTest {
    @Test fun externalDeepLinkShowsThePersistedResolvedAlertWithoutGraphCrash() {
        val app=ApplicationProvider.getApplicationContext<AnbuApplication>()
        val dao=app.container.database.activityDao()
        runBlocking { app.container.settings.setMonitoringEnabled(false) }
        app.stopService(android.content.Intent(app,com.kghc4232.anbu.collector.CollectorService::class.java))
        val now=System.currentTimeMillis()
        val id=runBlocking { dao.insertAlert(alert(now).copy(resolvedAt=now,resolution=0)) }
        try {
            val open=android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse("anbu://check-in/$id"))
                .setClass(app,com.kghc4232.anbu.MainActivity::class.java)
            ActivityScenario.launch<com.kghc4232.anbu.MainActivity>(open).use {
                compose.onNodeWithText(app.getString(com.kghc4232.anbu.R.string.checkin_confirmed_title)).assertIsDisplayed()
                assertEquals(0,runBlocking { dao.getAlert(id)!!.resolution })
                assertTrue(runBlocking { dao.recipients(id).isEmpty() })
            }
        } finally { app.container.database.openHelper.writableDatabase.execSQL("DELETE FROM alert_log WHERE id = ?",arrayOf(id)) }
    }
    @get:Rule val compose = createEmptyComposeRule()
    private fun alert(at:Long,stage:Int=0)=AlertLog(triggeredAt=at,gapMin=180,thresholdMin=180,thresholdSource=0,
        signalLevel=0,plannedSoundAt=at+90_000,plannedSmsAt=at+180_000,stage=stage,
        resolvedAt=if(stage==2) at+180_000 else null,resolution=if(stage==2) 2 else null)

    @Test fun atomicResolveFeedbackLateAckAndPerAlertRetryCancellation() = runBlocking {
        val context=ApplicationProvider.getApplicationContext<Context>()
        val db=Room.inMemoryDatabaseBuilder(context,AppDatabase::class.java).build()
        val job=SupervisorJob(); val scope=CoroutineScope(job+Dispatchers.IO)
        val file=File.createTempFile("wp11-", ".preferences_pb", context.cacheDir)
        val settings=SettingsRepository(PreferenceDataStoreFactory.create(scope=scope,produceFile={file}))
        try {
            val dao=db.activityDao(); val store=RoomResponseStore(db,settings){ZoneId.of("Asia/Seoul")}
            val id=dao.insertAlert(alert(1_700_000_000_000))
            assertEquals(0,store.apply(id,ResponseSource.BUTTON,1_700_000_010_000)!!.resolution)
            assertNull(store.apply(id,ResponseSource.BUTTON,1_700_000_020_000))
            val adjustment=dao.threshold(dayTypeOf(1_700_000_000_000,ZoneId.of("Asia/Seoul")).ordinal)!!.feedbackAdjustMin
            assertEquals(15,adjustment)
            val late=dao.insertAlert(alert(1_700_000_000_000,2))
            val other=dao.insertAlert(alert(1_700_000_100_000,2))
            dao.insertRecipient(AlertRecipient(late,1,"test","01000000001",1,1,1000,5000))
            dao.insertRecipient(AlertRecipient(other,1,"test","01000000002",1,1,1000,5000))
            assertNull(store.apply(late,ResponseSource.PASSIVE,1_700_000_300_000))
            assertEquals(1_700_000_300_000,store.apply(late,ResponseSource.BUTTON,1_700_000_300_000)!!.lateAckAt)
            assertNull(dao.recipients(late).single().retryAt)
            assertEquals(5000L,dao.recipients(other).single().retryAt)
            assertEquals(adjustment,dao.threshold(dayTypeOf(1_700_000_000_000,ZoneId.of("Asia/Seoul")).ordinal)!!.feedbackAdjustMin)
        } finally { job.cancelAndJoin(); db.close(); file.delete() }
    }

    @Test fun immutableNotificationActionDirectlyOpensAppAndResolvesTheTarget() {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val app=ApplicationProvider.getApplicationContext<AnbuApplication>()
        runBlocking { app.container.settings.setMonitoringEnabled(false) }
        app.stopService(android.content.Intent(app,com.kghc4232.anbu.collector.CollectorService::class.java))
        if(Build.VERSION.SDK_INT>=33) android.os.ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(
            "pm grant ${app.packageName} android.permission.POST_NOTIFICATIONS")).use { it.readBytes() }
        val dao=app.container.database.activityDao()
        val id=runBlocking { dao.insertAlert(alert(System.currentTimeMillis())) }
        val manager=app.getSystemService(NotificationManager::class.java)
        try { ActivityScenario.launch(com.kghc4232.anbu.MainActivity::class.java).use {
            AndroidLadderNotifications(app).quiet(runBlocking { dao.getAlert(id)!! })
            compose.waitUntil(10_000) { manager.activeNotifications.any { it.id==40 } }
            val action=manager.activeNotifications.first{it.id==40}.notification.actions.single()
            if(Build.VERSION.SDK_INT>=31) assertTrue(action.actionIntent.isImmutable)
            action.actionIntent.send()
            compose.waitUntil(10_000) { runBlocking { dao.getAlert(id)?.resolvedAt != null } }
            compose.onNodeWithText(app.getString(com.kghc4232.anbu.R.string.checkin_confirmed_title)).assertIsDisplayed()
            assertEquals(0,runBlocking { dao.getAlert(id)!!.resolution })
            assertTrue(runBlocking { dao.recipients(id).isEmpty() })
            val component=android.content.ComponentName(app,com.kghc4232.anbu.ui.CheckInActivity::class.java)
            @Suppress("DEPRECATION") val info=app.packageManager.getActivityInfo(component,0)
            assertFalse(info.exported)
            compose.onNodeWithText(app.getString(com.kghc4232.anbu.R.string.checkin_close)).performClick()
        }
        } finally {
            manager.cancel(40); manager.cancel(41)
            app.container.database.openHelper.writableDatabase.execSQL("DELETE FROM alert_log WHERE id = ?",arrayOf(id))
        }
    }
}
