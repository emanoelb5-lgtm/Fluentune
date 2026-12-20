package com.b5.fluentune

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

@Composable
internal fun MusicHome(progress:Progress,store:MusicStore,lyricsStore:LyricsStore,onSong:(SongLesson)->Unit,onCustom:(SavedVideo)->Unit,studio:@Composable ()->Unit) {
    var mode by remember{mutableIntStateOf(0)}
    var filter by remember{mutableStateOf("Todas")}
    var imported by remember{mutableStateOf(store.videos())}
    var showImport by remember{mutableStateOf(false)}
    var input by remember{mutableStateOf("")}
    var title by remember{mutableStateOf("")}
    var invalid by remember{mutableStateOf(false)}
    var deleting by remember{mutableStateOf<SavedVideo?>(null)}
    Column(Modifier.fillMaxSize()){
        Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=9.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
            FilterChip(selected=mode==0,onClick={mode=0},label={Text("Músicas")},leadingIcon={Icon(Icons.Rounded.MusicNote,null)},modifier=Modifier.weight(1f))
            FilterChip(selected=mode==1,onClick={mode=1},label={Text("Estúdio de voz")},leadingIcon={Icon(Icons.Rounded.Headphones,null)},modifier=Modifier.weight(1f))
        }
        if(mode==1){studio();return@Column}
        Page {
            Header("Inglês pela letra","Ouça a gravação, acompanhe a letra e aprenda o inglês que realmente é cantado.")
            Tile(color=Color(0xFF314B36)){
                Pill("MÚSICA • ${SongCatalog.songs.size+TraditionalSongs.videos.size} FAIXAS")
                Text("Sua música é a sua aula.",fontSize=27.sp,fontWeight=FontWeight.ExtraBold)
                Text("Acompanhe letras sincronizadas, traduza linhas e treine lacunas, ditados e trechos da gravação.",color=Foreground,lineHeight=22.sp)
                Primary("Estudar uma música do YouTube",{input="";title="";invalid=false;showImport=true},icon=Icons.Rounded.Add)
            }
            val documents=lyricsStore.documents()
            val due=documents.sumOf{LyricsEngine.session(it,null,progress.reviews,progress.day,6000,true).size}
            Tile {
                Text("Minha biblioteca de letras",fontWeight=FontWeight.Bold,fontSize=18.sp)
                Text("${documents.size} letras locais • $due revisões pendentes",color=Muted)
                documents.take(8).forEach { doc->
                    Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth().clickable{
                        val official=SongCatalog.songs.firstOrNull{it.videoId==doc.videoId}
                        if(official!=null)onSong(official)else onCustom(SavedVideo(doc.videoId,doc.title))
                    }.padding(vertical=8.dp)){
                        Icon(Icons.Rounded.MusicNote,null,tint=Lime);Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)){Text(doc.title,fontWeight=FontWeight.Medium);Text("${doc.lines.size} linhas • ${doc.timedCount} marcadas",color=Muted,fontSize=12.sp)}
                        Icon(Icons.Rounded.ChevronRight,null,tint=Muted)
                    }
                }
            }
            SectionTitle("Letras tradicionais incluídas")
            TraditionalSongs.videos.forEach{item->
                Tile(onClick={onCustom(item)}){
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        IconBox(Icons.Rounded.LibraryMusic,Color(0xFFFFCE85),54)
                        Column(Modifier.weight(1f)){Text(item.title,fontWeight=FontWeight.Bold,fontSize=16.sp);Text("Letra histórica bilíngue • marcar tempos da gravação",color=Muted,fontSize=12.sp,lineHeight=18.sp)}
                        Icon(Icons.Rounded.ChevronRight,null,tint=Muted)
                    }
                }
            }
            SectionTitle("Músicas populares")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                listOf("Todas","A1","A2","B1","B2","C1","C2").forEach{code->
                    FilterChip(selected=filter==code,onClick={filter=code},label={Text(code)})
                }
            }
            val songs=SongCatalog.songs.filter{filter=="Todas"||it.level==filter}
            songs.forEach{song->
                val color=Color(Curriculum.levels.first{it.code==song.level}.color)
                Tile(onClick={onSong(song)}){
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)){
                        IconBox(Icons.Rounded.MusicNote,color,60)
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                            Text(song.title,fontSize=18.sp,fontWeight=FontWeight.Bold,lineHeight=22.sp)
                            Text(song.artist,color=Muted,fontSize=13.sp)
                            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Pill(song.level,color);Pill(song.genre,SoftBlue)}
                            val doc=lyricsStore.load(song.videoId)
                            Text(if(doc==null)"Adicionar letra/LRC" else "${doc.lines.size} linhas • ${doc.timedCount} marcadas",color=if(doc==null)Muted else Lime,fontSize=12.sp)
                            progress.songScores[song.id]?.let{Text("Melhor resultado: $it%",color=Lime,fontSize=12.sp)}
                        }
                        Icon(Icons.Rounded.ChevronRight,null,tint=Muted)
                    }
                }
            }
            if(imported.isNotEmpty()){
                SectionTitle("Minhas músicas")
                imported.forEach { item ->
                    Tile {
                        Row(verticalAlignment=Alignment.CenterVertically){
                            IconBox(Icons.Rounded.PlayCircle,SoftBlue)
                            Column(Modifier.weight(1f).padding(start=12.dp)){
                                Text(item.title,fontWeight=FontWeight.Bold)
                                Text("Estudo com letra e vídeo",color=Muted,fontSize=13.sp)
                            }
                            IconButton(onClick={deleting=item}){Icon(Icons.Rounded.DeleteOutline,"Remover")}
                        }
                        OutlinedButton(onClick={onCustom(item)},modifier=Modifier.fillMaxWidth()){Text("Abrir sessão")}
                    }
                }
            }
            Text("Os vídeos são reproduzidos pelo player oficial do YouTube e exigem internet. A disponibilidade, anúncios e legendas dependem da plataforma e de cada titular.",color=Muted,fontSize=12.sp,lineHeight=18.sp)
        }
    }
    if(showImport)AlertDialog(
        onDismissRequest={showImport=false},title={Text("Estudar uma música")},
        text={Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text("Cole um link público do YouTube. Na próxima tela, importe sua letra LRC ou TXT para gerar exercícios reais sobre os trechos cantados.")
            OutlinedTextField(value=input,onValueChange={input=it;invalid=false},label={Text("Link do vídeo")},isError=invalid,supportingText={if(invalid)Text("Use um link válido do YouTube.")},singleLine=true)
            OutlinedTextField(value=title,onValueChange={title=it.take(80)},label={Text("Nome da música (opcional)")},singleLine=true)
        }},
        confirmButton={TextButton(onClick={
            val id=youtubeVideoId(input)
            if(id==null)invalid=true else{
                store.saveVideo(id,title);imported=store.videos();showImport=false
                onCustom(SavedVideo(id,title.ifBlank{"Minha música"}))
            }
        }){Text("Adicionar")}},dismissButton={TextButton(onClick={showImport=false}){Text("Cancelar")}})
    deleting?.let{item->AlertDialog(onDismissRequest={deleting=null},title={Text("Remover música?")},text={Text("O vídeo, as anotações e a letra local serão removidos da biblioteca.")},confirmButton={TextButton(onClick={store.remove(item.videoId);lyricsStore.delete(item.videoId);imported=store.videos();deleting=null}){Text("Remover")}},dismissButton={TextButton(onClick={deleting=null}){Text("Cancelar")}})}
}

@Composable
internal fun MusicDetail(song:SongLesson?,custom:SavedVideo?,store:MusicStore,ready:Boolean,say:(String,Boolean)->Unit,openVideo:(String)->Unit,onBack:()->Unit,onPractice:(SongLesson)->Unit) {
    val id=song?.videoId?:custom?.videoId?:return
    val title=song?.title?:custom?.title.orEmpty()
    var step by remember(id){mutableIntStateOf(0)}
    var playerVisible by remember(id){mutableStateOf(false)}
    var note by remember(id){mutableStateOf(store.note(id))}
    var saved by remember(id){mutableStateOf(false)}
    Scaffold(containerColor=Ink,topBar={TopBar("Aula musical",onBack)},bottomBar={
        Column(Modifier.fillMaxWidth().background(Panel).padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            if(step>0)TextButton(onClick={step--},modifier=Modifier.fillMaxWidth()){Text("Etapa anterior",color=Muted)}
            Primary(when(step){0->"Avançar para o vocabulário";1->"Avançar para a produção";else->if(song!=null)"Praticar • 8 exercícios" else "Salvar diário e concluir"},{
                if(step<2){step++;playerVisible=false}
                else{store.saveNote(id,note);if(song!=null)onPractice(song) else onBack()}
            })
        }
    }){pad->
        key(step){
            Column(Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
                ProgressLine((step+1)/3f,SoftBlue)
                Pill("ETAPA ${step+1} DE 3",SoftBlue)
                Header(title,song?.let{"${it.artist} • ${it.genre} • ${it.level}"}?:"Vídeo da sua biblioteca")
                if(step<2){
                    if(playerVisible) {
                        YoutubeEmbed(id)
                        OutlinedButton(onClick={playerVisible=false},modifier=Modifier.fillMaxWidth()){Text("Fechar player")}
                    } else Tile(color=Color(0xFF273C43)){
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            IconBox(Icons.Rounded.PlayCircle,Coral,60)
                            Column(Modifier.weight(1f)){Text("Ouvir no player oficial",fontWeight=FontWeight.Bold,fontSize=18.sp);Text("O vídeo carrega com internet.",fontSize=13.sp,color=Muted)}
                        }
                        Primary("Carregar vídeo",{playerVisible=true},icon=Icons.Rounded.PlayArrow)
                    }
                    TextButton(onClick={openVideo(id)},modifier=Modifier.fillMaxWidth()){Icon(Icons.Rounded.OpenInNew,null,Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text("Abrir no YouTube se não reproduzir")}
                }
                when(step){
                    0->{
                        Tile{
                            Text("Escuta global",fontWeight=FontWeight.Bold,fontSize=21.sp)
                            Text(song?.mission?:"Escute uma vez sem ler legendas. Tente identificar o gênero, a emoção e a ideia principal. Não se preocupe em entender todas as palavras.",lineHeight=23.sp)
                            Text("Sua missão: tente descrever o assunto da música em uma frase, em português ou inglês.",color=SoftBlue,lineHeight=20.sp)
                        }
                    }
                    1->{
                        if(song!=null){
                            Text("Vocabulário temático",fontSize=22.sp,fontWeight=FontWeight.Bold)
                            Text("Os termos são relacionados ao assunto da música; não são uma transcrição dos versos. Pause o vídeo antes de ouvir a pronúncia.",color=Muted,fontSize=14.sp,lineHeight=20.sp)
                            song.words.forEach{word->
                                var revealed by remember(word){mutableStateOf(false)}
                                Tile{
                                    Row(verticalAlignment=Alignment.CenterVertically){
                                        Column(Modifier.weight(1f)){
                                            Text(word.word,fontWeight=FontWeight.Bold,fontSize=24.sp)
                                            if(revealed)Text(word.meaning,color=Muted)
                                            TextButton(onClick={revealed=!revealed},contentPadding=PaddingValues(0.dp)){Text(if(revealed)"Ocultar significado" else "Revelar significado")}
                                        }
                                        IconButton(onClick={say(word.word,true)},enabled=ready){Icon(Icons.Rounded.VolumeUp,"Ouvir",tint=Lime)}
                                    }
                                }
                            }
                        }
                        Tile{
                            Text("Escuta focada e repetição",fontWeight=FontWeight.Bold,fontSize=20.sp)
                            Text("Volte ao vídeo. Ative as legendas oficiais quando disponíveis, compare o que ouviu e repita pequenos trechos em voz alta, imitando a cadência.",lineHeight=22.sp)
                            Text("Selecione três palavras que você quer usar em outras situações.",color=Muted,lineHeight=21.sp)
                        }
                    }
                    else->{
                        if(song!=null){
                            Tile{
                                Pill("FRASE ORIGINAL DO FLUENTUNE")
                                Text(song.sample.en,fontSize=22.sp,fontWeight=FontWeight.Bold,lineHeight=29.sp)
                                Text(song.sample.pt,color=Muted)
                                OutlinedButton(onClick={say(song.sample.en,false)},enabled=ready,modifier=Modifier.fillMaxWidth()){Icon(Icons.Rounded.VolumeUp,null);Spacer(Modifier.width(8.dp));Text("Ouvir e repetir")}
                            }
                        }
                        Tile{
                            Text("Diário de aprendizagem",fontSize=20.sp,fontWeight=FontWeight.Bold)
                            Text("Escreva a ideia principal, palavras novas e uma frase sua em inglês. As anotações ficam apenas neste aparelho.",color=Muted,lineHeight=21.sp)
                            OutlinedTextField(value=note,onValueChange={note=it.take(4000);saved=false},modifier=Modifier.fillMaxWidth(),label={Text("Minhas palavras e frase")},placeholder={Text("Tema: …\nPalavra: …\nMinha frase: …")},minLines=5)
                            OutlinedButton(onClick={store.saveNote(id,note);saved=true},modifier=Modifier.fillMaxWidth()){Text(if(saved)"Diário salvo" else "Salvar anotação")}
                            Text("Use suas próprias frases. Não é necessário copiar a letra.",color=Muted,fontSize=12.sp)
                        }
                        if(song==null)Text("Esta sessão é um diário de estudo; a correção automática está disponível nas músicas preparadas da biblioteca.",color=Muted,fontSize=13.sp,lineHeight=19.sp)
                    }
                }
            }
        }
    }
}

/** OS WebView, no JavaScript bridge or audio download. Only validated video IDs are accepted. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YoutubeEmbed(rawId:String) {
    val id=youtubeVideoId(rawId)?:return
    val context=LocalContext.current
    val lifecycle=(context as? ComponentActivity)?.lifecycle
    var failed by remember(id){mutableStateOf(false)}
    val referer="https://"+context.packageName
    val url="https://www.youtube.com/embed/$id?playsinline=1&rel=0&cc_load_policy=1"
    val view=remember(id){
        WebView(context).apply{
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.javaScriptEnabled=true
            settings.domStorageEnabled=true
            settings.mediaPlaybackRequiresUserGesture=true
            settings.allowFileAccess=false
            settings.allowContentAccess=false
            settings.mixedContentMode=android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webChromeClient=WebChromeClient()
            webViewClient=object:WebViewClient(){
                override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest):Boolean {
                    if(!request.isForMainFrame)return false
                    val u=request.url
                    // Video/player navigation stays in the official player. External viewing uses the app button.
                    return u.scheme!="https" || u.host !in setOf("www.youtube.com","youtube.com","m.youtube.com")
                }
                override fun onReceivedError(view:WebView,request:WebResourceRequest,error:android.webkit.WebResourceError){
                    if(request.isForMainFrame)failed=true
                }
            }
            loadUrl(url,mapOf("Referer" to referer))
        }
    }
    DisposableEffect(view,lifecycle){
        val observer=LifecycleEventObserver{_,event->
            when(event){
                Lifecycle.Event.ON_STOP->{view.onPause();view.stopLoading();view.loadUrl("about:blank")}
                Lifecycle.Event.ON_START->{view.onResume();if(view.url=="about:blank")view.loadUrl(url,mapOf("Referer" to referer))}
                else->Unit
            }
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer);view.stopLoading();view.onPause();view.destroy() }
    }
    AndroidView(factory={view},modifier=Modifier.fillMaxWidth().height(235.dp).clip(RoundedCornerShape(14.dp)))
    if(failed)Text("Não foi possível carregar o player. Verifique a conexão ou abra o vídeo no YouTube.",color=Coral,fontSize=13.sp)
}
