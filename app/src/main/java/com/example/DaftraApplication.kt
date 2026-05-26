package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.DaftraRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

class DaftraApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob())
    val database by lazy { AppDatabase.getDatabase(this, applicationScope) }
    val repository by lazy { DaftraRepository(database) }
}
