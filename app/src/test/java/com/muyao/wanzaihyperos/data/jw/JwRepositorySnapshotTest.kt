package com.muyao.wanzaihyperos.data.jw

import com.muyao.wanzaihyperos.data.ListState
import com.muyao.wanzaihyperos.data.repo.AccountEpoch
import com.muyao.wanzaihyperos.session.InMemorySecureStore
import com.muyao.wanzaihyperos.session.JwSession
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class JwRepositorySnapshotTest {
    @get:Rule val temp = TemporaryFolder()

    private fun samplePayload(savedAt: Long = 1_700_000_000_000L, rawLength: Int = 42): Pair<JsonObject, String> {
        val root = buildJsonObject {
            put("items", kotlinx.serialization.json.buildJsonArray {
                add(buildJsonObject { put("kcmc", JsonPrimitive("Synthetic Course")) })
            })
        }
        val payload = buildJsonObject {
            put("savedAt", JsonPrimitive(savedAt))
            put("rawLength", JsonPrimitive(rawLength))
            put("root", root)
        }.toString()
        return root to payload
    }

    private fun writeExamSnapshot(dir: File, epoch: AccountEpoch, jwAccount: String, payload: String) {
        val file = File(dir, "jw-exam.json")
        val store = OwnerSnapshotStore(file, "jw-exam", epoch) { jwAccount }
        assertTrue(store.write(epoch.token(), payload))
    }

    @Test fun `restores owner-bound exam snapshot as stale Content without touching WebView`() {
        val dir = temp.newFolder("snapshots")
        val epoch = AccountEpoch().apply { activate("synthetic-main") }
        val session = JwSession(InMemorySecureStore()).apply { save("synthetic-jw", "synthetic-pass", 1L) }
        val (root, payload) = samplePayload(savedAt = 1_700_000_123_000L, rawLength = 88)
        writeExamSnapshot(dir, epoch, "synthetic-jw", payload)

        val repo = LiveJwRepository(JwEngine(), session, clock = { 1_700_000_999_000L }, epoch = epoch, snapshotDir = dir)
        val state = repo.state(JwFeature.EXAM).value
        assertTrue(state is ListState.Content)
        val content = state as ListState.Content
        assertEquals(1, content.items.size)
        assertEquals(root, content.items[0].root)
        assertEquals(88, content.items[0].rawLength)
        assertTrue(content.meta.stale)
        assertEquals(1_700_000_123_000L, content.meta.updatedAtMillis)
        assertTrue(repo.state(JwFeature.SCORE).value is ListState.FirstLoad)
    }

    @Test fun `refuses snapshot when main owner or JW account does not match`() {
        val dir = temp.newFolder("snapshots-mismatch")
        val ownerA = AccountEpoch().apply { activate("synthetic-A") }
        val (_, payload) = samplePayload()
        writeExamSnapshot(dir, ownerA, "synthetic-jw-A", payload)

        val ownerB = AccountEpoch().apply { activate("synthetic-B") }
        val sessionA = JwSession(InMemorySecureStore()).apply { save("synthetic-jw-A", "synthetic-pass", 1L) }
        val repoWrongMain = LiveJwRepository(JwEngine(), sessionA, epoch = ownerB, snapshotDir = dir)
        assertTrue(repoWrongMain.state(JwFeature.EXAM).value is ListState.FirstLoad)

        val ownerAAgain = AccountEpoch().apply { activate("synthetic-A") }
        val sessionB = JwSession(InMemorySecureStore()).apply { save("synthetic-jw-B", "synthetic-pass", 1L) }
        val repoWrongJw = LiveJwRepository(JwEngine(), sessionB, epoch = ownerAAgain, snapshotDir = dir)
        assertTrue(repoWrongJw.state(JwFeature.EXAM).value is ListState.FirstLoad)
    }

    @Test fun `session clear resets restored state and ignores corrupted snapshot`() {
        val dir = temp.newFolder("snapshots-clear")
        val epoch = AccountEpoch().apply { activate("synthetic-main") }
        val session = JwSession(InMemorySecureStore()).apply { save("synthetic-jw", "synthetic-pass", 1L) }
        val (_, payload) = samplePayload()
        writeExamSnapshot(dir, epoch, "synthetic-jw", payload)

        val repo = LiveJwRepository(JwEngine(), session, epoch = epoch, snapshotDir = dir)
        assertTrue(repo.state(JwFeature.EXAM).value is ListState.Content)
        session.clear()
        assertTrue(repo.state(JwFeature.EXAM).value is ListState.FirstLoad)

        val corruptDir = temp.newFolder("snapshots-corrupt")
        val corruptSession = JwSession(InMemorySecureStore()).apply { save("synthetic-jw", "synthetic-pass", 1L) }
        writeExamSnapshot(corruptDir, epoch, "synthetic-jw", "{not-valid-json")
        val corruptRepo = LiveJwRepository(JwEngine(), corruptSession, epoch = epoch, snapshotDir = corruptDir)
        assertTrue(corruptRepo.state(JwFeature.EXAM).value is ListState.FirstLoad)
    }
}
