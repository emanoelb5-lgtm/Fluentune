package com.b5.fluentune

import java.security.MessageDigest
import java.util.Locale

data class LyricLine(val text:String,val startMs:Long?=null,val translation:String="",val autoTranslation:Boolean=false)
data class LyricsDocument(val videoId:String,val title:String,val lines:List<LyricLine>,val source:String="",val referenceDurationMs:Long=0L,val artist:String="") {
    val timedCount get()=lines.count{it.startMs!=null}
    val fullyTimed get()=lines.isNotEmpty()&&timedCount==lines.size
    fun activeIndex(position:Long):Int {
        // Last timestamp <= playback time, even if the recording contains repeated lines.
        var active=-1
        lines.forEachIndexed{i,line->
            if(line.startMs!=null && line.startMs<=position &&
                (active<0 || line.startMs>=lines[active].startMs!!)) active=i
        }
        return active
    }
    fun clipEnd(index:Int,duration:Long=0L):Long? {
        val start=lines.getOrNull(index)?.startMs?:return null
        return lines.drop(index+1).mapNotNull{it.startMs}.firstOrNull{it>start}
            ?:duration.takeIf{it>start}
    }
    fun mark(index:Int,ms:Long):LyricsDocument?{
        if(index !in lines.indices || ms<0 || ms>MAX_MS)return null
        val previous=lines.take(index).mapNotNull{it.startMs}.lastOrNull()
        val following=lines.drop(index+1).mapNotNull{it.startMs}.firstOrNull()
        if(previous!=null&&ms<previous || following!=null&&ms>following)return null
        return copy(lines=lines.mapIndexed{i,l->if(i==index)l.copy(startMs=ms)else l})
    }
    fun shift(delta:Long)=copy(lines=lines.map{it.copy(startMs=it.startMs?.let{time->(time+delta).coerceIn(0,MAX_MS)})})
    companion object { const val MAX_MS=6L*60*60*1000 }
}
object LyricsParser {
    private val stamp=Regex("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?\\]")
    private val metadata=Regex("^\\[[a-zA-Z]+:.*]$")
    private val offset=Regex("^\\[offset:([+-]?\\d+)]$",RegexOption.IGNORE_CASE)
    private val enhanced=Regex("<\\d{1,3}:\\d{1,2}(?:[.:]\\d{1,3})?>")
    const val MAX_LINES=600
    const val MAX_CHARS=120000
    /**
     * Supports LRC, multiple timestamps per line, offset and enhanced LRC tags.
     * Plain text and "English || Portuguese" are supported without inventing timestamps.
     */
    fun parse(video:String,title:String,raw:String):LyricsDocument {
        val source=raw.take(MAX_CHARS).removePrefix("\uFEFF").lineSequence().map{it.trim()}.toList()
        val correction=source.firstNotNullOfOrNull{offset.matchEntire(it)?.groupValues?.get(1)?.toLongOrNull()}?.coerceIn(-60000,60000)?:0L
        val entries=mutableListOf<LyricLine>()
        for(row in source){
            if(row.isBlank()||metadata.matches(row))continue
            val stamps=stamp.findAll(row).toList()
            val clean=enhanced.replace(stamp.replace(row,""),"").trim()
            if(clean.isBlank())continue
            val pair=clean.split("||",limit=2);val text=pair[0].trim().take(500)
            if(text.isBlank())continue
            val translation=pair.getOrNull(1)?.trim()?.take(500).orEmpty()
            if(stamps.isEmpty())entries.add(LyricLine(text,translation=translation))
            else stamps.forEach{m->
                val minute=m.groupValues[1].toLong();val second=m.groupValues[2].toLong()
                val fraction=m.groupValues[3].padEnd(3,'0').toLongOrNull()?:0L
                if(second<60){
                    val ms=(minute*60000+second*1000+fraction+correction).coerceIn(0,LyricsDocument.MAX_MS)
                    entries.add(LyricLine(text,ms,translation))
                }
            }
            if(entries.size>=MAX_LINES)break
        }
        val limited=entries.take(MAX_LINES)
        // Ordinary LRC may list repeats out of order. Untimed rows remain in their original position.
        val result=if(limited.all{it.startMs!=null})limited.sortedBy{it.startMs} else limited
        return LyricsDocument(video,title.take(100),result)
    }
    fun export(document:LyricsDocument)=document.lines.joinToString("\n"){l->
        val stamp=l.startMs?.let{time->String.format(Locale.ROOT,"[%02d:%02d.%03d]",time/60000,(time/1000)%60,time%1000)}.orEmpty()
        stamp+l.text+if(l.translation.isBlank())"" else " || "+l.translation
    }
}
enum class LyricMode(val label:String){
    GAP("Lacunas"),DICTATION("Ditado"),ORDER("Organizar"),MEANING("Significado")
}
data class LyricExercise(val q:Question,val index:Int,val mode:LyricMode)
object LyricsEngine {
    private val word=Regex("[A-Za-z]+(?:['’][A-Za-z]+)?")
    private val common=setOf("the","and","you","your","that","with","this","have","from","will","been","they","are","was","were","there","what","when","would","could","should","just","into","about")
    private fun key(id:String,l:LyricLine,index:Int):String {
        val digest=MessageDigest.getInstance("SHA-256").digest((l.text+"|"+index).toByteArray(Charsets.UTF_8))
        return "YT-$id-"+digest.take(6).joinToString(""){"%02x".format(it.toInt() and 255)}
    }
    fun questions(doc:LyricsDocument):List<LyricExercise> {
        val all=doc.lines.flatMap{line->word.findAll(line.text).map{it.value}.toList()}.distinctBy{it.lowercase()}
        val translations=doc.lines.map{it.translation}.filter{it.isNotBlank()}.distinct()
        return doc.lines.flatMapIndexed{i,line->
            val words=word.findAll(line.text).toList()
            if(words.size<2)return@flatMapIndexed emptyList()
            val id=key(doc.videoId,line,i)
            val preferred=words.filter{it.value.length>=4&&it.value.lowercase() !in common}
            val blank=(preferred.ifEmpty{words.filter{it.value.length>=3}}.ifEmpty{words})[i%(preferred.ifEmpty{words.filter{it.value.length>=3}}.ifEmpty{words}).size]
            val expected=blank.value
            val peers=all.filter{!it.equals(expected,true)&&it.lowercase() !in common}.sortedBy{kotlin.math.abs(it.length-expected.length)}
            val distractors=peers.take(10).shuffled(kotlin.random.Random(id.hashCode())).take(3)
            val options=if(distractors.size==3)(distractors+expected).shuffled(kotlin.random.Random(id.hashCode()+1))else emptyList()
            buildList {
                add(LyricExercise(Question("$id-gap","YT-${doc.videoId}",Kind.LISTEN,"Escute e complete a letra.",line.text.replaceRange(blank.range,"_____"),expected,options,explanation=line.text),i,LyricMode.GAP))
                if(line.startMs!=null)
                    add(LyricExercise(Question("$id-dict","YT-${doc.videoId}",Kind.LISTEN,"Escreva o trecho que ouviu.","Escute o trecho da gravação original.",line.text,explanation=line.text),i,LyricMode.DICTATION))
                if(words.size in 3..16)
                    add(LyricExercise(Question("$id-order","YT-${doc.videoId}",Kind.ORDER,"Organize as palavras do trecho.",if(line.translation.isBlank())"Escute a gravação e reconstrua a linha." else line.translation,line.text,explanation=line.text),i,LyricMode.ORDER))
                if(line.translation.isNotBlank()&&translations.size>=4){
                    val variants=(listOf(line.translation)+translations.filter{it!=line.translation}.shuffled(kotlin.random.Random(id.hashCode()+7)).take(3)).shuffled(kotlin.random.Random(id.hashCode()+8))
                    add(LyricExercise(Question("$id-meaning-${line.translation.hashCode().toUInt().toString(16)}","YT-${doc.videoId}",Kind.MEANING,"Qual o sentido desta linha?",line.text,line.translation,variants,explanation=if(line.autoTranslation)"Tradução automática: "+line.translation else line.translation),i,LyricMode.MEANING))
                }
            }
        }.distinctBy{it.mode to normalized(doc.lines[it.index].text)}
    }
    fun session(doc:LyricsDocument,mode:LyricMode?,reviews:Map<String,Review>,day:Long,limit:Int=12,dueOnly:Boolean=false):List<LyricExercise>{
        val pool=questions(doc).filter{(mode==null||it.mode==mode)&&(!dueOnly||(reviews[it.q.id]?.due?:Long.MAX_VALUE)<=day)}
        val sorted=pool.sortedWith(compareBy<LyricExercise>({when {
            reviews[it.q.id]?.let{r->r.due<=day}==true->0
            reviews[it.q.id]==null->1
            else->2
        }},{reviews[it.q.id]?.step?:0},{it.index},{(it.mode.ordinal-it.index%LyricMode.entries.size+LyricMode.entries.size)%LyricMode.entries.size}))
        // Mix lines before revisiting any one line, so a prior answer does not trivially reveal the next.
        return (sorted.distinctBy{it.index}+sorted).distinctBy{it.q.id}.take(limit)
    }
}
