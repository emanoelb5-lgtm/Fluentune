package com.b5.fluentune

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private fun clock(ms:Long)=String.format(Locale.ROOT,"%02d:%02d",ms/60000,(ms/1000)%60)
private suspend fun translateLines(lines:List<LyricLine>,onCount:(Int)->Unit):List<LyricLine> {
    val client=Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(TranslateLanguage.ENGLISH).setTargetLanguage(TranslateLanguage.PORTUGUESE).build())
    return try{
        withContext(Dispatchers.IO){
            Tasks.await(client.downloadModelIfNeeded(DownloadConditions.Builder().build()),180,java.util.concurrent.TimeUnit.SECONDS)
            val cache=mutableMapOf<String,String>()
            lines.mapIndexed{i,line->
                val translated=if(line.translation.isNotBlank())line else {
                    val pt=cache.getOrPut(line.text){Tasks.await(client.translate(line.text),30,java.util.concurrent.TimeUnit.SECONDS)}
                    line.copy(translation=pt,autoTranslation=true)
                }
                withContext(Dispatchers.Main){onCount(i+1)}
                translated
            }
        }
    }finally{client.close()}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LyricsLab(
    videoId:String,title:String,artist:String,store:LyricsStore,progress:Progress,onRecord:(List<Question>,List<Boolean?>)->Int,
    openVideo:(String)->Unit,onBack:()->Unit,onTheme:(()->Unit)?=null
) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val controller=remember(videoId){LyricsController()}
    var document by remember(videoId){mutableStateOf(store.load(videoId)?:TraditionalSongs.template(videoId,title)?:LyricsDocument(videoId,title,emptyList()))}
    var selected by remember { mutableIntStateOf(0) }
    var mode by remember {mutableIntStateOf(0)}
    var follow by remember {mutableStateOf(true)}
    var translate by remember {mutableStateOf(true)}
    var repeat by remember {mutableStateOf(false)}
    var showImport by remember {mutableStateOf(false)}
    var showSearch by remember {mutableStateOf(false)}
    var text by remember {mutableStateOf("")}
    var status by remember {mutableStateOf("")}
    var translateRunning by remember {mutableStateOf(false)}
    var translatedCount by remember {mutableIntStateOf(0)}
    var editor by remember {mutableIntStateOf(-1)}
    var editTranslation by remember {mutableStateOf("")}
    val badge=remember{try{context.assets.open("google_translate_badge.png").use{BitmapFactory.decodeStream(it)?.asImageBitmap()}}catch(_:Exception){null}}
    val list=rememberLazyListState()
    var quiz by remember {mutableStateOf<List<LyricExercise>>(emptyList())}
    var quizIndex by remember {mutableIntStateOf(0)}
    var answer by remember {mutableStateOf("")}
    var tokensSelected by remember {mutableStateOf<List<Int>>(emptyList())}
    var checked by remember {mutableStateOf(false)}
    var wasRight by remember {mutableStateOf(false)}
    var answers by remember {mutableStateOf<List<Boolean?>>(emptyList())}
    var result by remember {mutableStateOf(false)}
    var earnedXp by remember {mutableIntStateOf(0)}
    val position=controller.playback.positionMs
    val highlight=document.activeIndex(position)
    val due=remember(document,progress.reviews,progress.day){LyricsEngine.session(document,null,progress.reviews,progress.day,limit=6000,dueOnly=true).size}
    val eligible=remember(document){LyricsEngine.questions(document)}
    fun persist(next:LyricsDocument){
        if(store.save(next)){document=next;status=""}
        else status="Não foi possível salvar as letras no aparelho."
    }
    fun importLyrics(raw:String,track:LyricsTrack?=null){
        val parsed=LyricsParser.parse(videoId,track?.title?:title,raw).copy(source=track?.let{"LRCLIB • ${it.id}"}?:document.source,referenceDurationMs=track?.durationMs?:document.referenceDurationMs,artist=track?.artist?:document.artist)
        if(parsed.lines.isEmpty()){status="Nenhuma linha de letra encontrada.";return}
        val merged=parsed.copy(lines=parsed.lines.map{line->
            if(document.lines.any{it.text==line.text&&it.translation==line.translation&&it.autoTranslation})line.copy(autoTranslation=true)else line
        })
        if(store.save(merged)){
            document=merged;selected=0;mode=if(merged.fullyTimed)0 else 1;showImport=false;showSearch=false
            status="Letra salva: ${merged.lines.size} linhas, ${merged.timedCount} marcadas."
        }else status="Não foi possível salvar a letra."
    }
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null){
            try{
                val content=context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use{reader->
                    val buf=CharArray(4096);val builder=StringBuilder()
                    while(builder.length<LyricsParser.MAX_CHARS){
                        val n=reader.read(buf,0,minOf(buf.size,LyricsParser.MAX_CHARS-builder.length));if(n<0)break
                        builder.append(buf,0,n)
                    }
                    builder.toString()
                }.orEmpty()
                if(content.isBlank())status="Arquivo vazio ou indisponível." else importLyrics(content)
            }catch(_:Exception){status="Não foi possível ler o arquivo LRC/TXT."}
        }
    }
    fun start(which:LyricMode?,dueOnly:Boolean=false){
        val questions=LyricsEngine.session(document,which,progress.reviews,progress.day,12,dueOnly)
        if(questions.isEmpty()){status=if(dueOnly)"Nenhuma revisão pendente nesta letra." else "Não há trechos suficientes para esse exercício. Adicione mais linhas ou traduções.";return}
        controller.pause();store.save(document);quiz=questions;quizIndex=0;answer="";tokensSelected=emptyList();checked=false;answers=emptyList();result=false;earnedXp=0;mode=2;status=""
    }
    fun advance(value:Boolean?){
        controller.pause()
        val updated=answers+listOf(value);answers=updated
        if(quizIndex==quiz.lastIndex){earnedXp=onRecord(quiz.map{it.q},updated);result=true}
        else{quizIndex++;checked=false;answer="";tokensSelected=emptyList();wasRight=false}
    }
    fun listenLine(i:Int){
        val line=document.lines.getOrNull(i)?:return
        val t=line.startMs
        if(t==null){status="Esta linha ainda não tem tempo. Marque-a no modo Sincronizar.";return}
        controller.playSegment(t,document.clipEnd(i,controller.playback.durationMs),repeat)
    }
    LaunchedEffect(videoId){if(document.lines.isNotEmpty()&&store.load(videoId)==null)store.save(document)}
    LaunchedEffect(highlight,follow,mode,document.lines.size){
        if(mode==0&&follow&&highlight in document.lines.indices&&!list.isScrollInProgress)list.animateScrollToItem(highlight)
    }
    LaunchedEffect(mode,selected){if(mode==1&&selected in document.lines.indices)list.animateScrollToItem(selected)}
    Scaffold(containerColor=Ink,topBar={
        Row(Modifier.fillMaxWidth().padding(horizontal=8.dp,vertical=3.dp),verticalAlignment=Alignment.CenterVertically){
            IconButton(onClick={controller.pause();onBack()}){Icon(Icons.Rounded.ArrowBack,"Voltar")}
            Column(Modifier.weight(1f)){
                Text(document.title.ifBlank{title},fontWeight=FontWeight.Bold,fontSize=18.sp,maxLines=1)
                Text("Fluentune • Aula com a letra",color=Muted,fontSize=12.sp)
            }
            IconButton(onClick={controller.pause();showSearch=true},enabled=!translateRunning){Icon(Icons.Rounded.Search,"Buscar letra em LRCLIB")}
            IconButton(onClick={controller.pause();text=LyricsParser.export(document);showImport=true},enabled=!translateRunning){Icon(Icons.Rounded.Edit,"Editar letra")}
        }
    }){pad->
        Column(Modifier.padding(pad).fillMaxSize().imePadding().padding(horizontal=12.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
            SynchronizedYoutubePlayer(videoId,controller)
            Row(verticalAlignment=Alignment.CenterVertically){
                Text(if(controller.playback.ready)"${clock(position)} / ${clock(controller.playback.durationMs)}" else "Player oficial",color=Muted,fontSize=12.sp,modifier=Modifier.weight(1f))
                TextButton(onClick={controller.pause();openVideo(videoId)},contentPadding=PaddingValues(4.dp)){Text("Abrir YouTube",fontSize=12.sp)}
            }
            if(controller.playback.error!=0)Text("Player indisponível (código ${controller.playback.error}). Tente outro vídeo autorizado para reprodução.",color=Coral,fontSize=13.sp,lineHeight=18.sp)
            if(document.lines.isEmpty()){
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
                    Tile{
                        Pill("AULA COM A LETRA",SoftBlue)
                        Text("Encontre a letra desta música",fontWeight=FontWeight.Bold,fontSize=23.sp)
                        Text("Busque pelo título e artista, selecione a versão sincronizada e estude com a gravação. O Fluentune cria exercícios a partir da letra encontrada.",color=Muted,lineHeight=21.sp)
                        Primary("Buscar letra sincronizada",{controller.pause();showSearch=true},icon=Icons.Rounded.Search)
                        OutlinedButton(onClick={controller.pause();picker.launch(arrayOf("text/*","application/octet-stream","*/*"))},modifier=Modifier.fillMaxWidth()){Text("Importar arquivo LRC ou TXT")}
                        OutlinedButton(onClick={text="";showImport=true},modifier=Modifier.fillMaxWidth()){Text("Colar letra")}
                        Text("Formato bilíngue: texto em inglês || tradução em português. O LRC pode conter tempos [mm:ss.xx]. Tudo fica no seu aparelho.",color=Muted,fontSize=12.sp)
                    }
                    if(onTheme!=null)OutlinedButton(onClick={controller.pause();onTheme()},modifier=Modifier.fillMaxWidth()){Text("Aula temática complementar")}
                    if(status.isNotEmpty())Text(status,color=SoftBlue,fontSize=13.sp)
                }
            }else{
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    listOf("Letra","Sincronizar","Exercícios").forEachIndexed{i,label->
                        FilterChip(selected=mode==i,onClick={controller.pause();mode=i;if(i==2){quiz=emptyList();result=false}},label={Text(label)},enabled=!translateRunning)
                    }
                    if(onTheme!=null)FilterChip(selected=false,onClick={controller.pause();onTheme()},label={Text("Tema")})
                }
                if(status.isNotBlank())Text(status,color=SoftBlue,fontSize=12.sp,maxLines=2)
                if(document.source.isNotBlank()&&mode==0){
                    val difference=controller.playback.durationMs>0&&document.referenceDurationMs>0&&kotlin.math.abs(controller.playback.durationMs-document.referenceDurationMs)>2500
                    Text("Fonte: ${document.source}"+if(difference)" • Duração diferente: confira a sincronização." else "",color=if(difference)Coral else Muted,fontSize=11.sp)
                }
                when(mode){
                    0,1->{
                        if(mode==0){
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                                FilterChip(selected=translate,onClick={translate=!translate},label={Text("Tradução")})
                                FilterChip(selected=follow,onClick={follow=!follow},label={Text("Acompanhar")})
                                FilterChip(selected=repeat,onClick={repeat=!repeat},label={Text("Loop")})
                            }
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                Text("${document.timedCount}/${document.lines.size} marcadas",color=Muted,fontSize=12.sp,modifier=Modifier.weight(1f))
                                TextButton(onClick={
                                    if(badge==null){status="Importe a tradução junto com a letra ou edite cada linha.";return@TextButton}
                                    controller.pause();translateRunning=true;translatedCount=0
                                    val initial=document
                                    scope.launch{
                                        try{
                                            val translated=translateLines(initial.lines){translatedCount=it}
                                            persist(initial.copy(lines=translated));translate=true;status="Tradução automática pronta. Revise expressões e sentidos figurados."
                                        }catch(_:Exception){status="Não foi possível baixar o modelo ou traduzir. Tente de novo com internet."}
                                        finally{translateRunning=false}
                                    }
                                },enabled=!translateRunning&&document.lines.any{it.translation.isBlank()}&&badge!=null){Text(if(translateRunning)"$translatedCount/${document.lines.size}" else "Traduzir com Google",fontSize=12.sp)}
                            }
                            if(translateRunning)LinearProgressIndicator(progress={translatedCount.toFloat()/document.lines.size},modifier=Modifier.fillMaxWidth(),color=Lime)
                            if(!document.fullyTimed)Text("Letra sem tempos completos: use Sincronizar para acompanhar o áudio desta versão.",color=Muted,fontSize=12.sp)
                        }else{
                            Text("Toque na linha que começa a ser cantada. Marque seu tempo com o vídeo tocando.",color=Muted,fontSize=13.sp,lineHeight=18.sp)
                            Row(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically){
                                OutlinedButton(onClick={
                                    val updated=document.mark(selected,position)
                                    if(updated!=null){persist(updated);if(selected<document.lines.lastIndex)selected++}
                                    else status="Este tempo está fora da sequência. Ajuste as linhas vizinhas."
                                },enabled=controller.playback.ready&&selected in document.lines.indices,modifier=Modifier.weight(1f)){Text("Marcar ${clock(position)}",fontWeight=FontWeight.Bold)}
                                IconButton(onClick={document.lines.getOrNull(selected)?.startMs?.let{t->document.mark(selected,(t-250).coerceAtLeast(0))?.let(::persist)}},enabled=document.lines.getOrNull(selected)?.startMs!=null){Text("−.25",fontSize=12.sp)}
                                IconButton(onClick={document.lines.getOrNull(selected)?.startMs?.let{t->document.mark(selected,t+250)?.let(::persist)}},enabled=document.lines.getOrNull(selected)?.startMs!=null){Text("+.25",fontSize=12.sp)}
                            }
                            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                TextButton(onClick={persist(document.shift(-500))}){Text("Todas −0,5s",fontSize=12.sp)}
                                TextButton(onClick={persist(document.shift(500))}){Text("Todas +0,5s",fontSize=12.sp)}
                                TextButton(onClick={persist(document.copy(lines=document.lines.mapIndexed{i,l->if(i==selected)l.copy(startMs=null)else l}))}){Text("Limpar marca",fontSize=12.sp)}
                            }
                        }
                        LazyColumn(state=list,modifier=Modifier.weight(1f).fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(7.dp),contentPadding=PaddingValues(bottom=12.dp)){
                            itemsIndexed(document.lines){i,line->
                                val active=if(mode==0)i==highlight else i==selected
                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if(active)Color(0xFF324B32)else Panel).border(if(active)1.5.dp else 0.dp,if(active)Lime else Panel,RoundedCornerShape(16.dp)).clickable{
                                    selected=i;if(mode==0&&line.startMs!=null)listenLine(i)
                                }.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)){
                                        if(mode==1||line.startMs!=null)Text(line.startMs?.let{clock(it)}?:"Sem tempo",fontSize=11.sp,color=if(active)Lime else Muted)
                                        Text(line.text,fontSize=if(active)21.sp else 18.sp,fontWeight=if(active)FontWeight.Bold else FontWeight.Medium,color=if(active)Lime else Foreground,lineHeight=25.sp)
                                        if(translate&&line.translation.isNotBlank()){
                                            Text(line.translation,color=Muted,fontSize=14.sp,lineHeight=20.sp)
                                            if(line.autoTranslation)GoogleBadge(badge)
                                        }
                                    }
                                    if(mode==0)IconButton(onClick={editor=i;editTranslation=line.translation},enabled=!translateRunning){Icon(Icons.Rounded.Translate,"Editar tradução",tint=Muted)}
                                    else if(line.startMs!=null)Icon(Icons.Rounded.CheckCircle,"Tempo marcado",tint=Lime,modifier=Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                    else->{
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
                            if(quiz.isEmpty()){
                                Tile{
                                    Text("Treino com sua música",fontSize=22.sp,fontWeight=FontWeight.Bold)
                                    Text("${eligible.size} atividades geradas a partir desta letra. O player usa os tempos das linhas para reproduzir os trechos reais.",color=Muted,lineHeight=21.sp)
                                    Primary("Treino misto • até 12 questões",{start(null)},icon=Icons.Rounded.PlayArrow)
                                    if(due>0)OutlinedButton(onClick={start(null,true)},modifier=Modifier.fillMaxWidth()){Text("Revisar $due questões pendentes")}
                                    LyricMode.entries.forEach{kind->
                                        val count=eligible.count{it.mode==kind}
                                        OutlinedButton(onClick={start(kind)},enabled=count>0,modifier=Modifier.fillMaxWidth()){Text("${kind.label} • $count")}
                                    }
                                    if(!document.fullyTimed)Text("Sincronize a letra para habilitar ditados e repetição de trechos.",color=Muted,fontSize=12.sp)
                                }
                            }else if(result){
                                val right=answers.count{it==true}
                                Tile{
                                    Text("Sessão concluída",fontWeight=FontWeight.Bold,fontSize=24.sp)
                                    Text("$right/${quiz.size} acertos",fontSize=28.sp,color=Lime,fontWeight=FontWeight.ExtraBold)
                                    ProgressLine(right.toFloat()/quiz.size)
                                    Text("+$earnedXp XP · Os erros ficam disponíveis para revisão.",color=Muted)
                                    Primary("Continuar estudando",{quiz=emptyList();result=false})
                                }
                            }else{
                                val e=quiz[quizIndex];val q=e.q;val line=document.lines[e.index]
                                Pill("${quizIndex+1}/${quiz.size} · ${e.mode.label}")
                                ProgressLine((quizIndex+1).toFloat()/quiz.size,SoftBlue)
                                Text(q.prompt,fontSize=22.sp,fontWeight=FontWeight.Bold,lineHeight=27.sp)
                                if(line.startMs!=null){
                                    Primary("Ouvir trecho original",{listenLine(e.index)},enabled=controller.playback.ready,icon=Icons.Rounded.Headphones)
                                }else Text("Linha não sincronizada. Use os controles do vídeo acima para escutar.",color=Muted,fontSize=12.sp)
                                FilterChip(selected=repeat,onClick={repeat=!repeat},label={Text("Repetir trecho em loop")})
                                Tile(color=Raised){
                                    Text(q.detail,fontSize=19.sp,lineHeight=25.sp,fontWeight=FontWeight.Medium)
                                    if((e.mode==LyricMode.MEANING||e.mode==LyricMode.ORDER)&&document.lines.any{it.autoTranslation})GoogleBadge(badge)
                                }
                                if(q.options.isNotEmpty()){
                                    q.options.forEach{option->
                                        val correctChoice=checked&&option==q.answer
                                        val picked=answer==option
                                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.dp,if(correctChoice||picked)Lime else Raised,RoundedCornerShape(12.dp)).background(if(picked)Raised else Panel).clickable(enabled=!checked){answer=option}.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
                                            Text(option,modifier=Modifier.weight(1f),fontSize=16.sp)
                                            if(correctChoice)Icon(Icons.Rounded.CheckCircle,null,tint=Lime)
                                        }
                                    }
                                }else if(e.mode==LyricMode.ORDER){
                                    val words=wordTokens(q.answer)
                                    Text(answer.ifBlank{"Toque nas palavras."},fontSize=20.sp,modifier=Modifier.padding(8.dp),color=if(answer.isBlank())Muted else Foreground)
                                    OutlinedButton(enabled=!checked&&tokensSelected.isNotEmpty(),onClick={tokensSelected=tokensSelected.dropLast(1);answer=tokensSelected.joinToString(" "){words[it]}}){Text("Desfazer")}
                                    val shuffled=remember(q.id){words.indices.shuffled(kotlin.random.Random(q.id.hashCode()))}
                                    FlowRow(horizontalArrangement=Arrangement.spacedBy(5.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                                        shuffled.forEach{i->OutlinedButton(enabled=!checked&&i !in tokensSelected,onClick={tokensSelected=tokensSelected+i;answer=tokensSelected.joinToString(" "){words[it]}},contentPadding=PaddingValues(horizontal=12.dp,vertical=6.dp)){Text(words[i])}}
                                    }
                                }else OutlinedTextField(value=answer,onValueChange={answer=it.take(500)},enabled=!checked,modifier=Modifier.fillMaxWidth(),label={Text("Sua resposta")},minLines=1)
                                if(checked){
                                    Tile{Text(if(wasRight)"Correto!" else "Compare com a letra",fontWeight=FontWeight.Bold,color=if(wasRight)Lime else Coral);Text(q.explanation, fontSize=16.sp)}
                                    Primary(if(quizIndex==quiz.lastIndex)"Ver resultado" else "Próxima",{advance(wasRight)})
                                }else{
                                    Primary("Verificar",{controller.pause();wasRight=correct(answer,q.answer);checked=true},enabled=answer.isNotBlank()&&(e.mode!=LyricMode.ORDER||tokensSelected.size==wordTokens(q.answer).size))
                                    TextButton(onClick={advance(null)},modifier=Modifier.fillMaxWidth()){Text("Pular")}
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
    if(showSearch)LyricsSearchDialog(document.title.ifBlank{title},document.artist.ifBlank{artist},controller.playback.durationMs,{track->importLyrics(track.raw,track)},onClose={showSearch=false})
    if(showImport)AlertDialog(onDismissRequest={showImport=false},title={Text("Editar / importar letra")},text={
        Column(verticalArrangement=Arrangement.spacedBy(9.dp)){
            Text("Cole texto ou LRC. Opcionalmente separe cada tradução com ||. As letras não são enviadas nem publicadas.",fontSize=13.sp)
            OutlinedTextField(value=text,onValueChange={text=it.take(LyricsParser.MAX_CHARS)},modifier=Modifier.fillMaxWidth(),minLines=5,maxLines=9,label={Text("Letra em inglês ou LRC")})
            OutlinedButton(onClick={showImport=false;picker.launch(arrayOf("text/*","application/octet-stream","*/*"))},modifier=Modifier.fillMaxWidth()){Text("Escolher arquivo no celular")}
        }
    },confirmButton={TextButton(onClick={importLyrics(text)}){Text("Salvar letra")}},dismissButton={TextButton(onClick={showImport=false}){Text("Cancelar")}})
    if(editor in document.lines.indices)AlertDialog(onDismissRequest={editor=-1},title={Text("Editar tradução")},text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(document.lines[editor].text,fontWeight=FontWeight.Bold)
            OutlinedTextField(value=editTranslation,onValueChange={editTranslation=it.take(500)},label={Text("Português")},minLines=2)
            if(document.lines[editor].autoTranslation)GoogleBadge(badge)
        }
    },confirmButton={TextButton(onClick={val i=editor;persist(document.copy(lines=document.lines.mapIndexed{j,l->if(j==i)l.copy(translation=editTranslation,autoTranslation=l.autoTranslation&&l.translation==editTranslation)else l}));editor=-1}){Text("Salvar")}},dismissButton={TextButton(onClick={editor=-1}){Text("Cancelar")}})
}

@Composable
private fun GoogleBadge(bitmap:ImageBitmap?) {
    if(bitmap!=null)Image(bitmap,contentDescription="Powered by Google Translate",modifier=Modifier.height(25.dp).widthIn(max=180.dp).background(Color.White,RoundedCornerShape(3.dp)).padding(3.dp),contentScale=ContentScale.Fit)
    else Text("Tradução automática pelo Google Translate",fontSize=11.sp,color=Muted)
}
