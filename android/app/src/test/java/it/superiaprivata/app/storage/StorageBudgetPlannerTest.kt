package it.superiaprivata.app.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageBudgetPlannerTest {
    @Test
    fun requiredCoreFitsWithoutOptionalModels() {
        val plan = StorageBudgetPlanner.plan(
            modules = listOf(
                StorageModule("app-core", 400L, required = true),
                StorageModule("voice-model", 900L),
                StorageModule("video-tools", 700L)
            ),
            selectedOptionalModuleIds = emptySet(),
            availableBytes = 500L
        )

        assertTrue(plan.canInstall)
        assertEquals(400L, plan.totalBytes)
        assertEquals(0L, plan.missingBytes)
    }

    @Test
    fun selectedModulesAreIncludedInStorageEstimate() {
        val plan = StorageBudgetPlanner.plan(
            modules = listOf(
                StorageModule("app-core", 400L, required = true),
                StorageModule("voice-model", 900L),
                StorageModule("video-tools", 700L)
            ),
            selectedOptionalModuleIds = setOf("voice-model"),
            availableBytes = 1_000L
        )

        assertFalse(plan.canInstall)
        assertEquals(1_300L, plan.totalBytes)
        assertEquals(300L, plan.missingBytes)
    }

    @Test(expected = IllegalArgumentException::class)
    fun unknownOptionalModuleIsRejected() {
        StorageBudgetPlanner.plan(
            modules = listOf(StorageModule("app-core", 400L, required = true)),
            selectedOptionalModuleIds = setOf("missing"),
            availableBytes = 1_000L
        )
    }
}
