package com.kghc4232.anbu

import android.app.Application
import android.content.Context
import com.kghc4232.anbu.collector.*
import com.kghc4232.anbu.data.db.AppDatabase
import com.kghc4232.anbu.data.settings.SettingsRepository
import com.kghc4232.anbu.logic.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class AnbuApplication : Application() {
    val container by lazy { AppContainer(this) }
}

class AppContainer(context: Context) {
    val clock: Clock = object : Clock { override fun nowMillis() = System.currentTimeMillis() }
    val settings = SettingsRepository.from(context)
    val collectorStore = RoomCollectorStore(AppDatabase.getInstance(context), settings)
    private val mutableCollectorState = MutableStateFlow(CollectorState())
    val collectorState = mutableCollectorState.asStateFlow()
    fun publish(state: CollectorState) { mutableCollectorState.value = state }
}
