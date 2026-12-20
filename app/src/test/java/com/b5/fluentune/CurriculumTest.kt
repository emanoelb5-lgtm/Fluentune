package com.b5.fluentune

import org.junit.Assert.*
import org.junit.Test

class CurriculumTest {
    @Test fun curriculumIntegrity() {
        assertEquals(7,Curriculum.levels.size)
        assertEquals(35,Curriculum.lessons.size)
        assertEquals(280,Curriculum.questions.size)
        assertEquals(280,Curriculum.questions.map{it.id}.toSet().size)
        Curriculum.lessons.forEach { lesson ->
            assertEquals(3,lesson.phrases.size)
            assertEquals(8,Curriculum.questionsFor(lesson).size)
            assertTrue(lesson.phrases.any{it.en==lesson.response})
        }
        Curriculum.questions.forEach { q ->
            assertTrue(q.answer.isNotBlank())
            if(q.options.isNotEmpty()) {
                assertEquals(4,q.options.size)
                assertEquals(4,q.options.toSet().size)
                assertTrue(q.answer in q.options)
            }
        }
    }
    @Test fun normalizedComparison() {
        assertTrue(correct("I’m from Brazil!", "I am from Brazil."))
        assertTrue(correct("  Hello, my name is Ana.  ","HELLO MY NAME IS ANA"))
        assertFalse(correct("I was here", "I am here"))
    }
    @Test fun spacing() {
        assertEquals(0,reviewInterval(5,false))
        assertEquals(1,reviewInterval(0,true))
        assertEquals(14,reviewInterval(3,true))
        assertEquals(60,reviewInterval(30,true))
    }
    @Test fun placementHasOnePerLevel() { assertEquals(7,Curriculum.placement.size) }
}
