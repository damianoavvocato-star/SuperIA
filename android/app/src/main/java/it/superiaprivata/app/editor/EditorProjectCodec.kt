package it.superiaprivata.app.editor

import org.json.JSONArray
import org.json.JSONObject

/**
 * Versioned JSON codec for editor metadata. Media bytes remain in the encrypted
 * workspace media archive; this document stores only references and edit state.
 */
object EditorProjectCodec {
    fun encode(project: EditorProject): ByteArray {
        val root = JSONObject()
            .put("schemaVersion", project.schemaVersion)
            .put("id", project.id)
            .put("name", project.name)
            .put("width", project.width)
            .put("height", project.height)
            .put("fps", project.fps)
        val tracks = JSONArray()
        project.tracks.forEach { track ->
            val trackJson = JSONObject()
                .put("id", track.id)
                .put("name", track.name)
                .put("kind", track.kind.name)
                .put("muted", track.muted)
                .put("locked", track.locked)
            val clips = JSONArray()
            track.clips.forEach { clip ->
                val clipJson = JSONObject()
                    .put("id", clip.id)
                    .put("assetId", clip.assetId)
                    .put("kind", clip.kind.name)
                    .put("startMs", clip.startMs)
                    .put("durationMs", clip.durationMs)
                    .put("sourceStartMs", clip.sourceStartMs)
                    .put("title", clip.title)
                    .put("speed", clip.speed)
                    .put("transitionAfterMs", clip.transitionAfterMs)
                    .put("transitionAfter", clip.transitionAfter)
                val keyframes = JSONArray()
                clip.keyframes.forEach { point ->
                    keyframes.put(JSONObject()
                        .put("timeMs", point.timeMs)
                        .put("property", point.property.name)
                        .put("value", point.value))
                }
                clipJson.put("keyframes", keyframes)
                clipJson.put("colorGrade", JSONObject()
                    .put("exposure", clip.colorGrade.exposure)
                    .put("contrast", clip.colorGrade.contrast)
                    .put("saturation", clip.colorGrade.saturation)
                    .put("temperature", clip.colorGrade.temperature)
                    .put("tint", clip.colorGrade.tint)
                    .put("highlights", clip.colorGrade.highlights)
                    .put("shadows", clip.colorGrade.shadows))
                clips.put(clipJson)
            }
            trackJson.put("clips", clips)
            tracks.put(trackJson)
        }
        root.put("tracks", tracks)
        val subtitles = JSONArray()
        project.subtitles.forEach { cue ->
            subtitles.put(JSONObject()
                .put("id", cue.id)
                .put("startMs", cue.startMs)
                .put("endMs", cue.endMs)
                .put("text", cue.text))
        }
        root.put("subtitles", subtitles)
        return root.toString().toByteArray(Charsets.UTF_8)
    }

    fun decode(bytes: ByteArray): EditorProject {
        val root = JSONObject(String(bytes, Charsets.UTF_8))
        val version = root.getInt("schemaVersion")
        require(version == EditorProject.CURRENT_SCHEMA_VERSION) {
            "Versione progetto editor non supportata: $version"
        }
        val tracksJson = root.getJSONArray("tracks")
        val tracks = (0 until tracksJson.length()).map { trackIndex ->
            val track = tracksJson.getJSONObject(trackIndex)
            val clipsJson = track.getJSONArray("clips")
            val clips = (0 until clipsJson.length()).map { clipIndex ->
                val clip = clipsJson.getJSONObject(clipIndex)
                val keyframesJson = clip.optJSONArray("keyframes") ?: JSONArray()
                val keyframes = (0 until keyframesJson.length()).map { index ->
                    val point = keyframesJson.getJSONObject(index)
                    EditorKeyframe(
                        point.getLong("timeMs"),
                        EditorKeyframeProperty.valueOf(point.getString("property")),
                        point.getDouble("value")
                    )
                }
                val grade = clip.optJSONObject("colorGrade") ?: JSONObject()
                EditorClip(
                    id = clip.getString("id"),
                    assetId = clip.getString("assetId"),
                    kind = EditorMediaKind.valueOf(clip.getString("kind")),
                    startMs = clip.getLong("startMs"),
                    durationMs = clip.getLong("durationMs"),
                    sourceStartMs = clip.optLong("sourceStartMs", 0L),
                    title = clip.optString("title", ""),
                    speed = clip.optDouble("speed", 1.0),
                    transitionAfterMs = clip.optLong("transitionAfterMs", 0L),
                    transitionAfter = clip.optString("transitionAfter", "fade"),
                    keyframes = keyframes,
                    colorGrade = EditorColorGrade(
                        exposure = grade.optDouble("exposure", 0.0),
                        contrast = grade.optDouble("contrast", 1.0),
                        saturation = grade.optDouble("saturation", 1.0),
                        temperature = grade.optDouble("temperature", 0.0),
                        tint = grade.optDouble("tint", 0.0),
                        highlights = grade.optDouble("highlights", 0.0),
                        shadows = grade.optDouble("shadows", 0.0)
                    )
                )
            }
            EditorTrack(
                id = track.getString("id"),
                name = track.getString("name"),
                kind = EditorMediaKind.valueOf(track.getString("kind")),
                clips = clips,
                muted = track.optBoolean("muted", false),
                locked = track.optBoolean("locked", false)
            )
        }
        val subtitlesJson = root.optJSONArray("subtitles") ?: JSONArray()
        val subtitles = (0 until subtitlesJson.length()).map { index ->
            val cue = subtitlesJson.getJSONObject(index)
            EditorSubtitleCue(
                id = cue.getString("id"),
                startMs = cue.getLong("startMs"),
                endMs = cue.getLong("endMs"),
                text = cue.getString("text")
            )
        }
        return EditorProject(
            id = root.getString("id"),
            name = root.getString("name"),
            width = root.optInt("width", 1080),
            height = root.optInt("height", 1920),
            fps = root.optInt("fps", 30),
            tracks = tracks,
            schemaVersion = version,
            subtitles = subtitles
        )
    }
}
