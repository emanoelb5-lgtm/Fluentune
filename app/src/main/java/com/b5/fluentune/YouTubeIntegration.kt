package com.b5.fluentune

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class YouTubeMetadata(val displayTitle:String,val channel:String,val songTitle:String,val artistHint:String)

object YouTubeIntegration{
    /** ACTION_SEND can include a human-readable title followed by the URL. Validate the extracted host/ID. */
    fun sharedId(text:String):String?{
        youtubeVideoId(text)?.let{return it}
        val candidates=Regex("https?://[^\\s<>\"']+").findAll(text.take(20000))
        return candidates.firstNotNullOfOrNull{youtubeVideoId(it.value.trimEnd(')',']','}',',','.',';'))}
    }
    fun searchUrl(query:String)="https://www.youtube.com/results?search_query="+URLEncoder.encode(query.trim().take(180),"UTF-8")
    fun thumbnailUrl(id:String)=youtubeVideoId(id)?.let{"https://i.ytimg.com/vi/$it/hqdefault.jpg"}
    fun watchUrl(id:String)=youtubeVideoId(id)?.let{"https://www.youtube.com/watch?v=$it"}
    fun songHint(display:String,channel:String):YouTubeMetadata{
        // Only a suggestion: a channel name is NOT necessarily a musical artist.
        val title=display.trim().take(180)
        val cleaned=title.replace(Regex("(?i)\\s*[\\[(](official\\s+(music\\s+)?video|official audio|lyrics?|lyric video|audio|music video|visualizer|hd|4k)[\\])]\\s*$"),"").trim()
        val pieces=cleaned.split(Regex("\\s+[-–—]\\s+"),limit=2)
        return YouTubeMetadata(title,channel.take(120),if(pieces.size==2)pieces[1].take(100) else cleaned.take(100),if(pieces.size==2)pieces[0].take(100) else "")
    }
    fun metadata(id:String):YouTubeMetadata{
        val watch=watchUrl(id)?:throw IOException("Link inválido.")
        val endpoint=URL("https://www.youtube.com/oembed?format=json&url="+URLEncoder.encode(watch,"UTF-8"))
        val http=(endpoint.openConnection() as HttpURLConnection).apply{
            requestMethod="GET";connectTimeout=7000;readTimeout=9000;instanceFollowRedirects=false
            setRequestProperty("Accept","application/json")
            setRequestProperty("User-Agent","Fluentune/0.4.2 (https://github.com/emanoelb5-lgtm/Fluentune)")
        }
        try{
            val status=http.responseCode
            if(status!=200)throw IOException("O YouTube não retornou os dados deste vídeo (HTTP $status).")
            val body=http.inputStream.bufferedReader(Charsets.UTF_8).use{reader->
                val buffer=CharArray(2048);val out=StringBuilder()
                while(true){val n=reader.read(buffer);if(n<0)break;if(out.length+n>65536)throw IOException("Resposta inválida.");out.append(buffer,0,n)}
                out.toString()
            }
            val json=JSONObject(body)
            val title=json.optString("title")
            if(title.isBlank())throw IOException("Título indisponível.")
            return songHint(title,json.optString("author_name"))
        }finally{http.disconnect()}
    }
}

object PlayerDiagnostics{
    fun message(error:Int)=when(error){
        -1->"O player demorou para responder. Verifique sua conexão e tente novamente."
        -2->"Não foi possível carregar o player do YouTube. Confira a internet e tente novamente."
        -3->"O componente de vídeo do Android foi interrompido. Tente novamente."
        2->"O identificador do vídeo não é válido."
        5->"Este vídeo não pode ser reproduzido pelo player HTML5 neste momento."
        100->"O vídeo foi removido ou está privado. Escolha outro vídeo."
        101,150->"O titular deste vídeo não permite reprodução dentro de outros aplicativos. Escolha outra versão incorporável."
        153->"O YouTube não aceitou a identificação do player. Tente novamente e mantenha o Android System WebView atualizado."
        else->"O YouTube não conseguiu reproduzir este vídeo (código $error)."
    }
    fun shouldRetry(error:Int)=error in setOf(-3,-2,-1,5,153)
}

