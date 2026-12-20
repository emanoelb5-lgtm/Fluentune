package com.b5.fluentune

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import org.json.JSONObject
import org.json.JSONTokener

data class Playback(val ready:Boolean=false,val positionMs:Long=0,val durationMs:Long=0,val state:Int=-1,val error:Int=0,val blocked:Boolean=false) {
    val playing get()=state==1
    val available get()=ready&&error==0
}

internal class LyricsController {
    var view:WebView?=null
        private set
    var playback by mutableStateOf(Playback())
        private set
    private var clipEndMs:Long?=null
    private var clipStartMs:Long?=null
    private var loop=false
    private var clipWaitForSeek=false
    private var seekGraceUntil=0L
    private var pollInFlight=false
    private var nativeError=0
    fun attach(target:WebView){view=target;playback=Playback();nativeError=0;pollInFlight=false;clearClip()}
    fun fail(code:Int){nativeError=code;playback=playback.copy(ready=false,error=code);clearClip()}
    fun poll() {
        val target=view?:return
        if(pollInFlight||nativeError!=0)return
        pollInFlight=true
        try{
            target.evaluateJavascript("window.ftSnapshot ? window.ftSnapshot() : null"){result->
                if(view!==target)return@evaluateJavascript
                pollInFlight=false
                if(nativeError!=0)return@evaluateJavascript
                try{
                    val value=JSONTokener(result?:"null").nextValue()
                    val j=if(value is JSONObject)value else if(value is String)JSONObject(value)else return@evaluateJavascript
                    val now=(j.optDouble("time",0.0)*1000).toLong().coerceAtLeast(0)
                    val error=j.optInt("error")
                    playback=Playback(j.optBoolean("ready")&&error==0,now,(j.optDouble("duration",0.0)*1000).toLong().coerceAtLeast(0),j.optInt("state",-1),error,j.optBoolean("blocked"))
                    val start=clipStartMs;val end=clipEndMs
                    if(start!=null&&end!=null&&playback.playing&&playback.available){
                        if(clipWaitForSeek&&(now>=start-1200&&now<end||SystemClock.elapsedRealtime()>=seekGraceUntil))clipWaitForSeek=false
                        if(!clipWaitForSeek&&now>=end){
                            if(loop){clipWaitForSeek=true;seekGraceUntil=SystemClock.elapsedRealtime()+1600;command("ftSeek(${start/1000.0}, true)")}
                            else{clearClip();command("ftPause()")}
                        }
                    }
                }catch(_:Exception){}
            }
        }catch(_:Exception){pollInFlight=false;fail(-3)}
    }
    private fun command(js:String){try{view?.evaluateJavascript("if(window.ftReady===true){window.$js;}",null)}catch(_:Exception){fail(-3)}}
    fun seek(ms:Long,play:Boolean=true){if(!playback.available)return;clearClip();command("ftSeek(${ms.coerceAtLeast(0)/1000.0}, $play)")}
    fun playSegment(start:Long,end:Long?,repeat:Boolean){
        if(!playback.available)return
        clipStartMs=start;clipEndMs=end?.takeIf{it>start};loop=repeat&&clipEndMs!=null;clipWaitForSeek=clipEndMs!=null;seekGraceUntil=SystemClock.elapsedRealtime()+1600
        command("ftSeek(${start/1000.0}, true)")
    }
    fun play(){clearClip();if(playback.available)command("ftPlay()")}
    fun pause(){clearClip();if(playback.available)command("ftPause()")}
    fun clearClip(){clipStartMs=null;clipEndMs=null;loop=false;clipWaitForSeek=false}
    fun detach(target:WebView){if(view===target){view=null;pollInFlight=false;clearClip();playback=Playback();nativeError=0}}
}

/** Official IFrame API. Explicit iframe referer policy and application origin; player remains visible. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun SynchronizedYoutubePlayer(videoId:String,controller:LyricsController){
    val id=youtubeVideoId(videoId)?:return
    val context=LocalContext.current
    val lifecycle=(context as? ComponentActivity)?.lifecycle
    val origin="https://"+context.packageName
    var attempt by remember(id){mutableIntStateOf(0)}
    val html=remember(id,origin){"""
<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="referrer" content="strict-origin-when-cross-origin">
<style>html,body{margin:0;padding:0;width:100%;height:100%;background:#000;overflow:hidden}iframe{display:block;width:100%;height:100%;border:0}</style>
</head><body>
<iframe id="ftplayer" title="YouTube video" src="https://www.youtube.com/embed/$id?enablejsapi=1&amp;origin=${Uri.encode(origin)}&amp;playsinline=1&amp;controls=1&amp;rel=0&amp;autoplay=0" referrerpolicy="strict-origin-when-cross-origin" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"></iframe>
<script>
var player=null, ftReady=false, ftError=0, ftBlocked=false;
function onYouTubeIframeAPIReady(){
  try {
    player=new YT.Player('ftplayer',{events:{
      onReady:function(){ftReady=true;ftError=0;},
      onError:function(e){ftError=e.data;},
      onAutoplayBlocked:function(){ftBlocked=true;},
      onStateChange:function(e){if(e.data===1)ftBlocked=false;}
    }});
  } catch(e){ftError=-2;}
}
function ftSnapshot(){try{return JSON.stringify({ready:ftReady,error:ftError,blocked:ftBlocked,time:ftReady?player.getCurrentTime():0,duration:ftReady?player.getDuration():0,state:ftReady?player.getPlayerState():-1});}catch(e){return JSON.stringify({ready:false,error:ftError,blocked:ftBlocked});}}
function ftSeek(sec,play){if(ftReady){ftBlocked=false;player.seekTo(sec,true);if(play)player.playVideo();}}
function ftPlay(){if(ftReady){ftBlocked=false;player.playVideo();}}
function ftPause(){if(ftReady){player.pauseVideo();}}
</script><script src="https://www.youtube.com/iframe_api" onerror="ftError=-2"></script></body></html>
""".trimIndent()}
    key(id,attempt){
        var dead by remember{mutableStateOf(false)}
        var active by remember{mutableStateOf(true)}
        var destroyed by remember{mutableStateOf(false)}
        val web=remember{
            WebView(context).apply{
                setBackgroundColor(android.graphics.Color.BLACK)
                settings.javaScriptEnabled=true
                settings.domStorageEnabled=true
                settings.allowContentAccess=false
                settings.allowFileAccess=false
                // A native button is an explicit user action. No automatic playback is requested.
                settings.mediaPlaybackRequiresUserGesture=false
                settings.mixedContentMode=android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                webChromeClient=WebChromeClient()
                webViewClient=object:WebViewClient(){
                    private fun critical(request:WebResourceRequest):Boolean{
                        val u=request.url
                        return request.isForMainFrame || (u.host=="www.youtube.com"&&(u.path=="/iframe_api"||u.path?.startsWith("/embed/")==true))
                    }
                    override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest):Boolean{
                        if(!request.isForMainFrame)return false
                        val u=request.url
                        if(u.scheme=="https"&&u.host==context.packageName)return false
                        if(u.scheme=="https"&&u.host in listOf("www.youtube.com","youtube.com","m.youtube.com","youtu.be")&&request.hasGesture()){
                            try{context.startActivity(Intent(Intent.ACTION_VIEW,u))}catch(_:Exception){}
                        }
                        return true
                    }
                    override fun onReceivedError(view:WebView,request:WebResourceRequest,error:WebResourceError){if(critical(request))controller.fail(-2)}
                    override fun onReceivedHttpError(view:WebView,request:WebResourceRequest,errorResponse:WebResourceResponse){if(critical(request)&&errorResponse.statusCode>=400)controller.fail(-2)}
                    override fun onRenderProcessGone(view:WebView,detail:android.webkit.RenderProcessGoneDetail):Boolean{
                        controller.fail(-3);dead=true
                        (view.parent as? android.view.ViewGroup)?.removeView(view)
                        view.destroy();destroyed=true
                        return true
                    }
                }
            }
        }
        DisposableEffect(web,lifecycle){
            controller.attach(web)
            web.loadDataWithBaseURL(origin+"/player.html",html,"text/html","UTF-8",null)
            val observer=LifecycleEventObserver{_,event->
                when(event){
                    Lifecycle.Event.ON_PAUSE->{active=false;controller.pause();if(!destroyed)web.onPause()}
                    Lifecycle.Event.ON_RESUME->{active=true;if(!destroyed)web.onResume()}
                    else->Unit
                }
            }
            lifecycle?.addObserver(observer)
            onDispose{
                lifecycle?.removeObserver(observer)
                if(!destroyed){controller.pause();web.stopLoading();web.onPause();web.destroy();destroyed=true}
                controller.detach(web)
            }
        }
        LaunchedEffect(web,active){
            if(active){
                val began=SystemClock.elapsedRealtime()
                while(true){
                    controller.poll()
                    if(!controller.playback.ready&&controller.playback.error==0&&SystemClock.elapsedRealtime()-began>22000){controller.fail(-1)}
                    delay(250)
                }
            }
        }
        if(!dead)AndroidView(factory={web},modifier=Modifier.fillMaxWidth().height(218.dp).clip(RoundedCornerShape(14.dp)).background(Color.Black))
        else Box(Modifier.fillMaxWidth().height(218.dp).clip(RoundedCornerShape(14.dp)).background(Color.Black),contentAlignment=Alignment.Center){Icon(Icons.Rounded.VideoLibrary,null,tint=Muted,modifier=Modifier.size(45.dp))}
        val p=controller.playback
        when{
            p.error!=0->Surface(color=Raised,shape=RoundedCornerShape(11.dp),modifier=Modifier.fillMaxWidth()){
                Row(Modifier.padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Icon(Icons.Rounded.ErrorOutline,null,tint=Coral,modifier=Modifier.size(22.dp))
                    Text(PlayerDiagnostics.message(p.error),fontSize=12.sp,color=Foreground,modifier=Modifier.weight(1f),lineHeight=16.sp)
                    if(PlayerDiagnostics.shouldRetry(p.error))IconButton(onClick={attempt++}){Icon(Icons.Rounded.Refresh,"Tentar novamente",tint=Lime)}
                }
            }
            !p.ready->Row(Modifier.fillMaxWidth().padding(horizontal=3.dp,vertical=2.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                CircularProgressIndicator(Modifier.size(16.dp),strokeWidth=2.dp,color=Lime)
                Text("Conectando ao player do YouTube…",color=Muted,fontSize=12.sp,modifier=Modifier.weight(1f))
                TextButton(onClick={attempt++},contentPadding=PaddingValues(3.dp)){Text("Tentar de novo",fontSize=11.sp)}
            }
        }
        if(p.available){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                FilledTonalButton(onClick={if(p.playing)controller.pause() else controller.play()},contentPadding=PaddingValues(horizontal=13.dp,vertical=4.dp),modifier=Modifier.heightIn(min=40.dp)){
                    Icon(if(p.playing)Icons.Rounded.Pause else Icons.Rounded.PlayArrow,null,Modifier.size(20.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if(p.playing)"Pausar no Fluentune" else "Reproduzir no Fluentune",fontSize=12.sp)
                }
                if(p.blocked)Text("Toque no vídeo para autorizar o áudio.",fontSize=11.sp,color=SoftBlue,modifier=Modifier.weight(1f))
                else Text(if(p.playing)"Reproduzindo" else "Player conectado",fontSize=11.sp,color=Muted,modifier=Modifier.weight(1f))
            }
        }
    }
}
