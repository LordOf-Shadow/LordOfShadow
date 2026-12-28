import com.cinematiclife.core.engine.FrameClock
import com.cinematiclife.core.input.TouchInputMapper
import com.cinematiclife.data.content.ContentRepository
import com.cinematiclife.data.content.FileContentDocumentSource
import java.io.File
import java.net.URLClassLoader
import kotlin.math.hypot

fun main(args: Array<String>) {
    val root = File(args.singleOrNull() ?: ".").canonicalFile

    val clock = FrameClock(0.05f)
    check(clock.deltaSeconds(1_000_000_000L) == 0f)
    check(kotlin.math.abs(clock.deltaSeconds(1_500_000_000L) - 0.05f) < 0.0001f)

    val normalized = TouchInputMapper.normalize(1f, 1f)
    check(kotlin.math.abs(hypot(normalized.x, normalized.z) - 1f) < 0.0001f)
    val rotated = TouchInputMapper.rotateByCamera(TouchInputMapper.normalize(0f, 1f), 90f)
    check(kotlin.math.abs(hypot(rotated.x, rotated.z) - 1f) < 0.0001f)

    val repository = ContentRepository(FileContentDocumentSource(root.resolve("production")))
    check(repository.loadCharacterRegistry().contains("protagonist_001"))
    check(repository.loadMission("main/mission_prison_escape.json").contains("main_prison_escape_001"))
    check(repository.loadAbility("shadow_dash").contains("shadow_dash"))
    val productionResources = root.resolve("production").toURI().toURL()
    URLClassLoader(arrayOf(productionResources), Thread.currentThread().contextClassLoader).use { loader ->
        val bundled = ContentRepository(com.cinematiclife.data.content.ClasspathContentDocumentSource(loader))
        check(bundled.loadAudioRegistry().contains("boss_theme"))
    }

    val traversalRejected = runCatching { repository.loadMission("../../README.md") }.isFailure
    check(traversalRejected)
    println("PASS: frame clock, touch mapping, content repository and path safety")
}
