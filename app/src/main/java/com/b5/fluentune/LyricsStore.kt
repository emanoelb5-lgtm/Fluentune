package com.b5.fluentune

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** User-provided lyrics are stored only in the app's private, no-backup directory. */
class LyricsStore(context:Context) {
    private val directory=java.io.File(context.noBackupFilesDir,"lyrics").apply{mkdirs()}
    private fun file(videoId:String):java.io.File? =
        youtubeVideoId(videoId)?.takeIf{it==videoId}?.let{java.io.File(directory,"$it.json")}
    fun load(videoId:String):LyricsDocument?=try{
        val f=file(videoId)
        if(f==null||!f.exists()||f.length()>1000000L)null else {
            val root=JSONObject(f.readText())
            val rows=root.getJSONArray("lines")
            LyricsDocument(videoId,root.optString("title"),(0 until rows.length().coerceAtMost(LyricsParser.MAX_LINES)).map{i->
                val row=rows.getJSONObject(i)
                LyricLine(row.getString("text"),if(row.isNull("ms"))null else row.getLong("ms"),row.optString("pt",""),row.optBoolean("auto",false))
            },root.optString("source"),root.optLong("duration"),root.optString("artist"))
        }
    }catch(_:Exception){null}
    fun save(document:LyricsDocument):Boolean=try{
        val f=file(document.videoId)?:error("Invalid video ID")
        val rows=JSONArray()
        document.lines.forEach{l->rows.put(JSONObject().put("text",l.text).put("ms",l.startMs?:JSONObject.NULL).put("pt",l.translation).put("auto",l.autoTranslation))}
        val temp=java.io.File(directory,"${document.videoId}.tmp")
        temp.writeText(JSONObject().put("title",document.title).put("source",document.source).put("duration",document.referenceDurationMs).put("artist",document.artist).put("lines",rows).toString())
        if(!temp.renameTo(f))throw java.io.IOException("Could not commit lyrics file")
        true
    }catch(_:Exception){false}
    fun delete(videoId:String):Boolean=file(videoId)?.delete()?:false
    fun documents():List<LyricsDocument> = directory.listFiles().orEmpty().filter{it.extension=="json"}.mapNotNull{load(it.nameWithoutExtension)}
}
