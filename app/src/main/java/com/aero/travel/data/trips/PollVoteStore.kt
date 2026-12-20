package com.aero.travel.data.trips

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Sandbox persistence for the traveler's inline Group Poll votes across any stop category
 * (Food, Activity, Hotel, Transit), so voting works across offline restarts and demo mode.
 */
interface PollVoteStore {
    suspend fun getAllVotes(): Map<String, String>
    suspend fun saveVote(stopId: String, optionId: String)
    suspend fun clear()
}

class InMemoryPollVoteStore : PollVoteStore {
    private val votes = linkedMapOf<String, String>()
    override suspend fun getAllVotes(): Map<String, String> = votes.toMap()
    override suspend fun saveVote(stopId: String, optionId: String) {
        votes[stopId] = optionId
    }
    override suspend fun clear() {
        votes.clear()
    }
}

@Serializable
private data class PersistedPollVotes(
    val votesByStopId: Map<String, String> = emptyMap()
)

class FilePollVoteStore(
    context: Context,
    private val json: Json = Json { ignoreUnknownKeys = true; explicitNulls = false }
) : PollVoteStore {

    private val voteFile = File(context.applicationContext.filesDir, FILE_NAME)
    private val legacyVoteFile = File(context.applicationContext.filesDir, LEGACY_FILE_NAME)

    override suspend fun getAllVotes(): Map<String, String> = withContext(Dispatchers.IO) {
        val source = when {
            voteFile.exists() -> voteFile
            legacyVoteFile.exists() -> legacyVoteFile
            else -> return@withContext emptyMap()
        }
        runCatching {
            json.decodeFromString(PersistedPollVotes.serializer(), source.readText()).votesByStopId
        }.getOrDefault(emptyMap())
    }

    override suspend fun saveVote(stopId: String, optionId: String) = withContext(Dispatchers.IO) {
        val updated = getAllVotes().toMutableMap().apply { put(stopId, optionId) }
        persist(PersistedPollVotes(votesByStopId = updated))
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        if (voteFile.exists()) voteFile.delete()
        if (legacyVoteFile.exists()) legacyVoteFile.delete()
        Unit
    }

    private fun persist(snapshot: PersistedPollVotes) {
        runCatching {
            voteFile.parentFile?.mkdirs()
            val tmp = File(voteFile.parentFile, "$FILE_NAME.tmp")
            tmp.writeText(json.encodeToString(PersistedPollVotes.serializer(), snapshot))
            if (!tmp.renameTo(voteFile)) {
                tmp.copyTo(voteFile, overwrite = true)
                tmp.delete()
            }
        }
    }

    companion object {
        private const val FILE_NAME = "aero_poll_votes.json"
        private const val LEGACY_FILE_NAME = "aero_food_poll_votes.json"
    }
}
