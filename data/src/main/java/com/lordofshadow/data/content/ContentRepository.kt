package com.cinematiclife.data.content

import java.io.File
import java.io.IOException

/** Abstraction over bundled or external JSON content sources. */
fun interface ContentDocumentSource {
    @Throws(IOException::class)
    fun readUtf8(relativePath: String): String?
}

/** Reads documents packaged as resources in the data module (also available on Android classpaths). */
class ClasspathContentDocumentSource(
    private val classLoader: ClassLoader = Thread.currentThread().contextClassLoader
        ?: ClasspathContentDocumentSource::class.java.classLoader
        ?: ClassLoader.getSystemClassLoader()
) : ContentDocumentSource {
    override fun readUtf8(relativePath: String): String? {
        require(relativePath.isNotBlank() && !relativePath.startsWith("/") && !relativePath.contains("..")) {
            "Content path must be relative and traversal-free"
        }
        return classLoader.getResourceAsStream(relativePath)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
    }
}

/** Reads content from a project root while preventing path traversal outside that root. */
class FileContentDocumentSource(rootDirectory: File) : ContentDocumentSource {
    private val root = rootDirectory.canonicalFile

    override fun readUtf8(relativePath: String): String? {
        require(relativePath.isNotBlank()) { "Content path must not be blank" }
        val target = File(root, relativePath).canonicalFile
        require(target.toPath().startsWith(root.toPath())) { "Content path escapes repository root" }
        if (!target.isFile) return null
        return target.readText(Charsets.UTF_8)
    }
}

/** Content repository owns file lookup only; domain decoding/validation stays in pure domain code. */
class ContentRepository(private val source: ContentDocumentSource) {
    fun loadCharacterRegistry(): String = requireDocument("characters/character-registry.json")
    fun loadAudioRegistry(): String = requireDocument("audio/audio-registry.json")
    fun loadMission(missionRelativePath: String): String {
        require(missionRelativePath.endsWith(".json")) { "Mission must be a JSON document" }
        require(!missionRelativePath.startsWith("/") && !missionRelativePath.contains("..")) {
            "Mission path must be relative and traversal-free"
        }
        return requireDocument("missions/$missionRelativePath")
    }
    fun loadAbility(abilityId: String): String {
        require(abilityId.matches(Regex("[a-z][a-z0-9_]{2,40}"))) { "Invalid ability id" }
        return requireDocument("abilities/$abilityId/ability.json")
    }

    private fun requireDocument(path: String): String =
        source.readUtf8(path) ?: throw IllegalStateException("Missing content document: $path")
}
