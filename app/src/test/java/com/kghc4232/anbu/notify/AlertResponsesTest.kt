package com.kghc4232.anbu.notify

import com.kghc4232.anbu.data.db.AlertLog
import com.kghc4232.anbu.logic.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class AlertResponsesTest {
    private class FakeClock(var now:Long=1000):Clock { override fun nowMillis()=now }
    private fun row(id:Long=1)=AlertLog(id,0,180,180,0,0,90_000,180_000,0)
    private class Store:ResponseStore {
        val rows=mutableMapOf(1L to AlertResponsesTest().row()); var saved=0L
        override suspend fun open()=rows.values.firstOrNull{it.resolvedAt==null}
        override suspend fun apply(id:Long,source:ResponseSource,now:Long):AlertLog? {
            val a=rows[id]?:return null
            val next=when(responseChange(a.stage,a.resolvedAt!=null,a.lateAckAt!=null,source)) {
                ResponseChange.NONE -> return null
                ResponseChange.RESOLVE -> a.copy(resolvedAt=now,resolution=if(source==ResponseSource.BUTTON)0 else 1)
                ResponseChange.LATE_ACK -> a.copy(lateAckAt=now)
            }
            rows[id]=next; return next
        }
        override suspend fun saveActivity(now:Long) { saved=now }
    }
    private class Alarms:LadderAlarms {
        val transitions=mutableListOf<AlertLog>()
        override fun deadline(at:Long){}
        override fun stages(alert:AlertLog){transitions+=alert}
        override fun retry(at:Long){}
        override fun cancel(){}
    }
    private class Notices:NotificationGateway {
        var dismissed=0
        override fun allowed()=true
        override fun quiet(alert:AlertLog){}
        override fun sound(alert:AlertLog){}
        override fun failure(partial:Boolean){}
        override fun dismiss(){dismissed++}
    }
    @Test fun buttonCancelsTheLadderImmediatelyAndDuplicateResponseHasNoSideEffects()=runTest {
        val clock=FakeClock(); val store=Store(); val alarms=Alarms(); val notices=Notices()
        val confirmations=mutableListOf<Long>(); var scheduled=0
        val responses=AlertResponses(store,alarms,notices,clock,Mutex(),{confirmations+=it},{scheduled++})
        assertTrue(responses.button(1)); assertFalse(responses.button(1))
        assertEquals(1000L,store.saved); assertEquals(0,store.rows[1]!!.resolution)
        assertNotNull(alarms.transitions.single().resolvedAt)
        assertEquals(1,notices.dismissed); assertEquals(listOf(1000L),confirmations); assertEquals(1,scheduled)
    }
    @Test fun passiveConfirmationUsesCollectorLockAndIgnoresStaleAlertIdentity()=runTest {
        val clock=FakeClock(); val store=Store(); val mutex=Mutex(); val notices=Notices()
        var manualCallbacks=0
        val responses=AlertResponses(store,Alarms(),notices,clock,mutex,{manualCallbacks++},{})
        mutex.withLock {
            responses.passiveWithinCollectorLock(999,clock.now); assertNull(store.rows[1]!!.resolvedAt)
            responses.passiveWithinCollectorLock(0,clock.now)
        }
        assertEquals(1,store.rows[1]!!.resolution); assertEquals(0,manualCallbacks)
    }
    @Test fun acknowledgingAnOlderSmsDoesNotCancelTheNewOpenAlert()=runTest {
        val store=Store(); val alarms=Alarms(); val notices=Notices(); val clock=FakeClock()
        store.rows[1]=row().copy(stage=2,resolvedAt=1,resolution=2)
        store.rows[2]=row(2)
        val responses=AlertResponses(store,alarms,notices,clock,Mutex(),{},{})
        assertTrue(responses.button(1)); assertEquals(clock.now,store.rows[1]!!.lateAckAt)
        assertNull(store.rows[2]!!.resolvedAt); assertTrue(alarms.transitions.isEmpty()); assertEquals(0,notices.dismissed)
    }
}
