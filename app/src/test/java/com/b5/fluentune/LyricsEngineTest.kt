package com.b5.fluentune

import org.junit.Assert.*
import org.junit.Test

class LyricsEngineTest {
    private val id="6k8cpUkKK4c"
    private val raw="""
[ar:Original test content]
[offset:100]
[00:01.20]Morning brings a gentle breeze || A manhã traz uma brisa suave
[00:04.005][00:09.000]We walk across the quiet street || Caminhamos pela rua tranquila
[00:06.5]<00:06.50>Sing the words and try again || Cante as palavras e tente novamente
""".trimIndent()
    @Test fun lrcParserAndClock() {
        val d=LyricsParser.parse(id,"Example",raw)
        assertEquals(listOf(1300L,4105L,6600L,9100L),d.lines.map{it.startMs})
        assertEquals(-1,d.activeIndex(1299))
        assertEquals(0,d.activeIndex(1300))
        assertEquals(1,d.activeIndex(5000))
        assertEquals(3,d.activeIndex(9200))
        assertEquals(6600L,d.clipEnd(1))
        assertTrue(d.fullyTimed)
        assertEquals("A manhã traz uma brisa suave",d.lines[0].translation)
    }
    @Test fun plainAndMark(){
        val doc=LyricsParser.parse(id,"Example","One more morning\nI can see you\nWe go together")
        assertEquals(0,doc.timedCount)
        val first=doc.mark(0,2000)!!
        assertNull(first.mark(1,1000));assertNotNull(first.mark(1,5000))
        val timed=first.mark(1,5000)!!.mark(2,9000)!!
        assertEquals(3,timed.timedCount)
        assertEquals(2500L,timed.shift(500).lines[0].startMs)
        val exported=LyricsParser.parse(id,"Example",LyricsParser.export(timed))
        assertEquals(timed.lines,exported.lines)
    }
    @Test fun questionsFromActualImportedLines(){
        val d=LyricsParser.parse(id,"Example",raw)
        val exercises=LyricsEngine.questions(d)
        assertTrue(exercises.any{it.mode==LyricMode.GAP})
        assertTrue(exercises.any{it.mode==LyricMode.DICTATION})
        assertTrue(exercises.any{it.mode==LyricMode.ORDER})
        exercises.forEach{e->
            assertTrue(d.lines[e.index].text.contains(e.q.answer)||e.mode==LyricMode.MEANING)
            if(e.q.options.isNotEmpty())assertTrue(e.q.options.contains(e.q.answer))
        }
        assertEquals(exercises.size,exercises.map{it.q.id}.toSet().size)
        assertTrue(LyricsEngine.session(d,null,emptyMap(),0,dueOnly=true).isEmpty())
        val first=exercises.first()
        val due=LyricsEngine.session(d,null,mapOf(first.q.id to Review(0,0)),0,dueOnly=true)
        assertEquals(listOf(first.q.id),due.map{it.q.id})
    }
    @Test fun prefersCorrectRecording(){
        fun track(id:Long,title:String,artist:String,time:Long,synced:Boolean)=
            LyricsTrack(id,title,artist,"Test album",time,"Original fixture",if(synced)"[00:03.0] Original fixture" else "")
        val preferred=track(1,"Example Song","Example Artist",180000,true)
        val longer=track(2,"Example Song","Example Artist",230000,true)
        val wrongArtist=track(3,"Example Song","Different Artist",180000,true)
        val noTime=track(4,"Example Song","Example Artist",180000,false)
        assertEquals(listOf(1L,2L,4L,3L),LyricsCatalog.ranked(listOf(wrongArtist,noTime,longer,preferred),"Example Song","Example Artist",180000).map{it.id})
    }
    @Test fun historicalTemplates(){
        TraditionalSongs.videos.forEach{
            val doc=TraditionalSongs.template(it.videoId,it.title)!!
            assertTrue(doc.lines.size>=8)
            assertEquals(0,doc.timedCount)
            assertTrue(doc.lines.all{line->line.translation.isNotBlank()})
        }
    }
}
