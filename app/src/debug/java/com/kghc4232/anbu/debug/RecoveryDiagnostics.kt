package com.kghc4232.anbu.debug

import android.os.Build
import com.kghc4232.anbu.AppContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import androidx.work.WorkManager

/** Explicit, local SAF export only. No contact data or cumulative sensor counter. */
suspend fun AppContainer.recoveryReport(): String = withContext(Dispatchers.IO) {
    monitoringMutex.lock()
    try {
        val saved = recoveryStore.snapshot()
        val gaps = JSONArray()
        val bootWork = JSONArray()
        WorkManager.getInstance(appContext).getWorkInfosForUniqueWork("anbu_boot_recovery").get().forEach { info ->
            bootWork.put(JSONObject().put("state", info.state.name)
                .put("trigger", info.outputData.getString("trigger"))
                .put("outcome", info.outputData.getString("outcome"))
                .put("finishedAt", info.outputData.getLong("finishedAt", 0)))
        }
        database.openHelper.readableDatabase.query(
            "SELECT startTs,endTs,reason,stepEvidence,recoveredAs FROM monitoring_gap ORDER BY id"
        ).use { cursor ->
            while (cursor.moveToNext()) gaps.put(JSONObject().put("startTs", cursor.getLong(0))
                .put("endTs", cursor.getLong(1)).put("reason", cursor.getInt(2))
                .put("stepEvidence", cursor.getInt(3)).put("recoveredAs", cursor.getInt(4)))
        }
        val alerts = JSONArray()
        database.openHelper.readableDatabase.query("SELECT id,stage,plannedSoundAt,soundAt,plannedSmsAt,smsSentAt,smsResult FROM alert_log ORDER BY id").use { c ->
            while (c.moveToNext()) alerts.put(JSONObject().put("id",c.getLong(0)).put("stage",c.getInt(1))
                .put("plannedSoundAt",c.getLong(2)).put("soundAt",if(c.isNull(3)) JSONObject.NULL else c.getLong(3))
                .put("plannedSmsAt",c.getLong(4)).put("smsSentAt",if(c.isNull(5)) JSONObject.NULL else c.getLong(5))
                .put("smsResult",if(c.isNull(6)) JSONObject.NULL else c.getInt(6)))
        }
        val recipients = JSONArray()
        database.openHelper.readableDatabase.query("SELECT alertId,ordinal,result,attempts FROM alert_recipient ORDER BY alertId,ordinal").use { c ->
            while(c.moveToNext()) recipients.put(JSONObject().put("alertId",c.getLong(0)).put("ordinal",c.getInt(1))
                .put("result",if(c.isNull(2)) JSONObject.NULL else c.getInt(2)).put("attempts",c.getInt(3)))
        }
        JSONObject().put("alerts",alerts).put("recipients",recipients).put("exportedAt", clock.nowMillis()).put("apiLevel", Build.VERSION.SDK_INT)
            .put("baseThresholdMin",saved.baseThresholdMin).put("waitMinutes",saved.waitMinutes)
            .put("sleepStartMin",saved.sleepStartMin).put("sleepEndMin",saved.sleepEndMin)
            .put("monitoringEnabled", saved.monitoringEnabled).put("signalLevel", saved.signalLevel.name)
            .put("lastActivityTs", saved.lastActivityTs).put("lastHeartbeatTs", saved.lastHeartbeatTs)
            .put("lastSafetyNetRunTs", saved.lastSafetyNetRunTs).put("lastGapNoticeTs", saved.lastGapNoticeTs)
            .put("aliveSince", alive.aliveSince).put("monitoringGaps", gaps).put("bootWork", bootWork).toString(2)
    } finally { monitoringMutex.unlock() }
}
