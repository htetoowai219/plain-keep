package com.plainsuite.plainkeep.di

import android.content.Context
import com.plainsuite.plainkeep.data.PreferencesRepository
import com.plainsuite.plainkeep.data.VaultRepository
import com.plainsuite.plainkeep.data.local.VaultDatabase
import com.plainsuite.plainkeep.data.local.VaultMetadataStore
import com.plainsuite.plainkeep.security.AutoLockManager
import com.plainsuite.plainkeep.security.ClipboardSafetyManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val database = VaultDatabase.create(context)
    private val metadataStore = VaultMetadataStore(context)

    val preferencesRepository = PreferencesRepository(context)
    val vaultRepository = VaultRepository(
        vaultDao = database.vaultDao(),
        metadataStore = metadataStore
    )
    val clipboardSafetyManager = ClipboardSafetyManager(
        context = context,
        scope = applicationScope
    )
    val autoLockManager = AutoLockManager(
        vaultRepository = vaultRepository,
        preferencesRepository = preferencesRepository,
        scope = applicationScope
    )
}
