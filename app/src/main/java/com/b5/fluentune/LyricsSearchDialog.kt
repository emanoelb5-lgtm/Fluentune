package com.b5.fluentune

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

private fun durationLabel(ms:Long)=if(ms>0)String.format(Locale.ROOT,"%d:%02d",ms/60000,(ms/1000)%60) else "Duração desconhecida"

@Composable
internal fun LyricsSearchDialog(defaultTitle:String,defaultArtist:String,videoDuration:Long,onChoose:(LyricsTrack)->Unit,onClose:()->Unit) {
    val scope=rememberCoroutineScope()
    var title by remember {mutableStateOf(defaultTitle.takeIf{it!="Minha música"}.orEmpty())}
    var artist by remember {mutableStateOf(defaultArtist)}
    var loading by remember {mutableStateOf(false)}
    var searched by remember {mutableStateOf(false)}
    var error by remember {mutableStateOf("")}
    var results by remember {mutableStateOf<List<LyricsTrack>>(emptyList())}
    var selected by remember {mutableStateOf<LyricsTrack?>(null)}
    AlertDialog(
        onDismissRequest=onClose,title={Text("Buscar letra da música")},
        text={
            Column(Modifier.fillMaxWidth().heightIn(max=480.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text("Catálogo LRCLIB • escolha a versão que corresponde à gravação.",color=Muted,fontSize=13.sp)
                OutlinedTextField(value=title,onValueChange={title=it.take(160);selected=null},singleLine=true,label={Text("Título")},enabled=!loading,modifier=Modifier.fillMaxWidth())
                OutlinedTextField(value=artist,onValueChange={artist=it.take(160);selected=null},singleLine=true,label={Text("Artista")},enabled=!loading,modifier=Modifier.fillMaxWidth())
                Button(enabled=title.isNotBlank()&&!loading,modifier=Modifier.fillMaxWidth(),onClick={
                    loading=true;searched=false;error="";selected=null;results=emptyList()
                    val t=title;val a=artist
                    scope.launch{
                        try{results=withContext(Dispatchers.IO){LyricsCatalog.search(t,a,videoDuration)};searched=true}
                        catch(e:java.io.IOException){error=e.message?:"Não foi possível acessar o catálogo."}
                        catch(e:kotlinx.coroutines.CancellationException){throw e}
                        catch(_:Exception){error="Não foi possível consultar LRCLIB. Tente mais tarde."}
                        finally{loading=false}
                    }
                }){Text(if(loading)"Buscando..." else "Buscar no catálogo")}
                if(loading)LinearProgressIndicator(modifier=Modifier.fillMaxWidth())
                if(error.isNotBlank())Text(error,color=Coral,fontSize=13.sp)
                if(searched&&results.isEmpty())Text("Nenhuma letra encontrada. Confira o título e artista ou importe um arquivo.",color=Muted,fontSize=13.sp)
                if(results.isNotEmpty()){
                    if(videoDuration>0)Text("Vídeo selecionado: ${durationLabel(videoDuration)}",color=Muted,fontSize=12.sp)
                    results.forEach{track->
                        val mismatch=videoDuration>0&&track.durationMs>0&&abs(track.durationMs-videoDuration)>2500
                        Surface(shape=MaterialTheme.shapes.medium,color=if(selected?.id==track.id)Raised else Panel,onClick={selected=track},modifier=Modifier.fillMaxWidth()){
                            Row(Modifier.padding(10.dp),verticalAlignment=Alignment.CenterVertically){
                                RadioButton(selected=selected?.id==track.id,onClick={selected=track})
                                Column(Modifier.weight(1f)){
                                    Text(track.title,fontWeight=FontWeight.Bold,fontSize=15.sp)
                                    Text(track.artist+" • "+durationLabel(track.durationMs),color=Muted,fontSize=12.sp)
                                    if(track.album.isNotBlank())Text(track.album,color=Muted,fontSize=12.sp,maxLines=2)
                                    Text(if(track.hasSync)"Letra sincronizada" else "Letra sem tempos",color=if(track.hasSync)Lime else Muted,fontSize=12.sp)
                                    if(mismatch)Text("Duração diferente. Confira a versão.",color=Coral,fontSize=12.sp)
                                }
                            }
                        }
                    }
                }
                Text("A busca envia título e artista ao LRCLIB. A letra selecionada fica no celular. Use apenas versões que você tem autorização para utilizar.",color=Muted,fontSize=11.sp)
            }
        },confirmButton={TextButton(enabled=selected!=null&&!loading,onClick={selected?.let(onChoose)}){Text("Usar esta letra")}},
        dismissButton={TextButton(onClick=onClose){Text("Cancelar")}}
    )
}
