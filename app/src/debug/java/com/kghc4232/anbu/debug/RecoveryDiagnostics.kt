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
        JSONObject().put("exportedAt", clock.nowMillis()).put("apiLevel", Build.VERSION.SDK_INT)
            .put("monitoringEnabled", saved.monitoringEnabled).put("signalLevel", saved.signalLevel.name)
            .put("lastActivityTs", saved.lastActivityTs).put("lastHeartbeatTs", saved.lastHeartbeatTs)
            .put("lastSafetyNetRunTs", saved.lastSafetyNetRunTs).put("lastGapNoticeTs", saved.lastGapNoticeTs)
            .put("aliveSince", alive.aliveSince).put("monitoringGaps", gaps).put("bootWork", bootWork).toString(2)
    } finally { monitoringMutex.unlock() }
}
