package com.plainsuite.plainkeep.security

import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.plainsuite.plainkeep.data.PreferencesRepository
import com.plainsuite.plainkeep.data.VaultRepository
import com.plainsuite.plainkeep.domain.AutoLockTimer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AutoLockManager(
    private val vaultRepository: VaultRepository,
    preferencesRepository: PreferencesRepository,
    private val scope: CoroutineScope
) : DefaultLifecycleObserver {

    private val autoLockTimer = preferencesRepository.autoLockTimer
        .stateIn(scope, SharingStarted.Eagerly, AutoLockTimer.ONE_MINUTE)

    private var backgroundedAtMs: Long? = null
    private var scheduledLockJob: Job? = null

    fun startObserving() {
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    override fun onStop(owner: LifecycleOwner) {
        if (!vaultRepository.isUnlocked.value) return
        val timer = autoLockTimer.value
        backgroundedAtMs = SystemClock.elapsedRealtime()
        scheduledLockJob?.cancel()

        if (timer == AutoLockTimer.IMMEDIATE) {
            scope.launch { vaultRepository.lock() }
        } else {
            scheduledLockJob = scope.launch {
                delay(timer.millis)
                vaultRepository.lock()
            }
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        scheduledLockJob?.cancel()
        scheduledLockJob = null
        val stoppedAt = backgroundedAtMs
        backgroundedAtMs = null

        if (stoppedAt != null && vaultRepository.isUnlocked.value) {
            val elapsed = SystemClock.elapsedRealtime() - stoppedAt
            if (elapsed >= autoLockTimer.value.millis) {
                scope.launch { vaultRepository.lock() }
            }
        }
    }
}
