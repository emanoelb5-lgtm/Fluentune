package com.b5.fluentune

import android.content.Context
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

data class MusicTaste(val genres:Set<String> = emptySet(),val artists:Set<String> = emptySet(),val completed:Boolean=false,val favoriteVideoIds:Set<String> = emptySet())

data class GenreChoice(val title:String,val detail:String)
object MusicPreferences {
    val genres=listOf(
        GenreChoice("Pop","Hits e refrões"),GenreChoice("Rock","Guitarras e clássicos"),
        GenreChoice("Soul / R&B","Voz e emoção"),GenreChoice("Folk / acústico","Letras e histórias"),
        GenreChoice("Reggae","Ritmos leves"),GenreChoice("Jazz","Swing e clássicos"),
        GenreChoice("Hip-hop / rap","Rimas e ritmo"),GenreChoice("Country","Narrativas e violão"),
        GenreChoice("Gospel","Fé e mensagens"),GenreChoice("Eletrônica","Batidas e melodias")
    )
    val artistChoices=listOf("Adele","Ariana Grande","Avicii","Backstreet Boys","Beyoncé","Billie Eilish","Bob Marley & The Wailers","Bruno Mars","Coldplay","Dua Lipa","Ed Sheeran","Elvis Presley","Eminem","Harry Styles","Imagine Dragons","John Lennon","Justin Bieber","Lady Gaga","Louis Armstrong","Michael Jackson","OneRepublic","Pharrell Williams","Queen","Rihanna","Sam Smith","Simon & Garfunkel","Taylor Swift","The Beatles","Tracy Chapman","Whitney Houston")
    fun norm(text:String)=Normalizer.normalize(text,Normalizer.Form.NFD).replace(Regex("\\p{M}+"),"").lowercase(Locale.ROOT).replace(Regex("[^\\p{L}\\p{N}]+")," ").trim()
    internal fun matchesGenre(choice:String,actual:String):Boolean{
        val a=norm(actual)
        return when(choice){
            "Soul / R&B"->listOf("soul","r b","rnb").any{a.contains(it)}
            "Folk / acústico"->listOf("folk","acustico","acoustic").any{a.contains(it)}
            "Hip-hop / rap"->listOf("hip hop","rap").any{a.contains(it)}
            else->a.contains(norm(choice))
        }
    }
    fun preferenceScore(song:SongLesson,taste:MusicTaste,level:String):Int{
        val artist=if(taste.artists.any{norm(it)==norm(song.artist)})100 else 0
        val genre=if(taste.genres.any{matchesGenre(it,song.genre)})40 else 0
        val levels=listOf("A0","A1","A2","B1","B2","C1","C2")
        val distance=abs(levels.indexOf(level).coerceAtLeast(0)-levels.indexOf(song.level).coerceAtLeast(0))
        val favorite=if(song.videoId in taste.favoriteVideoIds)180 else 0
        return favorite+artist+genre+maxOf(0,12-distance*3)
    }
    fun order(songs:List<SongLesson>,taste:MusicTaste,level:String):List<SongLesson> =
        songs.sortedByDescending{preferenceScore(it,taste,level)}
    fun artistSuggestions(taste:MusicTaste):List<String> =
        (SongCatalog.songs.filter{song->taste.genres.any{matchesGenre(it,song.genre)}}.map{it.artist}+artistChoices+taste.artists).distinctBy(::norm)
}
class MusicTasteStore(context:Context){
    private val prefs=context.getSharedPreferences("fluentune_taste_v1",Context.MODE_PRIVATE)
    fun load()=MusicTaste(prefs.getStringSet("genres",emptySet()).orEmpty().toSet(),prefs.getStringSet("artists",emptySet()).orEmpty().toSet(),prefs.getBoolean("completed",false),prefs.getStringSet("favorite_videos",emptySet()).orEmpty().filter{youtubeVideoId(it)==it}.toSet())
    fun save(taste:MusicTaste){prefs.edit().putStringSet("genres",taste.genres.toSet()).putStringSet("artists",taste.artists.toSet()).putBoolean("completed",taste.completed).putStringSet("favorite_videos",taste.favoriteVideoIds.filter{youtubeVideoId(it)==it}.toSet()).apply()}
}
