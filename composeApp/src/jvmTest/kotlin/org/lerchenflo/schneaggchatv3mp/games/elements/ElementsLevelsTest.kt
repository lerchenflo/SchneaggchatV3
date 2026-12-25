package org.lerchenflo.schneaggchatv3mp.games.elements

import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ELEMENTS_STEPS_PER_SECOND
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsElement
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsInput
import org.lerchenflo.schneaggchatv3mp.games.domain.live.elements.ElementsLevel
import java.io.File
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val SOURCES = "src/commonMain/kotlin/org/lerchenflo/schneaggchatv3mp/games/domain/live/elements"
private const val LEVELS = "src/jvmTest/resources/games/elements"

/** What somebody does last can be a long walk to the door. */
private const val LAST_WALK_SECONDS = 5

class ElementsLevelsTest {
    private val levelFiles = File(LEVELS).listFiles().orEmpty().filter { it.extension == "level" }.sorted()

    @Test
    fun `every level can be finished with all gems within its target time`() {
        assertTrue(levelFiles.isNotEmpty())
        levelFiles.forEach { file ->
            val levelFile = ElementsLevelFile(file.readText())
            assertEquals(emptyList(), levelFile.level.mistakes(), file.name)
            val trial = ElementsTrial(levelFile.level)
            val proof = ElementsProof(File(LEVELS, "${file.nameWithoutExtension}.proof").readText())
            while (!trial.isFinished && trial.death == null && trial.steps <= proof.lastStep + LAST_WALK_SECONDS * ELEMENTS_STEPS_PER_SECOND) trial.step(proof.inputsAt(trial.steps))
            assertNull(trial.death, file.name)
            assertTrue(trial.isFinished, "${file.name} is not finished")
            assertEquals(levelFile.level.gems.indices.toSet(), trial.takenGems, file.name)
            assertTrue(trial.millis <= levelFile.targetSeconds * 1000, "${file.name} takes ${trial.millis} ms")
        }
    }

    @Test
    fun `a step of two fields can be climbed and one of three can not`() {
        assertEquals(6.0, yAfterJumpingAt(stepHeight = 2))
        assertEquals(8.0, yAfterJumpingAt(stepHeight = 3))
    }

    private fun yAfterJumpingAt(stepHeight: Int): Double {
        val open = "#..........#"
        val rows = listOf("############") + List(7 - stepHeight) { open } + List(stepHeight - 1) { "#.....######" } + "#12FW.######" + "############"
        val trial = ElementsTrial(ElementsLevel.of(rows, machines = emptyList()))
        repeat(3 * ELEMENTS_STEPS_PER_SECOND) { step -> trial.step(mapOf(ElementsElement.WATER to ElementsInput(direction = 1, isJumpPressed = step in 100..150))) }
        return trial.figure(ElementsElement.WATER).body.y
    }

    /** The server has the same files and the same number: change all of it on both sides. */
    @Test
    fun `the shared files are the ones the server has`() {
        val digest = MessageDigest.getInstance("SHA-256")
        listOf("ElementsLevel.kt", "ElementsPhysics.kt", "ElementsMachines.kt").forEach { name ->
            File(SOURCES, name).readLines().filterNot { it.startsWith("package ") }.forEach { digest.update("$it\n".toByteArray()) }
        }
        assertEquals("b40ef2fe0517f5d31b2aa2eb35f919c66165878f295bb4ffe3c06f8e9bf4da52", digest.digest().joinToString("") { "%02x".format(it) })
    }
}
