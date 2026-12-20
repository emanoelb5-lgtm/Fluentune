package com.b5.fluentune

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate

data class Review(val step: Int, val due: Long)
data class Progress(
    val xp:Int = 0,
    val streak:Int = 0,
    val lastDay:Long = -1,
    val today:Int = 0,
    val goal:Int = 10,
    val level:String = "A0",
    val scores:Map<String,Int> = emptyMap(),
    val reviews:Map<String,Review> = emptyMap()
) {
    val day get() = LocalDate.now().toEpochDay()
    val daily get() = if (day==lastDay) today else 0
    val currentStreak get() = if (lastDay >= day-1) streak else 0
    val mastered get() = scores.count { it.value >= 75 }
    fun dueQuestions() = Curriculum.questions.filter { (reviews[it.id]?.due ?: Long.MAX_VALUE) <= day }
    fun record(questions:List<Question>, answers:List<Boolean?>, lesson:Lesson?):Progress {
        val marked = questions.zip(answers).filter { it.second != null }
        if (marked.isEmpty()) return this
        val newReviews = reviews.toMutableMap()
        marked.forEach { (q, right) ->
            val oldStep = newReviews[q.id]?.step ?: 0
            newReviews[q.id] = if (right == true) Review((oldStep+1).coerceAtMost(6),day+reviewInterval(oldStep,true)) else Review(0,day)
        }
        val points = marked.count { it.second==true }*10
        val newScore = answers.count { it==true }*100/questions.size.coerceAtLeast(1)
        val newScores = scores.toMutableMap()
        if (lesson!=null) newScores[lesson.id] = maxOf(newScores[lesson.id] ?: 0,newScore)
        val newStreak = when(lastDay) { day -> streak; day-1 -> streak+1; else -> 1 }
        return copy(xp=xp+points, streak=newStreak,lastDay=day,today=daily+marked.size,scores=newScores,reviews=newReviews)
    }
}

class ProgressStore(context: Context) {
    private val prefs=context.getSharedPreferences("fluentune_progress_v1", Context.MODE_PRIVATE)
    fun load():Progress = try {
        val j=JSONObject(prefs.getString("progress","{}") ?: "{}")
        val s=j.optJSONObject("scores") ?: JSONObject()
        val r=j.optJSONObject("reviews") ?: JSONObject()
        Progress(j.optInt("xp"),j.optInt("streak"),j.optLong("lastDay",-1),j.optInt("today"),j.optInt("goal",10),j.optString("level","A0"),
            s.keys().asSequence().associateWith { s.optInt(it) },
            r.keys().asSequence().associateWith { val v=r.getJSONObject(it); Review(v.optInt("step"),v.optLong("due")) })
    } catch (_:Exception) { Progress() }
    fun save(p:Progress) {
        val r=JSONObject()
        p.reviews.forEach { (id,v) -> r.put(id,JSONObject().put("step",v.step).put("due",v.due)) }
        val j=JSONObject().put("xp",p.xp).put("streak",p.streak).put("lastDay",p.lastDay).put("today",p.today).put("goal",p.goal).put("level",p.level).put("scores",JSONObject(p.scores)).put("reviews",r)
        prefs.edit().putString("progress",j.toString()).apply()
    }
}
