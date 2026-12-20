package com.b5.fluentune

import org.junit.Assert.*
import org.junit.Test

class CurriculumTest {
    @Test fun curriculumIntegrity() {
        assertEquals(7,Curriculum.levels.size)
        assertEquals(70,Curriculum.lessons.size)
        assertEquals(840,Curriculum.questions.size)
        assertEquals(840,Curriculum.questions.map{it.id}.toSet().size)
        Curriculum.levels.forEach{l->assertEquals(10,Curriculum.lessons.count{it.level==l.code})}
        Curriculum.lessons.forEach { lesson ->
            assertEquals(3,lesson.phrases.size)
            assertEquals(12,Curriculum.questionsFor(lesson).size)
            assertEquals(Skill.entries.toSet(),Curriculum.questionsFor(lesson).map{it.kind.skill()}.toSet())
            assertTrue(lesson.phrases.any{it.en==lesson.response})
        }
        Curriculum.reviewQuestions.forEach { q ->
            assertTrue(q.answer.isNotBlank())
            if(q.options.isNotEmpty()) {
                assertEquals(4,q.options.size)
                assertEquals(4,q.options.toSet().size)
                assertTrue(q.answer in q.options)
            }
        }
    }
    @Test fun songIntegrity(){
        assertEquals(12,SongCatalog.songs.size)
        assertEquals(96,SongCatalog.questions.size)
        assertEquals(936,Curriculum.reviewQuestions.size)
        assertEquals(936,Curriculum.reviewQuestions.map{it.id}.toSet().size)
        SongCatalog.songs.forEach { song->
            assertEquals(song.videoId,youtubeVideoId(song.watchUrl))
            assertEquals(8,SongCatalog.questionsFor(song).size)
            assertEquals(4,song.words.size)
        }
    }
    @Test fun videoValidation(){
        assertEquals("6k8cpUkKK4c",youtubeVideoId("https://youtu.be/6k8cpUkKK4c?si=abc"))
        assertEquals("6k8cpUkKK4c",youtubeVideoId("https://www.youtube.com/watch?t=3&v=6k8cpUkKK4c"))
        assertEquals("HNBCVM4KbUM",youtubeVideoId("https://www.youtube.com/shorts/HNBCVM4KbUM"))
        assertNull(youtubeVideoId("https://evil.test/watch?v=6k8cpUkKK4c"))
        assertNull(youtubeVideoId("https://youtube.com.evil.test/watch?v=6k8cpUkKK4c"))
        assertNull(youtubeVideoId("javascript:alert(1)"))
        assertNull(youtubeVideoId("https://youtu.be/too-short"))
    }
    @Test fun normalizedComparison() {
        assertTrue(correct("I’m from Brazil!", "I am from Brazil."))
        assertTrue(correct("  Hello, my name is Ana.  ","HELLO MY NAME IS ANA"))
        assertFalse(correct("I was here", "I am here"))
        assertTrue(correct("If I had studied", "If I’d studied"))
        assertTrue(correct("She is happy", "She’s happy"))
        assertTrue(correct("I have 2 apples", "I have two apples"))
    }
    @Test fun spacing() {
        assertEquals(0,reviewInterval(5,false))
        assertEquals(1,reviewInterval(0,true))
        assertEquals(14,reviewInterval(3,true))
        assertEquals(60,reviewInterval(30,true))
    }
    @Test fun placement(){
        assertEquals(14,Curriculum.placement.size)
        assertEquals("A1",Curriculum.suggestedLevel(listOf(true,true,false,true)))
        assertEquals("A0",Curriculum.suggestedLevel(listOf(true,false)))
        assertEquals("C2",Curriculum.suggestedLevel(List(14){true}))
    }
    @Test fun xpDailyAndSpacedReview(){
        val q=Curriculum.questions.first()
        val first=Progress().record(listOf(q),listOf(true),null)
        assertEquals(10,first.xp);assertEquals(1,first.daily)
        assertEquals(1,first.reviews.getValue(q.id).step)
        val repeated=first.record(listOf(q),listOf(true),null)
        assertEquals(first.xp,repeated.xp);assertEquals(first.daily,repeated.daily)
        assertEquals(1,repeated.reviews.getValue(q.id).step)
        val incorrect=repeated.record(listOf(q),listOf(false),null)
        assertEquals(0,incorrect.reviews.getValue(q.id).step)
        assertTrue(q in incorrect.dueQuestions())
        val corrected=incorrect.record(listOf(q),listOf(true),null)
        assertEquals(first.xp,corrected.xp);assertEquals(first.skills,corrected.skills)
    }
    @Test fun adaptivePractice(){
        val p=Progress(level="B1")
        assertEquals(10,p.skillQuestions(null).size)
        assertTrue(p.skillQuestions(Skill.READING).all{it.kind==Kind.READING})
        val q=Curriculum.forLevel("B1").first()
        val failed=p.record(listOf(q),listOf(false),null)
        assertEquals(q,failed.skillQuestions(null).first())
    }
}
