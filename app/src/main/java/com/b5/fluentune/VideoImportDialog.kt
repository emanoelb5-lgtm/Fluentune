package com.b5.fluentune

import androidx.compose.foundation.background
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun VideoArtwork(videoId:String,modifier:Modifier=Modifier){
    SubcomposeAsyncImage(model=YouTubeIntegration.thumbnailUrl(videoId),contentDescription="Miniatura do vídeo no YouTube",contentScale=ContentScale.Crop,modifier=modifier.clip(RoundedCornerShape(14.dp)).background(Raised),
        loading={Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Icon(Icons.Rounded.MusicNote,null,tint=Muted)}},
        error={Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Icon(Icons.Rounded.MusicNote,null,tint=Lime)}})
}

@Composable
internal fun VideoImportDialog(initialId:String?=null,initialTitle:String="",initialArtist:String="",onSearch:(String)->Unit,onSave:(SavedVideo)->Unit,onClose:()->Unit){
    var input by remember(initialId){mutableStateOf(initialId?.let(YouTubeIntegration::watchUrl).orEmpty())}
    var title by remember {mutableStateOf(initialTitle)}
    var artist by remember {mutableStateOf(initialArtist)}
    var query by remember {mutableStateOf(if(initialArtist.isNotBlank())initialArtist else "")}
    var channel by remember {mutableStateOf("")}
    var status by remember {mutableStateOf("")}
    var loading by remember {mutableStateOf(false)}
    var attempted by remember {mutableStateOf(false)}
    val scope=rememberCoroutineScope()
    val videoId=YouTubeIntegration.sharedId(input)
    fun lookup(id:String){
        if(loading)return
        loading=true;status="";attempted=true
        scope.launch{
            try{
                val info=withContext(Dispatchers.IO){YouTubeIntegration.metadata(id)}
                if(YouTubeIntegration.sharedId(input)==id){
                    if(title.isBlank())title=info.songTitle
                    if(artist.isBlank())artist=info.artistHint
                    channel=info.channel;status="Dados encontrados. Confira o título e o artista."
                }
            }catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(_:Exception){if(YouTubeIntegration.sharedId(input)==id)status="Não foi possível obter o título. Você ainda pode preenchê-lo e tentar reproduzir o vídeo."}
            finally{loading=false}
        }
    }
    LaunchedEffect(initialId){initialId?.let{if(youtubeVideoId(it)==it)lookup(it)}}
    AlertDialog(onDismissRequest=onClose,title={Text(if(initialId!=null)"Música compartilhada" else "Adicionar música")},
        text={
            Column(Modifier.fillMaxWidth().heightIn(max=510.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(11.dp)){
                if(initialId==null){
                    Text("Encontre um vídeo no YouTube e use Compartilhar → Fluentune. Ou cole o link aqui.",color=Muted,fontSize=13.sp,lineHeight=18.sp)
                    OutlinedTextField(value=query,onValueChange={query=it.take(180)},label={Text("Música ou artista")},singleLine=true,modifier=Modifier.fillMaxWidth(),leadingIcon={Icon(Icons.Rounded.Search,null)})
                    OutlinedButton(onClick={onSearch(query.ifBlank{"músicas em inglês lyrics"})},modifier=Modifier.fillMaxWidth()){Icon(Icons.Rounded.PlayCircle,null);Spacer(Modifier.width(8.dp));Text("Buscar no YouTube")}
                    HorizontalDivider(color=Raised)
                }
                OutlinedTextField(value=input,onValueChange={input=it.take(1000);status="";attempted=false;channel=""},label={Text("Link do vídeo")},maxLines=2,isError=input.isNotBlank()&&videoId==null,modifier=Modifier.fillMaxWidth(),enabled=!loading)
                if(videoId!=null){
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        VideoArtwork(videoId,Modifier.size(100.dp,64.dp))
                        Column(Modifier.weight(1f)){
                            if(channel.isNotBlank())Text(channel,color=Muted,fontSize=12.sp,maxLines=2)
                            TextButton(onClick={lookup(videoId)},enabled=!loading){Text(if(loading)"Consultando..." else if(attempted)"Consultar novamente" else "Buscar título")}
                        }
                    }
                }
                if(loading)LinearProgressIndicator(modifier=Modifier.fillMaxWidth())
                if(status.isNotBlank())Text(status,color=Muted,fontSize=12.sp,lineHeight=17.sp)
                OutlinedTextField(value=title,onValueChange={title=it.take(100)},label={Text("Título da música")},singleLine=true,modifier=Modifier.fillMaxWidth(),enabled=!loading)
                OutlinedTextField(value=artist,onValueChange={artist=it.take(100)},label={Text("Artista")},singleLine=true,modifier=Modifier.fillMaxWidth(),enabled=!loading)
                Text("Use a versão original da música para a letra sincronizar corretamente.",color=Muted,fontSize=12.sp)
            }
        },confirmButton={TextButton(enabled=videoId!=null&&!loading,onClick={videoId?.let{onSave(SavedVideo(it,title.ifBlank{"Minha música"},artist))}}){Text("Estudar música")}},
        dismissButton={TextButton(onClick=onClose){Text("Cancelar")}})
}
