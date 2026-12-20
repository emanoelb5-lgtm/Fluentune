package com.b5.fluentune

import android.content.Context
import org.json.JSONObject

data class SavedVideo(val videoId:String,val title:String,val artist:String="")

class MusicStore(context:Context) {
    private val prefs=context.getSharedPreferences("fluentune_music",Context.MODE_PRIVATE)
    fun videos():List<SavedVideo> = try {
        val data=JSONObject(prefs.getString("videos","{}")?:"{}")
        data.keys().asSequence().mapNotNull{ id ->
            youtubeVideoId(id)?.let {
                val obj=data.optJSONObject(id)
                SavedVideo(it,(obj?.optString("title")?:data.optString(id)).ifBlank{"Minha música"},obj?.optString("artist").orEmpty())
            }
        }.toList()
    }catch(_:Exception){emptyList()}
    fun saveVideo(id:String,title:String,artist:String="") {
        if(youtubeVideoId(id)!=id)return
        val items=JSONObject()
        videos().forEach{items.put(it.videoId,JSONObject().put("title",it.title).put("artist",it.artist))}
        items.put(id,JSONObject().put("title",title.ifBlank{"Minha música"}.take(100)).put("artist",artist.take(100)))
        prefs.edit().putString("videos",items.toString()).apply()
    }
    fun remove(id:String) {
        val items=JSONObject()
        videos().filter{it.videoId!=id}.forEach{items.put(it.videoId,JSONObject().put("title",it.title).put("artist",it.artist))}
        prefs.edit().putString("videos",items.toString()).remove("notes_$id").apply()
    }
    fun note(id:String)=prefs.getString("notes_$id","")?:""
    fun saveNote(id:String,note:String){prefs.edit().putString("notes_$id",note.take(4000)).apply()}
}
