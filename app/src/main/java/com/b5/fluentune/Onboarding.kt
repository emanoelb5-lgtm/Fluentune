package com.b5.fluentune

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Jade=Color(0xFF233D32)
private val Aqua=Color(0xFF83DED5)

@Composable
internal fun BrandMark(size:Int=44){
    Box(Modifier.size(size.dp).clip(RoundedCornerShape((size*.29).dp)).background(Lime),contentAlignment=Alignment.Center){
        Icon(Icons.Rounded.GraphicEq,"Fluentune",tint=Ink,modifier=Modifier.size((size*.64).dp))
    }
}
@Composable
internal fun FluentuneWordmark(size:Int=26){
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
        BrandMark((size*1.55).toInt())
        Text("fluentune.",fontSize=size.sp,fontWeight=FontWeight.Black,letterSpacing=(-1.3).sp)
    }
}

/** Native system launch splash is followed by this short branded transition only while the launch state is initialized. */
@Composable
internal fun LaunchTransition(onReady:()->Unit){
    val animation=rememberInfiniteTransition(label="wave")
    val phase by animation.animateFloat(0f,1f,infiniteRepeatable(tween(850,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="wave")
    LaunchedEffect(Unit){delay(620);onReady()}
    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Jade,Ink),radius=800f)),contentAlignment=Alignment.Center){
        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(20.dp)){
            BrandMark(96)
            Text("fluentune.",fontSize=47.sp,fontWeight=FontWeight.Black,letterSpacing=(-2.5).sp)
            Text("Seu inglês, no seu ritmo.",color=Muted,fontSize=15.sp)
            Row(horizontalArrangement=Arrangement.spacedBy(5.dp),verticalAlignment=Alignment.CenterVertically){
                listOf(.5f,.9f,1f,.7f,.35f).forEachIndexed{i,h->
                    Box(Modifier.width(4.dp).height((12+26*h*(if(i%2==0)phase else 1-phase)).dp).clip(CircleShape).background(Lime))
                }
            }
        }
    }
}

@Composable
private fun RecordArtwork(modifier:Modifier=Modifier){
    Box(modifier.fillMaxWidth().heightIn(min=210.dp,max=270.dp).clip(RoundedCornerShape(30.dp)).background(Brush.linearGradient(listOf(Color(0xFF2E5744),Color(0xFF182E2B),Ink))),contentAlignment=Alignment.Center){
        Canvas(Modifier.fillMaxSize()){
            val c=Offset(size.width*.5f,size.height*.5f);val radius=size.minDimension*.45f
            drawCircle(Color(0xFF101C1D),radius,c)
            for(i in 1..7)drawCircle(Color(0xFF426358).copy(alpha=.45f),radius*i/8,c,style=Stroke(1.5f))
            drawCircle(Aqua.copy(alpha=.15f),radius*.78f,c,style=Stroke(3f))
            drawCircle(Lime,radius*.39f,c)
            drawCircle(Ink,radius*.08f,c)
            val y=size.height*.78f
            listOf(.20f,.45f,.70f,.30f,.85f,.48f,.3f).forEachIndexed{i,v->
                val x=size.width*.10f+i*size.width*.027f
                drawLine(Lime.copy(alpha=.7f),Offset(x,y-size.height*.14f*v),Offset(x,y+size.height*.14f*v),strokeWidth=4.dp.toPx(),cap=StrokeCap.Round)
            }
            drawCircle(Aqua,size.minDimension*.022f,Offset(size.width*.8f,size.height*.23f))
            drawCircle(Lime,size.minDimension*.012f,Offset(size.width*.86f,size.height*.36f))
        }
        Box(Modifier.align(Alignment.TopStart).padding(16.dp).clip(CircleShape).background(Ink.copy(alpha=.75f)).padding(10.dp)){
            Icon(Icons.Rounded.Headphones,null,tint=Lime,modifier=Modifier.size(26.dp))
        }
        Box(Modifier.align(Alignment.BottomEnd).padding(16.dp).clip(RoundedCornerShape(14.dp)).background(Foreground).padding(horizontal=13.dp,vertical=9.dp)){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                Icon(Icons.Rounded.Translate,null,tint=Ink,modifier=Modifier.size(18.dp))
                Text("EN  →  PT",fontSize=12.sp,fontWeight=FontWeight.Black,color=Ink)
            }
        }
    }
}

@Composable
private fun GenreCard(choice:GenreChoice,selected:Boolean,onClick:()->Unit,modifier:Modifier=Modifier){
    val shape=RoundedCornerShape(18.dp)
    Column(modifier.heightIn(min=96.dp).clip(shape).background(if(selected)Jade else Panel).border(1.dp,if(selected)Lime else Raised,shape).clickable(onClick=onClick).padding(13.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){
            Icon(if(selected)Icons.Rounded.CheckCircle else Icons.Rounded.MusicNote,null,tint=if(selected)Lime else Aqua,modifier=Modifier.size(21.dp))
            Spacer(Modifier.weight(1f))
            if(selected)Text("✓",color=Lime,fontSize=12.sp)
        }
        Text(choice.title,fontWeight=FontWeight.Bold,fontSize=15.sp,lineHeight=19.sp)
        Text(choice.detail,color=Muted,fontSize=11.sp,lineHeight=15.sp)
    }
}

@Composable
internal fun Onboarding(initial:MusicTaste,progress:Progress,editing:Boolean=false,onExit:()->Unit={},onDone:(MusicTaste,String,Int)->Unit){
    var step by rememberSaveable(editing){mutableIntStateOf(if(editing)1 else 0)}
    var genres by remember {mutableStateOf(initial.genres)}
    var artists by remember {mutableStateOf(initial.artists)}
    var favorites by remember{mutableStateOf(initial.favoriteVideoIds)}
    var query by rememberSaveable {mutableStateOf("")}
    var level by rememberSaveable {mutableStateOf(progress.level)}
    var goal by rememberSaveable {mutableIntStateOf(progress.goal)}
    val summary=MusicTaste(genres,artists,true,favorites)
    fun next(){if(step<4){step++;query=""}else onDone(summary,level,goal)}
    fun previous(){if(step>if(editing)1 else 0){step--;query=""}else onExit()}
    BackHandler(step>0||editing){previous()}
    Scaffold(containerColor=Ink,topBar={
        Column(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                if(step>0||editing)IconButton(onClick=::previous){Icon(Icons.Rounded.ArrowBack,"Voltar")}
                FluentuneWordmark(22)
                Spacer(Modifier.weight(1f))
                if(!editing)TextButton(onClick={onDone(summary,level,goal)}){Text("Pular",color=Muted)}
            }
            Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){
                repeat(5){i->Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(if(i<=step)Lime else Raised))}
            }
        }
    },bottomBar={
        Column(Modifier.fillMaxWidth().background(Ink).navigationBarsPadding().imePadding().padding(horizontal=20.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
            if(step in 1..3)Text(when(step){1->"${genres.size} gêneros selecionados";2->"${artists.size} artistas selecionados";else->"${favorites.size} músicas selecionadas"},color=Muted,fontSize=12.sp,textAlign=TextAlign.Center,modifier=Modifier.fillMaxWidth())
            Primary(when(step){0->"Começar";1,2,3->"Continuar";else->if(editing)"Salvar preferências" else "Entrar no Fluentune"},::next,icon=if(step==4)Icons.Rounded.Headphones else Icons.Rounded.ArrowForward)
        }
    }){pad->
        AnimatedContent(step,label="onboarding",modifier=Modifier.padding(pad).fillMaxSize()){page->
            key(page){
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
                    when(page){
                        0->{
                            RecordArtwork()
                            Text("Música que você ama.\nInglês que fica.",fontSize=34.sp,fontWeight=FontWeight.Black,letterSpacing=(-1.2).sp,lineHeight=38.sp)
                            Text("Transforme suas músicas favoritas em aulas de inglês: ouça os versos, acompanhe a tradução e pratique com a gravação real.",fontSize=16.sp,color=Muted,lineHeight=24.sp)
                            listOf(Triple(Icons.Rounded.Headphones,"Escute e acompanhe","Letra sincronizada com o YouTube"),Triple(Icons.Rounded.Translate,"Entenda cada verso","Tradução linha por linha"),Triple(Icons.Rounded.Psychology,"Aprenda e revise","Exercícios criados da letra")).forEach{(icon,label,description)->
                                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                                    IconBox(icon,Lime,43);Column{Text(label,fontWeight=FontWeight.Bold);Text(description,color=Muted,fontSize=12.sp)}
                                }
                            }
                        }
                        1->{
                            Header("Qual é o seu som?","Escolha os gêneros que você mais escuta. Sua biblioteca será organizada para você.")
                            MusicPreferences.genres.chunked(2).forEach{pair->
                                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
                                    pair.forEach{choice->GenreCard(choice,choice.title in genres,{genres=if(choice.title in genres)genres-choice.title else genres+choice.title},Modifier.weight(1f))}
                                }
                            }
                        }
                        2->{
                            Header("Quem você escuta?","Selecione seus artistas favoritos ou adicione outros.")
                            OutlinedTextField(value=query,onValueChange={query=it.take(80)},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Buscar ou adicionar artista")},leadingIcon={Icon(Icons.Rounded.Search,null)})
                            val q=MusicPreferences.norm(query)
                            val suggestions=MusicPreferences.artistSuggestions(summary).filter{q.isEmpty()||MusicPreferences.norm(it).contains(q)}
                            if(query.isNotBlank()&&suggestions.none{MusicPreferences.norm(it)==q}&&artists.size<30){
                                OutlinedButton(onClick={artists=artists+query.trim();query=""},modifier=Modifier.fillMaxWidth()){Icon(Icons.Rounded.Add,null);Spacer(Modifier.width(5.dp));Text("Adicionar ${query.trim()}")}
                            }
                            val shown=(if(q.isEmpty())(artists.toList()+suggestions).distinctBy(MusicPreferences::norm) else suggestions)
                            shown.chunked(2).forEach{pair->
                                Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){
                                    pair.forEach{artist->
                                        val picked=artists.any{MusicPreferences.norm(it)==MusicPreferences.norm(artist)}
                                        val shape=RoundedCornerShape(17.dp)
                                        Row(Modifier.weight(1f).heightIn(min=63.dp).clip(shape).background(if(picked)Jade else Panel).border(1.dp,if(picked)Lime else Raised,shape).clickable{
                                            if(picked)artists=artists.filterNot{MusicPreferences.norm(it)==MusicPreferences.norm(artist)}.toSet()
                                            else if(artists.size<30)artists=artists+artist
                                        }.padding(9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                            Box(Modifier.size(32.dp).clip(CircleShape).background(if(picked)Lime else Raised),contentAlignment=Alignment.Center){
                                                if(picked)Icon(Icons.Rounded.Check,null,tint=Ink,modifier=Modifier.size(19.dp))
                                                else Text(artist.take(1).uppercase(),color=Aqua,fontWeight=FontWeight.Black)
                                            }
                                            Text(artist,fontSize=13.sp,fontWeight=FontWeight.Medium,lineHeight=16.sp,modifier=Modifier.weight(1f))
                                        }
                                    }
                                    if(pair.size==1)Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        3->{
                            Header("Quais músicas você ama?","Escolha suas faixas favoritas nesta biblioteca. Você poderá favoritar qualquer música que importar depois.")
                            MusicPreferences.order(SongCatalog.songs,summary,level).forEach{song->
                                val chosen=song.videoId in favorites
                                val shape=RoundedCornerShape(18.dp)
                                Row(Modifier.fillMaxWidth().clip(shape).background(if(chosen)Jade else Panel).border(1.dp,if(chosen)Lime else Raised,shape).clickable{
                                    favorites=if(chosen)favorites-song.videoId else favorites+song.videoId
                                }.padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                                    VideoArtwork(song.videoId,Modifier.size(74.dp,56.dp))
                                    Column(Modifier.weight(1f)){Text(song.title,fontWeight=FontWeight.Bold,fontSize=16.sp,lineHeight=20.sp);Text(song.artist,color=Muted,fontSize=12.sp)}
                                    Icon(if(chosen)Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,if(chosen)"Favorita" else "Favoritar",tint=if(chosen)Lime else Muted)
                                }
                            }
                        }
                        else->{
                            Header("Seu ritmo de estudo","Ajuste o ponto de partida e a meta diária. Você pode mudar tudo depois.")
                            Text("Nível de inglês",fontWeight=FontWeight.Bold,fontSize=18.sp)
                            listOf("A0" to "Começando do zero","A1" to "Básico inicial","A2" to "Básico","B1" to "Intermediário","B2" to "Intermediário avançado","C1" to "Avançado","C2" to "Proficiência").forEach{(value,label)->
                                val shape=RoundedCornerShape(14.dp)
                                Row(Modifier.fillMaxWidth().clip(shape).background(if(level==value)Jade else Panel).border(1.dp,if(level==value)Lime else Raised,shape).clickable{level=value}.padding(horizontal=12.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically){
                                    RadioButton(selected=level==value,onClick={level=value});Text(label,modifier=Modifier.weight(1f),fontWeight=FontWeight.Medium);Text(value,color=Lime,fontSize=13.sp)
                                }
                            }
                            Text("Exercícios por dia",fontWeight=FontWeight.Bold,fontSize=18.sp)
                            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                listOf(5,10,15,20).forEach{count->FilterChip(selected=goal==count,onClick={goal=count},label={Text("$count")},modifier=Modifier.weight(1f))}
                            }
                        }
                    }
                }
            }
        }
    }
}
