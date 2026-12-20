package com.b5.fluentune

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

internal val Ink = Color(0xFF0F1719)
internal val Panel = Color(0xFF182528)
internal val Raised = Color(0xFF233236)
internal val Foreground = Color(0xFFF3F5EF)
internal val Muted = Color(0xFFB1C1C0)
internal val Lime = Color(0xFFC6F56D)
internal val Coral = Color(0xFFFFA5A5)
internal val SoftBlue = Color(0xFF91C7FF)
internal val Round = RoundedCornerShape(24.dp)
private val Palette = darkColorScheme(primary=Lime,onPrimary=Ink,secondary=SoftBlue,background=Ink,onBackground=Foreground,surface=Panel,onSurface=Foreground,onSurfaceVariant=Muted,surfaceVariant=Raised,error=Coral)
private data class Session(val title:String,val questions:List<Question>,val lesson:Lesson?=null,val placement:Boolean=false,val songId:String?=null)
private data class Outcome(val xp:Int=0,val suggested:String?=null)

class MainActivity : ComponentActivity() {
    private var sharedVideo by mutableStateOf<String?>(null)
    private var tts:TextToSpeech?=null
    private var voiceReady by mutableStateOf(false)
    private val beatPlayer=BeatPlayer()
    private var beatPlaying by mutableStateOf(false)
    private var speechCallback:((String)->Unit)?=null
    private var speechExpected:String?=null
    private val speech = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val hypotheses=result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS).orEmpty()
        val expected=speechExpected
        val text=hypotheses.firstOrNull{expected!=null&&correct(it,expected)}?:hypotheses.firstOrNull()
        if (result.resultCode==RESULT_OK && !text.isNullOrBlank()) speechCallback?.invoke(text)
        else Toast.makeText(this,"Nenhuma transcrição recebida. Tente novamente.",Toast.LENGTH_SHORT).show()
        speechCallback=null;speechExpected=null
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if(savedInstanceState==null)receiveShare(intent)
        window.statusBarColor=0xFF0F1719.toInt()
        window.navigationBarColor=0xFF0F1719.toInt()
        tts=TextToSpeech(this) { status ->
            if (status==TextToSpeech.SUCCESS) {
                val available=tts?.setLanguage(Locale.US) ?: TextToSpeech.LANG_NOT_SUPPORTED
                voiceReady=available>=TextToSpeech.LANG_AVAILABLE
            }
        }
        val store=ProgressStore(this)
        val musicStore=MusicStore(this)
        val lyricsStore=LyricsStore(this)
        val tasteStore=MusicTasteStore(this)
        setContent {
            MaterialTheme(colorScheme=Palette) {
                Fluentune(store, musicStore, lyricsStore, tasteStore, sharedVideo, {sharedVideo=null}, voiceReady, ::say, ::listen, ::openVideo, ::openYouTubeSearch, beatPlaying, ::toggleBeat, ::stopBeat)
            }
        }
    }
    override fun onNewIntent(intent:Intent) {
        super.onNewIntent(intent);setIntent(intent);receiveShare(intent)
    }
    private fun receiveShare(intent:Intent?) {
        if(intent?.action==Intent.ACTION_SEND){
            val id=YouTubeIntegration.sharedId(intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty())
            if(id!=null)sharedVideo=id else Toast.makeText(this,"Compartilhe um link de vídeo do YouTube.",Toast.LENGTH_SHORT).show()
        }
    }
    private fun openYouTubeSearch(query:String){
        try{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(YouTubeIntegration.searchUrl(query))).putExtra(Intent.EXTRA_REFERRER,Uri.parse("android-app://"+packageName)))}
        catch(_:Exception){Toast.makeText(this,"Não foi possível abrir a busca do YouTube.",Toast.LENGTH_SHORT).show()}
    }
    private fun say(text:String, slow:Boolean=false) {
        if(!voiceReady) { Toast.makeText(this,"Instale ou habilite uma voz de inglês nas configurações do Android.",Toast.LENGTH_LONG).show(); return }
        tts?.setSpeechRate(if(slow) 0.72f else 0.92f)
        tts?.speak(text,TextToSpeech.QUEUE_FLUSH,null,"fluentune")
    }
    private fun listen(expected:String,callback:(String)->Unit) {
        try {
            speechCallback=callback;speechExpected=expected
            speech.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-US")
                putExtra(RecognizerIntent.EXTRA_PROMPT,"Speak in English")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,3)
            })
        } catch (_:Exception) {
            speechCallback=null;speechExpected=null
            Toast.makeText(this,"Reconhecimento de voz indisponível neste aparelho.",Toast.LENGTH_LONG).show()
        }
    }
    private fun openVideo(id:String) {
        if(youtubeVideoId(id)!=id)return
        try { startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://www.youtube.com/watch?v="+id))) }
        catch (_:Exception) { Toast.makeText(this,"Não foi possível abrir o YouTube.",Toast.LENGTH_SHORT).show() }
    }
    private fun toggleBeat() {
        if(beatPlaying) stopBeat() else {
            beatPlaying=beatPlayer.start()
            if(!beatPlaying) Toast.makeText(this,"Não foi possível iniciar o áudio.",Toast.LENGTH_SHORT).show()
        }
    }
    private fun stopBeat() { beatPlayer.stop();beatPlaying=false }
    override fun onStop() { stopBeat();tts?.stop();super.onStop() }
    override fun onDestroy() { stopBeat();tts?.stop(); tts?.shutdown(); super.onDestroy() }
}

@Composable
private fun Fluentune(store:ProgressStore,musicStore:MusicStore,lyricsStore:LyricsStore,tasteStore:MusicTasteStore,sharedId:String?,onShareHandled:()->Unit, voiceReady:Boolean, say:(String,Boolean)->Unit, listen:(String,(String)->Unit)->Unit, openVideo:(String)->Unit,openYouTubeSearch:(String)->Unit,beatPlaying:Boolean,toggleBeat:()->Unit,stopBeat:()->Unit) {
    var progress by remember { mutableStateOf(store.load()) }
    var taste by remember {mutableStateOf(tasteStore.load())}
    var launching by rememberSaveable {mutableStateOf(true)}
    var editingTaste by rememberSaveable {mutableStateOf(false)}
    var sharedImport by rememberSaveable {mutableStateOf<String?>(null)}
    var tab by remember { mutableIntStateOf(2) }
    var level by remember { mutableStateOf(progress.level) }
    var selected by remember { mutableStateOf<Lesson?>(null) }
    var session by remember { mutableStateOf<Session?>(null) }
    var selectedSong by remember { mutableStateOf<SongLesson?>(null) }
    var selectedCustom by remember { mutableStateOf<SavedVideo?>(null) }
    var themeMode by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    fun update(p:Progress) { progress=p; store.save(p) }
    fun startLesson(l:Lesson) { selected=l; if(progress.level!=l.level){level=l.level;update(progress.copy(level=l.level))} }
    fun closeMusic(){selectedSong=null;selectedCustom=null;themeMode=false}
    if(launching){LaunchTransition{launching=false};return}
    if(!taste.completed||editingTaste){
        Onboarding(taste,progress,editing=editingTaste,onExit={editingTaste=false},onDone={newTaste,newLevel,newGoal->
            taste=newTaste;tasteStore.save(newTaste);level=newLevel
            if(newLevel!=progress.level||newGoal!=progress.goal)update(progress.copy(level=newLevel,goal=newGoal))
            editingTaste=false
        })
        return
    }
    LaunchedEffect(sharedId){
        if(sharedId!=null){sharedImport=sharedId;onShareHandled()}
    }
    BackHandler(selected!=null || selectedSong!=null || selectedCustom!=null || session!=null || tab!=2) {
        if(session!=null) confirmExit=true else if(selected!=null) selected=null else if(selectedSong!=null || selectedCustom!=null){if(themeMode)themeMode=false else closeMusic()} else tab=2
    }
    if(confirmExit) AlertDialog(onDismissRequest={confirmExit=false},title={Text("Sair da prática?")},text={Text("Esta sessão ainda não foi concluída. O progresso anterior permanece salvo.")},confirmButton={TextButton(onClick={confirmExit=false;session=null}){Text("Sair")}},dismissButton={TextButton(onClick={confirmExit=false}){Text("Continuar")}})
    val active=session
    if(active!=null) {
        key(active) {
            Practice(active,voiceReady,say,listen,onClose={session=null;selected=null;closeMusic()},onExit={confirmExit=true}) { answers ->
                if(active.placement) {
                    val target=Curriculum.suggestedLevel(answers)
                    update(progress.copy(level=target)); level=target
                    Outcome(suggested=target)
                } else {
                    val oldXp=progress.xp
                    val new=progress.record(active.questions,answers,active.lesson,active.songId)
                    update(new)
                    Outcome(xp=new.xp-oldXp)
                }
            }
        }
    } else if(selected!=null) {
        val l=selected!!
        LessonDetail(l,voiceReady,say,onBack={selected=null},onStart={session=Session(l.title,Curriculum.questionsFor(l),l)})
    } else if(selectedSong!=null || selectedCustom!=null) {
        val song=selectedSong
        val custom=selectedCustom
        val id=song?.videoId?:custom!!.videoId
        val title=song?.title?:custom!!.title
        if(themeMode && song!=null) MusicDetail(song,null,musicStore,voiceReady,say,openVideo,onBack={themeMode=false},onPractice={track->session=Session(track.title,SongCatalog.questionsFor(track),songId=track.id)})
        else key(id) {
            LyricsLab(id,title,song?.artist?:custom?.artist.orEmpty(),lyricsStore,progress,onRecord={questions,answers->
                val oldXp=progress.xp
                val new=progress.record(questions,answers,null,songId=song?.id?:"YT-$id")
                update(new);new.xp-oldXp
            },openVideo=openVideo,onBack=::closeMusic,onTheme=if(song!=null){{themeMode=true}}else null)
        }
    } else Scaffold(containerColor=Ink,bottomBar={
        NavigationBar(containerColor=Panel,tonalElevation=0.dp) {
            listOf(Triple(2,"Músicas",Icons.Rounded.MusicNote),Triple(0,"Início",Icons.Rounded.Home),Triple(1,"Trilha",Icons.Rounded.Route),Triple(3,"Perfil",Icons.Rounded.Person)).forEach { p ->
                NavigationBarItem(selected=tab==p.first,onClick={tab=p.first},icon={Icon(p.third,null)},label={Text(p.second,fontSize=11.sp)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Ink,selectedTextColor=Lime,indicatorColor=Lime,unselectedIconColor=Muted,unselectedTextColor=Muted))
            }
        }
    }) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) {
            key(tab) {
                when(tab) {
                    0->Home(progress, onLesson=::startLesson,onLevels={tab=1},onSkill={skill->session=Session(skill?.label?:"Prática adaptativa",progress.skillQuestions(skill))},onMusic={tab=2},onReview={val q=progress.dueQuestions().take(12); if(q.isNotEmpty()) session=Session("Revisão espaçada",q)},onPlacement={session=Session("Desafio de nível",Curriculum.placement,placement=true)})
                    1->Trail(progress,level,onLevel={level=it;update(progress.copy(level=it))},onLesson=::startLesson)
                    2->MusicHome(progress,musicStore,lyricsStore,taste,onFavorite={id->
                        taste=taste.copy(favoriteVideoIds=if(id in taste.favoriteVideoIds)taste.favoriteVideoIds-id else taste.favoriteVideoIds+id);tasteStore.save(taste)
                    },onPreferences={editingTaste=true},onSearchYoutube=openYouTubeSearch,onSong={selectedSong=it;themeMode=false},onCustom={selectedCustom=it;themeMode=false}){Rhythm(progress,voiceReady,say,beatPlaying,toggleBeat,stopBeat,onLesson=::startLesson)}
                    else->Profile(progress,taste,onPreferences={editingTaste=true},onGoal={update(progress.copy(goal=it))},onPlacement={session=Session("Desafio de nível",Curriculum.placement,placement=true)})
                }
            }
        }
    }
    sharedImport?.let{id->
        val existing=musicStore.videos().firstOrNull{it.videoId==id}
        val known=SongCatalog.songs.firstOrNull{it.videoId==id}
        VideoImportDialog(id,existing?.title?:known?.title.orEmpty(),existing?.artist?:known?.artist.orEmpty(),openYouTubeSearch,onSave={item->
            musicStore.saveVideo(item.videoId,item.title,item.artist)
            session=null;selected=null;closeMusic();tab=2;selectedCustom=item;sharedImport=null
        },onClose={sharedImport=null})
    }
}

@Composable
internal fun Page(content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=20.dp),verticalArrangement=Arrangement.spacedBy(17.dp),content=content)
}
@Composable
private fun Brand(){FluentuneWordmark()}
@Composable
internal fun Header(title:String, subtitle:String) {
    Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Text(title,fontSize=30.sp,fontWeight=FontWeight.Bold,lineHeight=35.sp,letterSpacing=(-.8).sp)
        Text(subtitle,color=Muted,fontSize=15.sp,lineHeight=21.sp)
    }
}
@Composable
internal fun Tile(modifier:Modifier=Modifier, color:Color=Panel, onClick:(()->Unit)?=null, content:@Composable ColumnScope.()->Unit) {
    val base=modifier.fillMaxWidth().clip(Round).background(color)
    Column(if(onClick==null) base.padding(17.dp) else base.clickable(onClick=onClick).padding(17.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
}
@Composable
internal fun Pill(label:String,color:Color=Lime) {
    Box(Modifier.clip(CircleShape).background(color.copy(alpha=.15f)).padding(horizontal=11.dp,vertical=6.dp)) {
        Text(label,color=color,fontSize=11.sp,fontWeight=FontWeight.Bold)
    }
}
@Composable
internal fun ProgressLine(value:Float,color:Color=Lime,modifier:Modifier=Modifier) {
    Box(modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(Raised)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(value.coerceIn(0f,1f)).clip(CircleShape).background(color))
    }
}
@Composable
internal fun Primary(label:String,onClick:()->Unit,enabled:Boolean=true,icon:ImageVector?=null) {
    Button(onClick=onClick,enabled=enabled,modifier=Modifier.fillMaxWidth().heightIn(min=55.dp),shape=RoundedCornerShape(17.dp),colors=ButtonDefaults.buttonColors(containerColor=Lime,contentColor=Ink)) {
        if(icon!=null) { Icon(icon,null,Modifier.size(21.dp)); Spacer(Modifier.width(8.dp)) }
        Text(label,fontSize=16.sp,fontWeight=FontWeight.Bold)
    }
}
@Composable
internal fun IconBox(icon:ImageVector,color:Color=Lime,size:Int=48) {
    Box(Modifier.size(size.dp).clip(RoundedCornerShape(15.dp)).background(color.copy(alpha=.15f)),contentAlignment=Alignment.Center) {
        Icon(icon,null,tint=color,modifier=Modifier.size((size*.52).dp))
    }
}
@Composable
internal fun SectionTitle(title:String,action:String?=null,onClick:(()->Unit)?=null) {
    Row(verticalAlignment=Alignment.CenterVertically) {
        Text(title,fontSize=20.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
        if(action!=null && onClick!=null) TextButton(onClick=onClick){Text(action,color=Lime)}
    }
}
@Composable
private fun Home(p:Progress,onLesson:(Lesson)->Unit,onLevels:()->Unit,onSkill:(Skill?)->Unit,onMusic:()->Unit,onReview:()->Unit,onPlacement:()->Unit) {
    val level=Curriculum.levels.first { it.code==p.level }
    val group=Curriculum.lessons.filter{it.level==p.level}
    val next=group.firstOrNull{(p.scores[it.id]?:0)<75}?:Curriculum.lessons.firstOrNull{Curriculum.levels.indexOfFirst{lv->lv.code==it.level}>Curriculum.levels.indexOfFirst{lv->lv.code==p.level} && (p.scores[it.id]?:0)<75}?:group.last()
    Page {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Brand(); Spacer(Modifier.weight(1f)); Pill("${p.xp} XP")
        }
        Header("Seu inglês,\nno seu ritmo.","Transforme alguns minutos de hoje em novas habilidades.")
        Box(Modifier.fillMaxWidth().clip(Round).background(Brush.linearGradient(listOf(Color(0xFF314D32),Color(0xFF20362D),Panel))).padding(20.dp)) {
            WaveArt(Modifier.align(Alignment.TopEnd).size(110.dp,90.dp))
            Column(verticalArrangement=Arrangement.spacedBy(13.dp)) {
                Pill("${next.level} • PRÓXIMA LIÇÃO")
                Text(next.title,fontSize=27.sp,fontWeight=FontWeight.ExtraBold,modifier=Modifier.fillMaxWidth(.80f),lineHeight=31.sp)
                Text(next.focus,color=Muted,fontSize=14.sp)
                Primary(if((p.scores[next.id]?:0)>=75) "Praticar de novo" else "Continuar aprendendo",{onLesson(next)},icon=Icons.Rounded.PlayArrow)
            }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            StatTile(Modifier.weight(1f),Icons.Rounded.LocalFireDepartment,"${p.currentStreak}","dias seguidos",Color(0xFFFFCE85))
            StatTile(Modifier.weight(1f),Icons.Rounded.Flag,"${p.mastered}/${Curriculum.lessons.size}","lições concluídas",SoftBlue)
        }
        Tile {
            Row(verticalAlignment=Alignment.CenterVertically) {
                IconBox(Icons.Rounded.TrackChanges)
                Column(Modifier.weight(1f).padding(start=12.dp)) {
                    Text("Meta de hoje",fontWeight=FontWeight.Bold)
                    Text("${p.daily} de ${p.goal} exercícios",color=Muted,fontSize=13.sp)
                }
                Text(if(p.daily>=p.goal) "Feito!" else "${(p.daily*100/p.goal).coerceAtMost(100)}%",color=Lime,fontWeight=FontWeight.Bold)
            }
            ProgressLine(p.daily.toFloat()/p.goal)
        }
        SectionTitle("Pratique mais")
        Tile(color=Color(0xFF25383A)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                IconBox(Icons.Rounded.Psychology,SoftBlue)
                Column(Modifier.weight(1f)){Text("Prática adaptativa",fontWeight=FontWeight.Bold,fontSize=18.sp);Text("10 exercícios do seu nível, priorizando revisões e habilidades com menor desempenho.",color=Muted,fontSize=13.sp,lineHeight=19.sp)}
            }
            Primary("Começar desafio",{onSkill(null)},icon=Icons.Rounded.PlayArrow)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            Skill.entries.forEach{skill->OutlinedButton(onClick={onSkill(skill)}){Text(skill.label)}}
        }
        Tile(onClick=onMusic,color=Color(0xFF30364D)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)){
                IconBox(Icons.Rounded.MusicNote,Color(0xFFC4B1FF))
                Column(Modifier.weight(1f)){Text("Aprenda com música",fontWeight=FontWeight.Bold);Text("Letras, trechos e vídeos do YouTube",color=Muted,fontSize=13.sp)}
                Icon(Icons.Rounded.ChevronRight,null,tint=Muted)
            }
        }
        Tile(onClick=if(p.dueQuestions().isNotEmpty()) onReview else null) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)) {
                IconBox(Icons.Rounded.Refresh,SoftBlue)
                Column(Modifier.weight(1f)) {
                    Text("Revisão inteligente",fontWeight=FontWeight.Bold)
                    Text(if(p.dueQuestions().isEmpty()) "Nenhuma revisão pendente. Faça uma lição!" else "${p.dueQuestions().size} exercícios disponíveis",color=Muted,fontSize=13.sp)
                }
                if(p.dueQuestions().isNotEmpty()) Icon(Icons.Rounded.ChevronRight,null,tint=Muted)
            }
        }
        Tile(onClick=onPlacement) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)) {
                IconBox(Icons.Rounded.Psychology,Color(0xFFC4B1FF))
                Column(Modifier.weight(1f)) { Text("Desafio de nível",fontWeight=FontWeight.Bold);Text("Uma indicação inicial de onde começar",color=Muted,fontSize=13.sp) }
                Icon(Icons.Rounded.ChevronRight,null,tint=Muted)
            }
        }
        OutlinedButton(onClick=onLevels,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(16.dp)) {Text("Explorar a trilha completa")}
    }
}
@Composable
internal fun WaveArt(modifier:Modifier) {
    Canvas(modifier) {
        val bars=listOf(.20f,.42f,.68f,.95f,.55f,.81f,.33f,.52f,.20f)
        bars.forEachIndexed { i,v -> 
            val x=size.width*(i+1)/(bars.size+1)
            drawLine(Lime.copy(alpha=.27f),Offset(x,size.height*(.5f-v*.42f)),Offset(x,size.height*(.5f+v*.42f)),strokeWidth=5.dp.toPx(),cap=StrokeCap.Round)
        }
    }
}
@Composable
private fun StatTile(modifier:Modifier,icon:ImageVector,value:String,label:String,color:Color) {
    Tile(modifier) {
        Icon(icon,null,tint=color,modifier=Modifier.size(25.dp))
        Text(value,fontSize=27.sp,fontWeight=FontWeight.ExtraBold)
        Text(label,color=Muted,fontSize=13.sp)
    }
}

@Composable
private fun Trail(p:Progress,levelCode:String,onLevel:(String)->Unit,onLesson:(Lesson)->Unit) {
    val l=Curriculum.levels.first{it.code==levelCode}
    val color=Color(l.color)
    val lessons=Curriculum.lessons.filter{it.level==levelCode}
    Page {
        Header("Sua trilha","Sete níveis. Estude no seu ritmo, sem bloqueios.")
        FlowLevels(levelCode,onLevel)
        Tile(color=Raised) {
            Pill(l.code,color)
            Text(l.title,fontSize=24.sp,fontWeight=FontWeight.Bold)
            Text(l.description,color=Muted)
            ProgressLine(lessons.count{(p.scores[it.id]?:0)>=75}.toFloat()/lessons.size,color)
            Text("${lessons.count{(p.scores[it.id]?:0)>=75}} de ${lessons.size} lições concluídas",color=Muted,fontSize=13.sp)
        }
        lessons.forEachIndexed { i,lesson ->
            val score=p.scores[lesson.id]
            Tile(onClick={onLesson(lesson)}) {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)) {
                    IconBox(if((score?:0)>=75) Icons.Rounded.CheckCircle else Icons.Rounded.Headphones,color,52)
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                        Text(lesson.title,fontWeight=FontWeight.Bold,fontSize=17.sp)
                        Text(lesson.focus+" • 12 exercícios",color=Muted,fontSize=13.sp)
                        if(score!=null) Text("Melhor resultado: $score%",color=color,fontSize=12.sp)
                    }
                    Icon(Icons.Rounded.ChevronRight,null,tint=Muted)
                }
            }
        }
        Text("A0–C2 indica a organização temática; as lições são amostras iniciais e não equivalem a uma certificação CEFR.",color=Muted,fontSize=12.sp,lineHeight=18.sp)
    }
}
@Composable
private fun FlowLevels(active:String,onLevel:(String)->Unit) {
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Curriculum.levels.chunked(4).forEach { group ->
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                group.forEach { l ->
                    val selected=l.code==active
                    Box(Modifier.weight(1f).height(45.dp).clip(RoundedCornerShape(13.dp)).background(if(selected) Color(l.color) else Panel).clickable{onLevel(l.code)},contentAlignment=Alignment.Center) {
                        Text(l.code,color=if(selected) Ink else Foreground,fontWeight=FontWeight.Bold)
                    }
                }
                repeat(4-group.size){Spacer(Modifier.weight(1f))}
            }
        }
    }
}
@Composable
internal fun TopBar(label:String,onBack:()->Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically) {
        IconButton(onClick=onBack){Icon(Icons.Rounded.ArrowBack,"Voltar")}
        Text(label,fontSize=17.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
    }
}
@Composable
private fun LessonDetail(l:Lesson,ready:Boolean,say:(String,Boolean)->Unit,onBack:()->Unit,onStart:()->Unit) {
    Scaffold(containerColor=Ink,topBar={TopBar("Preparação",onBack)},bottomBar={Column(Modifier.fillMaxWidth().background(Panel).padding(17.dp)){Primary("Iniciar prática • 12 exercícios",onStart,icon=Icons.Rounded.PlayArrow)}}) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
            Pill(l.level+" • "+l.focus)
            Header(l.title,"Leia, ouça e pratique as frases antes do desafio.")
            Tile {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) { IconBox(Icons.Rounded.Lightbulb); Text("Entenda a estrutura",fontWeight=FontWeight.Bold,fontSize=17.sp) }
                Text(l.tip,color=Foreground,lineHeight=23.sp)
            }
            SectionTitle("Escute e repita")
            l.phrases.forEach { phrase -> PhraseCard(phrase,ready,say) }
            Tile(color=Raised) {
                Text("Situação real",fontWeight=FontWeight.Bold,color=Lime)
                Text(l.scene,fontSize=16.sp,lineHeight=22.sp)
            }
            if(!ready) Text("O áudio precisa de uma voz de inglês disponível nas configurações do Android.",color=Muted,fontSize=13.sp)
        }
    }
}
@Composable
internal fun PhraseCard(phrase:Phrase,ready:Boolean,say:(String,Boolean)->Unit) {
    var reveal by remember(phrase) { mutableStateOf(false) }
    Tile {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(phrase.en,fontSize=19.sp,fontWeight=FontWeight.Bold,lineHeight=25.sp)
                if(reveal) Text(phrase.pt,color=Muted,lineHeight=20.sp)
                TextButton(onClick={reveal=!reveal},contentPadding=PaddingValues(0.dp)){Text(if(reveal) "Ocultar tradução" else "Ver tradução",fontSize=13.sp)}
            }
            IconButton(onClick={say(phrase.en,false)},enabled=ready) { Icon(Icons.Rounded.VolumeUp,"Ouvir frase",tint=if(ready)Lime else Muted) }
        }
    }
}
@Composable
private fun Rhythm(p:Progress,ready:Boolean,say:(String,Boolean)->Unit,beatPlaying:Boolean,toggleBeat:()->Unit,stopBeat:()->Unit,onLesson:(Lesson)->Unit) {
    DisposableEffect(Unit) { onDispose { stopBeat() } }
    val group=Curriculum.lessons.filter{it.level==p.level}
    var index by remember { mutableIntStateOf(0) }
    val l=group[index%group.size]
    val phrase=l.phrases.joinToString(".  "){it.en}
    Page {
        Header("Inglês em ritmo","Escute, repita e memorize frases com cadência.")
        Box(Modifier.fillMaxWidth().clip(Round).background(Brush.linearGradient(listOf(Color(0xFF35485F),Color(0xFF252B3B),Panel))).padding(20.dp)) {
            WaveArt(Modifier.align(Alignment.TopEnd).size(125.dp,84.dp))
            Column(verticalArrangement=Arrangement.spacedBy(13.dp)) {
                Pill("SESSÃO DE VOZ • "+l.level,SoftBlue)
                Text(l.title,fontSize=25.sp,fontWeight=FontWeight.Bold,modifier=Modifier.fillMaxWidth(.75f))
                Text("Frases originais • base de 92 BPM",color=Muted,fontSize=14.sp)
                OutlinedButton(onClick=toggleBeat,modifier=Modifier.fillMaxWidth()) { Icon(if(beatPlaying) Icons.Rounded.Pause else Icons.Rounded.MusicNote,null,Modifier.size(20.dp));Spacer(Modifier.width(8.dp));Text(if(beatPlaying) "Parar base instrumental" else "Ativar base instrumental") }
                Primary("Reproduzir as frases",{say(phrase,false)},enabled=ready,icon=Icons.Rounded.PlayArrow)
                OutlinedButton(onClick={say(phrase,true)},enabled=ready,modifier=Modifier.fillMaxWidth()){Text("Ouvir devagar")}
            }
        }
        SectionTitle("Repita cada linha","Outra sessão",{index++})
        l.phrases.forEach{PhraseCard(it,ready,say)}
        Primary("Praticar esta sessão",{onLesson(l)})

    }
}
@Composable
private fun Profile(p:Progress,taste:MusicTaste,onPreferences:()->Unit,onGoal:(Int)->Unit,onPlacement:()->Unit) {
    Page {
        Header("Seu progresso","Cada exercício conta. Acompanhe sua evolução.")
        Tile {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                IconBox(Icons.Rounded.Person,Lime,62)
                Column(Modifier.weight(1f)){Text("Estudante Fluentune",fontSize=20.sp,fontWeight=FontWeight.Bold);Text("Nível de estudo: ${p.level}",color=Muted)}
            }
            HorizontalDivider(color=Raised)
            Row(horizontalArrangement=Arrangement.SpaceAround,modifier=Modifier.fillMaxWidth()) {
                Column(horizontalAlignment=Alignment.CenterHorizontally){Text("${p.xp}",color=Lime,fontSize=27.sp,fontWeight=FontWeight.Bold);Text("XP total",color=Muted,fontSize=13.sp)}
                Column(horizontalAlignment=Alignment.CenterHorizontally){Text("${p.currentStreak}",color=Lime,fontSize=27.sp,fontWeight=FontWeight.Bold);Text("Sequência",color=Muted,fontSize=13.sp)}
                Column(horizontalAlignment=Alignment.CenterHorizontally){Text("${p.mastered}",color=Lime,fontSize=27.sp,fontWeight=FontWeight.Bold);Text("Concluídas",color=Muted,fontSize=13.sp)}
            }
        }
        Tile(onClick=onPreferences){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                IconBox(Icons.Rounded.Tune,SoftBlue)
                Column(Modifier.weight(1f)){Text("Minhas preferências musicais",fontWeight=FontWeight.Bold);Text("${taste.genres.size} gêneros • ${taste.artists.size} artistas • ${taste.favoriteVideoIds.size} músicas",color=Muted,fontSize=13.sp)}
                Icon(Icons.Rounded.ChevronRight,null,tint=Muted)
            }
            if(taste.artists.isNotEmpty())Text(taste.artists.take(4).joinToString(" • "),color=Muted,fontSize=12.sp)
        }
        Tile {
            Text("Meta diária",fontSize=20.sp,fontWeight=FontWeight.Bold)
            Text("Escolha quantos exercícios quer praticar.",color=Muted,fontSize=14.sp)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                listOf(5,10,15,20).forEach { n ->
                    FilterChip(selected=p.goal==n,onClick={onGoal(n)},label={Text("$n")},modifier=Modifier.weight(1f))
                }
            }
            ProgressLine(p.daily.toFloat()/p.goal)
            Text("${p.daily} exercícios hoje",color=Muted,fontSize=13.sp)
        }
        SectionTitle("Aprendizado por habilidade")
        Skill.entries.forEach{skill->
            val stat=p.skills[skill.name]?:SkillStat()
            Tile{
                Row(verticalAlignment=Alignment.CenterVertically){Text(skill.label,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f));Text(if(stat.attempts==0)"Sem dados" else "${stat.accuracy}%",color=Lime)}
                ProgressLine(stat.accuracy/100f)
                Text("${stat.right} de ${stat.attempts} primeiras tentativas diárias corretas",color=Muted,fontSize=12.sp)
            }
        }
        SectionTitle("Conquistas")
        listOf("Primeira lição" to (p.mastered>=1),"Memória consolidada: três lições" to (p.consolidated>=3),"Três aulas musicais concluídas" to (p.songsCompleted>=3),"Sete dias consecutivos" to (p.currentStreak>=7)).forEach{(label,earned)->
            Tile{
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    IconBox(if(earned)Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,if(earned)Lime else Muted)
                    Column(Modifier.weight(1f)){Text(label,fontWeight=FontWeight.Bold);Text(if(earned)"Conquistada" else "Ainda não conquistada",color=Muted,fontSize=12.sp)}
                }
            }
        }
        Text("Lições consolidadas: ${p.consolidated}. Consolidar requer acertos em revisões distribuídas no tempo, não só concluir uma vez.",color=Muted,fontSize=13.sp,lineHeight=19.sp)
        SectionTitle("Evolução por nível")
        Curriculum.levels.forEach { l ->
            val lessons=Curriculum.lessons.filter{it.level==l.code}
            val n=lessons.count{(p.scores[it.id]?:0)>=75};val c=Color(l.color)
            Tile {
                Row(verticalAlignment=Alignment.CenterVertically) { Pill(l.code,c);Text(l.title,Modifier.weight(1f).padding(start=12.dp),fontWeight=FontWeight.Bold);Text("$n/${lessons.size}",color=Muted) }
                ProgressLine(n.toFloat()/lessons.size,c)
            }
        }
        OutlinedButton(onClick=onPlacement,modifier=Modifier.fillMaxWidth()){Text("Refazer desafio de nível")}
        Text("Seus pontos e sessões ficam armazenados neste aparelho. O reconhecimento de fala é fornecido pelo Android e pode utilizar serviços externos.",color=Muted,fontSize=12.sp,lineHeight=18.sp)
        Text("Fluentune • Versão 0.4.2",color=Muted,fontSize=12.sp)
    }
}

@Composable
private fun Practice(session:Session,ready:Boolean,say:(String,Boolean)->Unit,listen:(String,(String)->Unit)->Unit,onClose:()->Unit,onExit:()->Unit,onFinish:(List<Boolean?>)->Outcome) {
    var index by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var checked by remember { mutableStateOf(false) }
    var wasCorrect by remember { mutableStateOf(false) }
    var skipped by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Boolean?>>(emptyList()) }
    var done by remember { mutableStateOf(false) }
    var outcome by remember { mutableStateOf(Outcome()) }
    var order by remember { mutableStateOf<List<Int>>(emptyList()) }
    BackHandler(enabled=done){onClose()}
    val questions=session.questions
    if(done) {
        val right=results.count{it==true}
        val score=right*100/questions.size.coerceAtLeast(1)
        Scaffold(containerColor=Ink,bottomBar={Column(Modifier.background(Panel).padding(20.dp)){Primary("Voltar para o Fluentune",onClose)}}) { pad ->
            Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(22.dp,Alignment.CenterVertically)) {
                Box(Modifier.size(112.dp).clip(CircleShape).background(Lime.copy(alpha=.15f)),contentAlignment=Alignment.Center) {
                    Icon(if(session.placement) Icons.Rounded.School else Icons.Rounded.EmojiEvents,null,tint=Lime,modifier=Modifier.size(65.dp))
                }
                Text(if(session.placement) "Ponto de partida" else if(score>=75) "Muito bem!" else "Mais um passo!",fontSize=32.sp,fontWeight=FontWeight.ExtraBold,textAlign=TextAlign.Center)
                Text(if(session.placement) "Indicação de trilha com 14 questões independentes de leitura e gramática. Não é uma medida de fluência nem uma avaliação de fala." else "Sessão concluída. Os erros vão aparecer na revisão espaçada.",color=Muted,textAlign=TextAlign.Center,lineHeight=22.sp)
                Tile {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceAround) {
                        Column(horizontalAlignment=Alignment.CenterHorizontally){Text("$score%",fontSize=32.sp,fontWeight=FontWeight.Black,color=Lime);Text("acertos",color=Muted)}
                        Column(horizontalAlignment=Alignment.CenterHorizontally){Text("$right/${questions.size}",fontSize=32.sp,fontWeight=FontWeight.Black);Text("respostas certas",color=Muted)}
                    }
                    ProgressLine(score/100f)
                    if(!session.placement) Text("+${outcome.xp} XP",color=Lime,fontWeight=FontWeight.Bold)
                    if(outcome.suggested!=null) Text("Trilha sugerida: ${outcome.suggested}",color=Lime,fontSize=20.sp,fontWeight=FontWeight.Bold)
                    Text("Pulados: ${results.count{it==null}}",color=Muted,fontSize=13.sp)
                }
                if(!session.placement){
                    Tile{
                        Text("Desempenho da sessão",fontWeight=FontWeight.Bold,fontSize=18.sp)
                        questions.zip(results).groupBy{it.first.kind.skill()}.forEach{(skill,items)->
                            val n=items.count{it.second==true}
                            Row(verticalAlignment=Alignment.CenterVertically){Text(skill.label,Modifier.weight(1f));Text("$n/${items.size}",color=Lime)}
                            ProgressLine(n.toFloat()/items.size)
                        }
                    }
                    if(results.any{it==false})Text("Reveja os erros em Início → Revisão inteligente.",color=Muted,textAlign=TextAlign.Center)
                }
            }
        }
        return
    }
    val q=questions[index]
    fun next(result:Boolean?) {
        val updated=results+listOf(result)
        results=updated
        if(index==questions.lastIndex) { outcome=onFinish(updated);done=true }
        else { index++;input="";order=emptyList();checked=false;wasCorrect=false;skipped=false }
    }
    fun verify() {
        wasCorrect=correct(input,q.answer)
        if(session.placement)next(wasCorrect) else checked=true
    }
    Scaffold(containerColor=Ink,topBar={
        Column(Modifier.background(Ink).padding(horizontal=12.dp,vertical=5.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                IconButton(onClick=onExit){Icon(Icons.Rounded.Close,"Sair da prática")}
                ProgressLine((index+1).toFloat()/questions.size,modifier=Modifier.weight(1f))
                Text("${index+1}/${questions.size}",modifier=Modifier.padding(horizontal=10.dp),color=Muted,fontWeight=FontWeight.Bold)
            }
            Text(session.title,modifier=Modifier.padding(start=14.dp,bottom=7.dp),color=Muted,fontSize=13.sp)
        }
    },bottomBar={
        Column(Modifier.fillMaxWidth().background(Panel).padding(horizontal=17.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            if(checked) {
                Text(if(skipped) "Exercício pulado" else if(wasCorrect) "Resposta correta!" else "Continue praticando",color=if(wasCorrect)Lime else Coral,fontSize=17.sp,fontWeight=FontWeight.Bold)
                if(!wasCorrect) Text("Resposta modelo: ${q.answer}",color=Foreground,fontSize=15.sp,lineHeight=20.sp)
                Primary(if(index==questions.lastIndex) "Ver resultado" else "Continuar", {next(if(skipped)null else wasCorrect)})
            } else {
                Primary(if(session.placement)"Responder" else "Verificar resposta",::verify,enabled=input.isNotBlank() && (q.kind!=Kind.ORDER || order.size==wordTokens(q.answer).size))
                TextButton(onClick={if(session.placement)next(null) else{skipped=true;checked=true}},modifier=Modifier.fillMaxWidth()){Text("Pular por enquanto",color=Muted)}
            }
        }
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(15.dp)) {
            Pill(q.kind.title)
            Text(q.prompt,fontSize=27.sp,fontWeight=FontWeight.Bold,lineHeight=34.sp)
            Tile(color=Raised) {
                Text(q.detail,fontSize=21.sp,fontWeight=FontWeight.SemiBold,lineHeight=29.sp)
                if(q.audio!=null) {
                    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        Button(onClick={say(q.audio,false)},enabled=ready,colors=ButtonDefaults.buttonColors(containerColor=Lime,contentColor=Ink)) {Icon(Icons.Rounded.VolumeUp,"Ouvir",Modifier.size(20.dp));Spacer(Modifier.width(7.dp));Text("Ouvir")}
                        OutlinedButton(onClick={say(q.audio,true)},enabled=ready){Text("Devagar")}
                    }
                    if(!ready) Text("Voz em inglês indisponível: habilite a voz no Android.",color=Muted,fontSize=13.sp)
                }
            }
            if(q.options.isNotEmpty()) {
                q.options.forEachIndexed { i,option ->
                    val selected=input==option
                    val stroke=when { checked && option==q.answer -> Lime;checked && selected -> Coral;selected -> Lime;else -> Raised }
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(if(selected) Raised else Panel).border(1.5.dp,stroke,RoundedCornerShape(17.dp)).clickable(enabled=!checked){input=option}.padding(15.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(11.dp)) {
                        Box(Modifier.size(31.dp).clip(CircleShape).background(if(selected)Lime else Raised),contentAlignment=Alignment.Center){Text(('A'+i).toString(),fontWeight=FontWeight.Bold,color=if(selected)Ink else Muted)}
                        Text(option,Modifier.weight(1f),fontSize=16.sp,lineHeight=21.sp)
                        if(checked && option==q.answer) Icon(Icons.Rounded.CheckCircle,"Resposta correta",tint=Lime)
                    }
                }
            } else if(q.kind==Kind.ORDER) {
                val tokens=remember(q.id){wordTokens(q.answer).mapIndexed{index,word->index to word}.shuffled(kotlin.random.Random(q.id.hashCode()))}
                val words=wordTokens(q.answer)
                Tile{
                    Text("Sua frase",fontWeight=FontWeight.Bold)
                    Text(if(order.isEmpty())"Toque nas palavras na ordem correta." else input,modifier=Modifier.fillMaxWidth().heightIn(min=54.dp),fontSize=20.sp,lineHeight=26.sp,color=if(order.isEmpty())Muted else Foreground)
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        OutlinedButton(onClick={order=order.dropLast(1);input=order.joinToString(" "){words[it]}},enabled=!checked&&order.isNotEmpty()){Text("Desfazer")}
                        TextButton(onClick={order=emptyList();input=""},enabled=!checked&&order.isNotEmpty()){Text("Limpar")}
                    }
                }
                TokenBank(tokens,order,!checked){token->order=order+token;input=order.joinToString(" "){words[it]}}
            } else if(q.kind==Kind.SPEAK) {
                Tile {
                    Text("Fale a frase em voz alta",fontWeight=FontWeight.Bold,fontSize=17.sp)
                    Text("O Android irá transcrever o que entendeu. O aplicativo compara as possíveis transcrições do reconhecedor com a frase; isso não avalia sotaque ou fonemas.",color=Muted,lineHeight=21.sp,fontSize=14.sp)
                    Primary(if(input.isBlank()) "Ativar microfone" else "Tentar novamente",{listen(q.answer){input=it}},enabled=!checked,icon=Icons.Rounded.Mic)
                    if(input.isNotBlank()) Text("Transcrição: $input",fontSize=17.sp)
                }
            } else {
                OutlinedTextField(value=input,onValueChange={input=it.take(400)},enabled=!checked,modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(17.dp),label={Text("Resposta em inglês")},placeholder={Text("Digite aqui")},minLines=2,maxLines=4)
                Text("A atividade compara a redação estudada, aceitando diferenças de pontuação e algumas contrações. Outras traduções podem ser possíveis.",color=Muted,fontSize=12.sp,lineHeight=18.sp)
            }
            AnimatedVisibility(checked) {
                Tile(color=if(wasCorrect)Color(0xFF283A2A) else Panel) {
                    Text(if(wasCorrect) "Você acertou." else "Aprenda com a resposta",fontWeight=FontWeight.Bold,color=if(wasCorrect)Lime else Coral)
                    Text(q.explanation.ifBlank{q.answer},color=Foreground,lineHeight=22.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TokenBank(tokens:List<Pair<Int,String>>,selected:List<Int>,enabled:Boolean,onToken:(Int)->Unit) {
    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(6.dp),modifier=Modifier.fillMaxWidth()){
        tokens.forEach{(i,word)->
            OutlinedButton(onClick={onToken(i)},enabled=enabled&&i !in selected,shape=RoundedCornerShape(13.dp),contentPadding=PaddingValues(horizontal=15.dp,vertical=10.dp)){Text(word,fontSize=16.sp)}
        }
    }
}
