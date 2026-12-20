package com.b5.fluentune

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun MusicHome(progress:Progress,store:MusicStore,lyricsStore:LyricsStore,taste:MusicTaste,onFavorite:(String)->Unit,onPreferences:()->Unit,onSearchYoutube:(String)->Unit,onSong:(SongLesson)->Unit,onCustom:(SavedVideo)->Unit,studio:@Composable ()->Unit) {
    var mode by remember{mutableIntStateOf(0)}
    var filter by remember{mutableStateOf("Todas")}
    var query by remember{mutableStateOf("")}
    var imported by remember{mutableStateOf(store.videos())}
    var showImport by remember{mutableStateOf(false)}
    var deleting by remember{mutableStateOf<SavedVideo?>(null)}
    val ordered=remember(taste,progress.level){MusicPreferences.order(SongCatalog.songs,taste,progress.level)}
    val documents=remember(imported){lyricsStore.documents()}
    val featured=ordered.firstOrNull()
    Column(Modifier.fillMaxSize()){
        Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
            FluentuneWordmark(25);Spacer(Modifier.weight(1f))
            IconButton(onClick=onPreferences){Icon(Icons.Rounded.Tune,"Preferências musicais",tint=Lime)}
        }
        Row(Modifier.fillMaxWidth().padding(horizontal=20.dp),horizontalArrangement=Arrangement.spacedBy(9.dp)){
            FilterChip(selected=mode==0,onClick={mode=0},label={Text("Descobrir")},leadingIcon={Icon(Icons.Rounded.MusicNote,null)},modifier=Modifier.weight(1f))
            FilterChip(selected=mode==1,onClick={mode=1},label={Text("Estúdio de voz")},leadingIcon={Icon(Icons.Rounded.Headphones,null)},modifier=Modifier.weight(1f))
        }
        if(mode==1){studio();return@Column}
        Page {
            Row(verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Text("Inglês no seu ritmo.",fontSize=28.sp,fontWeight=FontWeight.Black,letterSpacing=(-.7).sp,lineHeight=32.sp)
                    Text("Escolha sua próxima música.",color=Muted,fontSize=14.sp)
                }
                Pill("${progress.xp} XP")
            }
            OutlinedTextField(value=query,onValueChange={query=it.take(100)},modifier=Modifier.fillMaxWidth(),singleLine=true,
                placeholder={Text("Buscar música ou artista")},leadingIcon={Icon(Icons.Rounded.Search,null)},
                trailingIcon={if(query.isNotBlank())IconButton(onClick={query=""}){Icon(Icons.Rounded.Close,"Limpar busca")}},
                shape=RoundedCornerShape(18.dp))
            Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){
                Button(onClick={onSearchYoutube(query.ifBlank{"música em inglês "+taste.artists.firstOrNull().orEmpty()})},modifier=Modifier.weight(1f).heightIn(min=49.dp),colors=ButtonDefaults.buttonColors(containerColor=Lime,contentColor=Ink),shape=RoundedCornerShape(14.dp)){
                    Icon(Icons.Rounded.PlayCircle,null,Modifier.size(20.dp));Spacer(Modifier.width(6.dp));Text("Buscar YouTube",fontWeight=FontWeight.Bold,fontSize=13.sp)
                }
                OutlinedButton(onClick={showImport=true},modifier=Modifier.weight(1f).heightIn(min=49.dp),shape=RoundedCornerShape(14.dp)){
                    Icon(Icons.Rounded.Link,null,Modifier.size(19.dp));Spacer(Modifier.width(6.dp));Text("Adicionar link",fontSize=13.sp)
                }
            }
            if(query.isBlank()){
                if(featured!=null){
                    SectionTitle("Para você")
                    Column(Modifier.fillMaxWidth().clip(Round).background(Color(0xFF254238)).clickable{onSong(featured)}){
                        Box(Modifier.fillMaxWidth().height(176.dp)){
                            VideoArtwork(featured.videoId,Modifier.fillMaxSize())
                            Box(Modifier.align(Alignment.BottomStart).padding(12.dp).clip(RoundedCornerShape(12.dp)).background(Ink.copy(alpha=.88f)).padding(horizontal=11.dp,vertical=7.dp)){
                                Text("Aula musical • ${featured.level}",fontWeight=FontWeight.Bold,fontSize=12.sp,color=Lime)
                            }
                            Box(Modifier.align(Alignment.BottomEnd).padding(12.dp).size(49.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Lime),contentAlignment=Alignment.Center){Icon(Icons.Rounded.PlayArrow,"Abrir aula",tint=Ink,modifier=Modifier.size(30.dp))}
                        }
                        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                            Text(featured.title,fontSize=24.sp,fontWeight=FontWeight.Black,lineHeight=29.sp)
                            Text(featured.artist,color=Muted,fontSize=14.sp)
                            Text("Escute, acompanhe a letra e pratique.",color=Lime,fontSize=12.sp)
                        }
                    }
                }
                if(taste.artists.isNotEmpty()||taste.genres.isNotEmpty()){
                    SectionTitle("Seus gostos","Editar",onPreferences)
                    if(taste.artists.isNotEmpty())Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        taste.artists.toList().take(30).forEach{artist->
                            val track=ordered.firstOrNull{MusicPreferences.norm(it.artist)==MusicPreferences.norm(artist)}
                            Column(Modifier.width(104.dp).clip(RoundedCornerShape(18.dp)).background(Panel).clickable{
                                if(track!=null){query=artist;filter="Todas"}else onSearchYoutube("$artist official audio")
                            }.padding(10.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)){
                                if(track!=null)VideoArtwork(track.videoId,Modifier.size(72.dp))
                                else Box(Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF2C4A44)),contentAlignment=Alignment.Center){Text(artist.take(1).uppercase(),fontSize=30.sp,fontWeight=FontWeight.Black,color=Lime)}
                                Text(artist,fontSize=12.sp,maxLines=2,lineHeight=15.sp,fontWeight=FontWeight.Medium,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }
                    }
                    if(taste.genres.isNotEmpty())Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        taste.genres.forEach{genre->AssistChip(onClick={
                            if(ordered.any{MusicPreferences.matchesGenre(genre,it.genre)})query=genre else onSearchYoutube("$genre english songs")
                            filter="Todas"
                        },label={Text(genre)},leadingIcon={Icon(Icons.Rounded.MusicNote,null,Modifier.size(16.dp))})}
                    }
                }else Tile(onClick=onPreferences){
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){IconBox(Icons.Rounded.Tune,Lime);Column(Modifier.weight(1f)){Text("Personalize suas recomendações",fontWeight=FontWeight.Bold);Text("Escolha os gêneros e artistas que você ama.",color=Muted,fontSize=12.sp)};Icon(Icons.Rounded.ChevronRight,null)}
                }
                val favoriteSongs=ordered.filter{it.videoId in taste.favoriteVideoIds}
                val favoriteCustom=imported.filter{it.videoId in taste.favoriteVideoIds&&favoriteSongs.none{song->song.videoId==it.videoId}}
                if(favoriteSongs.isNotEmpty()||favoriteCustom.isNotEmpty()){
                    SectionTitle("Suas favoritas")
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        favoriteSongs.forEach{song->
                            Column(Modifier.width(150.dp).clip(RoundedCornerShape(16.dp)).background(Panel).clickable{onSong(song)}.padding(9.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                                VideoArtwork(song.videoId,Modifier.fillMaxWidth().height(85.dp))
                                Text(song.title,fontWeight=FontWeight.Bold,fontSize=14.sp,maxLines=2)
                                Text(song.artist,color=Muted,fontSize=12.sp,maxLines=1)
                            }
                        }
                        favoriteCustom.forEach{song->
                            Column(Modifier.width(150.dp).clip(RoundedCornerShape(16.dp)).background(Panel).clickable{onCustom(song)}.padding(9.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                                VideoArtwork(song.videoId,Modifier.fillMaxWidth().height(85.dp))
                                Text(song.title,fontWeight=FontWeight.Bold,fontSize=14.sp,maxLines=2)
                                Text(song.artist,color=Muted,fontSize=12.sp,maxLines=1)
                            }
                        }
                    }
                }
                val due=documents.sumOf{LyricsEngine.session(it,null,progress.reviews,progress.day,6000,true).size}
                SectionTitle("Sua biblioteca")
                Tile {
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        IconBox(Icons.Rounded.LibraryMusic,SoftBlue)
                        Column(Modifier.weight(1f)){Text("${documents.size} letras salvas",fontWeight=FontWeight.Bold,fontSize=17.sp);Text("$due revisões pendentes",color=Muted,fontSize=12.sp)}
                    }
                    if(documents.isEmpty())Text("As músicas estudadas aparecem aqui.",color=Muted,fontSize=13.sp)
                    documents.take(8).forEach { doc->
                        Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable{
                            val official=SongCatalog.songs.firstOrNull{it.videoId==doc.videoId}
                            if(official!=null)onSong(official)else onCustom(SavedVideo(doc.videoId,doc.title,doc.artist))
                        }.padding(vertical=6.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            VideoArtwork(doc.videoId,Modifier.size(60.dp,42.dp))
                            Column(Modifier.weight(1f)){Text(doc.title,fontWeight=FontWeight.Medium,maxLines=2);Text("${doc.lines.size} linhas • ${doc.timedCount} marcadas",color=Muted,fontSize=12.sp)}
                            Icon(Icons.Rounded.ChevronRight,null,tint=Muted)
                        }
                    }
                }
            }
            SectionTitle(if(query.isBlank())"Explore músicas" else "Resultados na biblioteca")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                listOf("Todas","A1","A2","B1","B2","C1","C2").forEach{code->FilterChip(selected=filter==code,onClick={filter=code},label={Text(code)})}
            }
            val term=MusicPreferences.norm(query)
            val songs=ordered.filter{song->
                (filter=="Todas"||song.level==filter)&&(term.isBlank()||MusicPreferences.norm(song.title+" "+song.artist+" "+song.genre).contains(term)||MusicPreferences.matchesGenre(query,song.genre))
            }
            if(songs.isEmpty())Tile{
                Text("Não encontrei essa música no catálogo inicial.",fontWeight=FontWeight.Bold)
                Text("Busque no YouTube e compartilhe a gravação para o Fluentune.",color=Muted,fontSize=13.sp)
                Primary("Buscar no YouTube",{onSearchYoutube(query.ifBlank{"english songs"})},icon=Icons.Rounded.Search)
            }
            songs.forEach{song->
                val color=Color(Curriculum.levels.first{it.code==song.level}.color)
                Tile(onClick={onSong(song)}){
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                        VideoArtwork(song.videoId,Modifier.size(83.dp,68.dp))
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                            Text(song.title,fontSize=17.sp,fontWeight=FontWeight.Bold,lineHeight=21.sp)
                            Text(song.artist,color=Muted,fontSize=12.sp)
                            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Pill(song.level,color);Text(song.genre,color=Muted,fontSize=11.sp,modifier=Modifier.align(Alignment.CenterVertically))}
                            val doc=lyricsStore.load(song.videoId)
                            Text(if(doc==null)"Encontrar letra" else "${doc.lines.size} linhas • ${doc.timedCount} sincronizadas",color=if(doc==null)Muted else Lime,fontSize=11.sp)
                            progress.songScores[song.id]?.let{Text("Melhor resultado: $it%",color=Lime,fontSize=12.sp)}
                        }
                        IconButton(onClick={onFavorite(song.videoId)}){
                            val favorite=song.videoId in taste.favoriteVideoIds
                            Icon(if(favorite)Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,if(favorite)"Remover dos favoritos" else "Favoritar música",tint=if(favorite)Lime else Muted)
                        }
                    }
                }
            }
            val personal=imported.filter{term.isBlank()||MusicPreferences.norm(it.title+" "+it.artist).contains(term)}
            if(personal.isNotEmpty()){
                SectionTitle("Minhas músicas")
                personal.forEach { item ->
                    Tile {
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            VideoArtwork(item.videoId,Modifier.size(75.dp,58.dp))
                            Column(Modifier.weight(1f).clickable{onCustom(item)}){
                                Text(item.title,fontWeight=FontWeight.Bold)
                                Text(item.artist.ifBlank{"Estudo com letra e vídeo"},color=Muted,fontSize=13.sp)
                            }
                            IconButton(onClick={onFavorite(item.videoId)}){
                                val favorite=item.videoId in taste.favoriteVideoIds
                                Icon(if(favorite)Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,if(favorite)"Remover dos favoritos" else "Favoritar música",tint=if(favorite)Lime else Muted)
                            }
                            IconButton(onClick={deleting=item}){Icon(Icons.Rounded.DeleteOutline,"Remover")}
                        }
                        OutlinedButton(onClick={onCustom(item)},modifier=Modifier.fillMaxWidth()){Text("Abrir aula")}
                    }
                }
            }
            if(query.isBlank()){
                SectionTitle("Canções tradicionais")
                TraditionalSongs.videos.forEach{item->
                    Tile(onClick={onCustom(item)}){
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            VideoArtwork(item.videoId,Modifier.size(75.dp,58.dp))
                            Column(Modifier.weight(1f)){Text(item.title,fontWeight=FontWeight.Bold,fontSize=16.sp);Text("Letra bilíngue incluída",color=Muted,fontSize=12.sp)}
                            Icon(Icons.Rounded.ChevronRight,null,tint=Muted)
                        }
                    }
                }
            }
            Text("Reprodução pelo player oficial do YouTube. Vídeos e letras dependem da conexão e da disponibilidade de cada versão.",color=Muted,fontSize=12.sp,lineHeight=18.sp)
        }
    }
    if(showImport)VideoImportDialog(onSearch={q->showImport=false;onSearchYoutube(q)},onSave={item->
        store.saveVideo(item.videoId,item.title,item.artist);imported=store.videos();showImport=false;onCustom(item)
    },onClose={showImport=false})
    deleting?.let{item->AlertDialog(onDismissRequest={deleting=null},title={Text("Remover música?")},text={Text("O vídeo, as anotações e a letra local serão removidos da biblioteca.")},confirmButton={TextButton(onClick={store.remove(item.videoId);lyricsStore.delete(item.videoId);if(item.videoId in taste.favoriteVideoIds)onFavorite(item.videoId);imported=store.videos();deleting=null}){Text("Remover")}},dismissButton={TextButton(onClick={deleting=null}){Text("Cancelar")}})}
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

@Composable
private fun YoutubeEmbed(rawId:String) {
    val controller=remember(rawId){LyricsController()}
    SynchronizedYoutubePlayer(rawId,controller)
}
