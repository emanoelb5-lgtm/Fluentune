package com.b5.fluentune

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import org.json.JSONObject
import org.json.JSONTokener

data class Playback(val ready:Boolean=false,val positionMs:Long=0,val durationMs:Long=0,val state:Int=-1,val error:Int=0) {
    val playing get()=state==1
}
internal class LyricsController {
    var view:WebView?=null
    var playback by mutableStateOf(Playback())
        private set
    private var clipEndMs:Long?=null
    private var clipStartMs:Long?=null
    private var loop=false
    private var clipWaitForSeek=false
    private var seekGraceUntil=0L
    private var pollInFlight=false
    fun poll() {
        val target=view?:return
        if(pollInFlight)return
        pollInFlight=true
        target.evaluateJavascript("window.ftSnapshot ? window.ftSnapshot() : null"){result->
            pollInFlight=false
            if(view!==target)return@evaluateJavascript
            try{
                val value=JSONTokener(result?:"null").nextValue()
                val j=if(value is JSONObject)value else if(value is String)JSONObject(value)else return@evaluateJavascript
                val now=(j.optDouble("time",0.0)*1000).toLong().coerceAtLeast(0)
                playback=Playback(j.optBoolean("ready"),now,(j.optDouble("duration",0.0)*1000).toLong().coerceAtLeast(0),j.optInt("state",-1),j.optInt("error"))
                val start=clipStartMs;val end=clipEndMs
                if(start!=null&&end!=null&&playback.playing){
                    if(clipWaitForSeek&&(now>=start-1200&&now<end || android.os.SystemClock.elapsedRealtime()>=seekGraceUntil))clipWaitForSeek=false
                    if(!clipWaitForSeek&&now>=end){
                        if(loop){clipWaitForSeek=true;seekGraceUntil=android.os.SystemClock.elapsedRealtime()+1600;command("ftSeek(${start/1000.0}, true)")}
                        else {clearClip();command("ftPause()")}
                    }
                }
            }catch(_:Exception){}
        }
    }
    private fun command(js:String) { view?.evaluateJavascript("if(window.ftReady===true){window.$js;}",null) }
    fun seek(ms:Long,play:Boolean=true){clearClip();command("ftSeek(${ms.coerceAtLeast(0)/1000.0}, $play)")}
    fun playSegment(start:Long,end:Long?,repeat:Boolean){
        if(!playback.ready)return
        clipStartMs=start;clipEndMs=end?.takeIf{it>start};loop=repeat&&clipEndMs!=null;clipWaitForSeek=clipEndMs!=null;seekGraceUntil=android.os.SystemClock.elapsedRealtime()+1600
        command("ftSeek(${start/1000.0}, true)")
    }
    fun pause(){clearClip();command("ftPause()")}
    fun clearClip(){clipStartMs=null;clipEndMs=null;loop=false;clipWaitForSeek=false}
    fun detach(){view=null;pollInFlight=false;clearClip();playback=Playback()}
}

/** Standard YouTube IFrame API. The app reads ONLY player clock/state using documented methods. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun SynchronizedYoutubePlayer(videoId:String,controller:LyricsController) {
    val id=youtubeVideoId(videoId)?:return
    val context=LocalContext.current
    val lifecycle=(context as? ComponentActivity)?.lifecycle
    val origin="https://"+context.packageName
    val html=remember(id,origin){"""
<!doctype html><html><head><meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="referrer" content="strict-origin-when-cross-origin">
<style>html,body{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden}#player{width:100%;height:100%}</style>
</head><body><div id="player"></div><script>
var player, ftReady=false, ftError=0;
function onYouTubeIframeAPIReady(){
  player=new YT.Player('player',{width:'100%',height:'100%',videoId:'$id',
    playerVars:{autoplay:0,controls:1,playsinline:1,rel:0,enablejsapi:1,origin:'$origin'},
    events:{onReady:function(){ftReady=true;},onError:function(e){ftError=e.data;}}});
}
function ftSnapshot(){try{return JSON.stringify({ready:ftReady,error:ftError,time:ftReady?player.getCurrentTime():0,duration:ftReady?player.getDuration():0,state:ftReady?player.getPlayerState():-1});}catch(e){return '{"ready":false}';}}
function ftSeek(sec,play){if(ftReady){player.seekTo(sec,true);if(play)player.playVideo();}}
function ftPause(){if(ftReady){player.pauseVideo();}}
</script><script src="https://www.youtube.com/iframe_api"></script></body></html>
""".trimIndent()}
    val web=remember(id){
        WebView(context).apply{
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.javaScriptEnabled=true
            settings.domStorageEnabled=true
            settings.allowContentAccess=false
            settings.allowFileAccess=false
            settings.mediaPlaybackRequiresUserGesture=true
            settings.mixedContentMode=android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webChromeClient=WebChromeClient()
            webViewClient=object:WebViewClient(){
                override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest):Boolean {
                    if(!request.isForMainFrame)return false
                    val url=request.url
                    return url.scheme!="https"||url.host !in listOf("www.youtube.com","youtube.com","m.youtube.com",context.packageName)
                }
            }
            loadDataWithBaseURL(origin+"/",html,"text/html","UTF-8",null)
        }
    }
    DisposableEffect(web,lifecycle){
        controller.view=web
        val observer=LifecycleEventObserver{_,event->
            when(event){
                Lifecycle.Event.ON_PAUSE->{controller.pause();web.onPause()}
                Lifecycle.Event.ON_RESUME->web.onResume()
                else->Unit
            }
        }
        lifecycle?.addObserver(observer)
        onDispose{
            lifecycle?.removeObserver(observer)
            controller.pause();controller.detach()
            web.stopLoading();web.onPause();web.destroy()
        }
    }
    LaunchedEffect(web){while(true){controller.poll();delay(250)}}
    AndroidView(factory={web},modifier=Modifier.fillMaxWidth().height(222.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black))
}
