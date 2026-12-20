package com.b5.fluentune

import android.content.Context
import org.json.JSONObject

data class SavedVideo(val videoId:String,val title:String)

class MusicStore(context:Context) {
    private val prefs=context.getSharedPreferences("fluentune_music",Context.MODE_PRIVATE)
    fun videos():List<SavedVideo> = try {
        val data=JSONObject(prefs.getString("videos","{}")?:"{}")
        data.keys().asSequence().mapNotNull{ id ->
            youtubeVideoId(id)?.let { SavedVideo(it,data.optString(id).ifBlank{"Minha música"}) }
        }.toList()
    }catch(_:Exception){emptyList()}
    fun saveVideo(id:String,title:String) {
        if(youtubeVideoId(id)!=id)return
        val items=JSONObject()
        videos().forEach{items.put(it.videoId,it.title)}
        items.put(id,title.ifBlank{"Minha música"}.take(80))
        prefs.edit().putString("videos",items.toString()).apply()
    }
    fun remove(id:String) {
        val items=JSONObject()
        videos().filter{it.videoId!=id}.forEach{items.put(it.videoId,it.title)}
        prefs.edit().putString("videos",items.toString()).remove("notes_$id").apply()
    }
    fun note(id:String)=prefs.getString("notes_$id","")?:""
    fun saveNote(id:String,note:String){prefs.edit().putString("notes_$id",note.take(4000)).apply()}
}
