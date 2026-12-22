package com.repforge.app.ui.workout

import com.repforge.app.StoredPhotoMetadata
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

internal fun activePhotoJson(
    current: JSONObject,
    newId: String?,
    newLabel: String,
    attachedPhotos: () -> List<StoredPhotoMetadata>
): JSONArray {
    val existingArr = current.optJSONArray("photos") ?: JSONArray()
    val labelMap = HashMap<String, String>()
    for (i in 0 until existingArr.length()) {
        val obj = existingArr.optJSONObject(i) ?: continue
        val id = obj.optString("id")
        val lbl = obj.optString("label")
        if (id.isNotBlank()) labelMap[id] = lbl
    }
    if (newId != null) labelMap[newId] = newLabel

    val arr = JSONArray()
    for (p in attachedPhotos()) {
        arr.put(
            JSONObject()
                .put("id", p.id)
                .put("label", labelMap[p.id].orEmpty().ifBlank { "after" })
                .put("createdAt", Instant.now().toString())
                .put("width", p.width)
                .put("height", p.height)
                .put("bytes", p.bytes)
        )
    }
    return arr
}
