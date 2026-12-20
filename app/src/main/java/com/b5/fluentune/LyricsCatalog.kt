package com.b5.fluentune

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.abs

data class LyricsTrack(
    val id:Long,val title:String,val artist:String,val album:String,val durationMs:Long,
    val plain:String,val synced:String
){
    val hasSync get()=synced.isNotBlank()
    val raw get()=synced.ifBlank{plain}
}
/** Read-only integration with the documented public LRCLIB API. The app never publishes lyrics. */
object LyricsCatalog {
    private const val MAX_RESPONSE=4*1024*1024
    @Volatile private var retryAfterUntil=0L
    private fun encoded(text:String)=URLEncoder.encode(text.trim().take(160),"UTF-8")
    internal fun ranked(items:List<LyricsTrack>,title:String,artist:String,durationMs:Long):List<LyricsTrack> {
        fun norm(value:String)=value.lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]"),"")
        return items.filter{it.raw.isNotBlank()}.distinctBy{it.id}.sortedWith(
            compareByDescending<LyricsTrack>{norm(it.title)==norm(title)}
                .thenByDescending{artist.isBlank()||norm(it.artist)==norm(artist)}
                .thenByDescending{it.hasSync}
                .thenBy{if(durationMs>0&&it.durationMs>0)abs(it.durationMs-durationMs) else Long.MAX_VALUE}
        ).take(12)
    }
    internal fun parse(body:String):List<LyricsTrack>{
        val list=JSONArray(body)
        fun JSONObject.field(name:String)=if(isNull(name))"" else optString(name)
        return (0 until minOf(list.length(),30)).mapNotNull{i->
            val row=list.optJSONObject(i)?:return@mapNotNull null
            if(row.optBoolean("instrumental"))return@mapNotNull null
            val rawDuration=row.optDouble("duration",0.0)
            val duration=if(rawDuration.isFinite()&&rawDuration in 0.0..21600.0)(rawDuration*1000).toLong()else 0L
            val track=LyricsTrack(row.optLong("id"),row.field("trackName").take(180),row.field("artistName").take(180),row.field("albumName").take(180),duration,row.field("plainLyrics").take(LyricsParser.MAX_CHARS),row.field("syncedLyrics").take(LyricsParser.MAX_CHARS))
            track.takeIf{it.id>0&&it.title.isNotBlank()&&it.raw.isNotBlank()}
        }
    }
    fun search(title:String,artist:String,durationMs:Long):List<LyricsTrack> {
        require(title.isNotBlank())
        val wait=(retryAfterUntil-System.currentTimeMillis()+999)/1000
        if(wait>0)throw IOException("Aguarde ${wait}s antes de buscar novamente.")
        val url=URL("https://lrclib.net/api/search?track_name="+encoded(title)+(if(artist.isBlank())"" else "&artist_name="+encoded(artist)))
        val connection=(url.openConnection() as HttpURLConnection).apply{
            requestMethod="GET";connectTimeout=12000;readTimeout=16000
            instanceFollowRedirects=false
            setRequestProperty("User-Agent","Fluentune/0.4.0 (https://github.com/emanoelb5-lgtm/Fluentune)")
            setRequestProperty("Accept","application/json")
        }
        try{
            val response=connection.responseCode
            if(response==429||response==503){
                val seconds=(connection.getHeaderField("Retry-After")?.toLongOrNull()?:30L).coerceIn(1L,3600L)
                retryAfterUntil=System.currentTimeMillis()+seconds*1000L
                throw IOException("O catálogo está temporariamente limitado. Aguarde ${seconds}s.")
            }
            if(response!=200)throw IOException("Catálogo indisponível (HTTP $response).")
            val body=connection.inputStream.bufferedReader(Charsets.UTF_8).use{reader->
                val buffer=CharArray(4096);val result=StringBuilder()
                while(true){val n=reader.read(buffer);if(n<0)break;if(result.length+n>MAX_RESPONSE)throw IOException("Resposta do catálogo muito grande.");result.append(buffer,0,n)}
                result.toString()
            }
            return ranked(parse(body),title,artist,durationMs)
        }finally{connection.disconnect()}
    }
}
