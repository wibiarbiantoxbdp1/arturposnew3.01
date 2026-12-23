package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class StateRepository(context: Context) {
    private val stateFile = File(context.filesDir, "artur_pos_erp_state_v7.json")
    private val json = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun loadState(): ArturPosState = withContext(Dispatchers.IO) {
        if (!stateFile.exists()) {
            return@withContext SeedData.createInitialState().also { saveState(it) }
        }
        runCatching {
            val text = stateFile.readText(Charsets.UTF_8)
            val decoded = json.decodeFromString<ArturPosState>(text)
            if (decoded.users.isEmpty() || decoded.products.isEmpty()) {
                SeedData.createInitialState()
            } else {
                decoded
            }
        }.getOrElse {
            SeedData.createInitialState()
        }
    }

    suspend fun saveState(state: ArturPosState) = withContext(Dispatchers.IO) {
        runCatching {
            val serialized = json.encodeToString(state)
            val tempFile = File(stateFile.parentFile, "${stateFile.name}.tmp")
            tempFile.writeText(serialized, Charsets.UTF_8)
            tempFile.renameTo(stateFile)
        }
    }

    suspend fun resetState(): ArturPosState = withContext(Dispatchers.IO) {
        val fresh = SeedData.createInitialState()
        saveState(fresh)
        fresh
    }
}
