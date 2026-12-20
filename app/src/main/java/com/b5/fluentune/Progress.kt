package com.b5.fluentune

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate

data class Review(val step:Int,val due:Long)
data class SkillStat(val right:Int=0,val attempts:Int=0) {
    val accuracy get()=if(attempts==0) 0 else right*100/attempts
}
data class Progress(
    val xp:Int=0,
    val streak:Int=0,
    val lastDay:Long=-1,
    val today:Int=0,
    val goal:Int=10,
    val level:String="A0",
    val scores:Map<String,Int> = emptyMap(),
    val reviews:Map<String,Review> = emptyMap(),
    val lastPractice:Map<String,Long> = emptyMap(),
    val lastReward:Map<String,Long> = emptyMap(),
    val skills:Map<String,SkillStat> = emptyMap(),
    val songScores:Map<String,Int> = emptyMap()
) {
    val day get()=LocalDate.now().toEpochDay()
    val daily get()=if(day==lastDay)today else 0
    val currentStreak get()=if(lastDay>=day-1)streak else 0
    val mastered get()=scores.count{it.value>=75}
    val songsCompleted get()=songScores.count{it.value>=75}
    val consolidated get()=Curriculum.lessons.count { l ->
        val qs=Curriculum.questionsFor(l)
        (scores[l.id]?:0)>=75 && qs.count{(reviews[it.id]?.step?:0)>=3}>=qs.size*3/4
    }
    fun dueQuestions()=Curriculum.reviewQuestions.filter{(reviews[it.id]?.due?:Long.MAX_VALUE)<=day}
        .sortedWith(compareBy({reviews[it.id]?.step?:0},{reviews[it.id]?.due?:0L}))
    fun skillQuestions(skill:Skill?,limit:Int=10):List<Question> {
        val pool=Curriculum.forLevel(level).filter{skill==null || it.kind.skill()==skill}
        val due=dueQuestions().filter{it in pool}
        val fresh=pool.filter{lastPractice[it.id]!=day && it !in due}
        val prioritized=if(skill==null) fresh.sortedWith(compareBy({skills[it.kind.skill().name]?.accuracy?:0},{reviews[it.id]?.step?:0})) else fresh.sortedBy{reviews[it.id]?.step?:0}
        return (due+prioritized+pool).distinctBy{it.id}.take(limit)
    }
    fun record(questions:List<Question>,answers:List<Boolean?>,lesson:Lesson?,songId:String?=null):Progress {
        val marked=questions.zip(answers).filter{it.second!=null}
        if(marked.isEmpty())return this
        val newReviews=reviews.toMutableMap()
        val practiced=lastPractice.toMutableMap()
        val rewarded=lastReward.toMutableMap()
        val skillStats=skills.toMutableMap()
        var points=0
        var uniqueToday=0
        marked.forEach { (q,right) ->
            val old=newReviews[q.id]
            // Only spaced retrieval advances the interval. A wrong answer always returns to review.
            if(right!=true)newReviews[q.id]=Review(0,day)
            else if(old==null || old.due<=day)newReviews[q.id]=Review(((old?.step?:0)+1).coerceAtMost(6),day+reviewInterval(old?.step?:0,true))
            // Repeating an already-paid or not-due exercise cannot farm XP.
            if(right==true && rewarded[q.id]!=day && (old==null || old.due<=day)) {
                points+=10;rewarded[q.id]=day
            }
            if(practiced[q.id]!=day) {
                uniqueToday++
                val key=q.kind.skill().name
                val prior=skillStats[key]?:SkillStat()
                skillStats[key]=SkillStat(prior.right+if(right==true)1 else 0,prior.attempts+1)
            }
            practiced[q.id]=day
        }
        val newScore=answers.count{it==true}*100/questions.size.coerceAtLeast(1)
        val newScores=scores.toMutableMap()
        val music=songScores.toMutableMap()
        if(lesson!=null)newScores[lesson.id]=maxOf(newScores[lesson.id]?:0,newScore)
        if(songId!=null)music[songId]=maxOf(music[songId]?:0,newScore)
        val newStreak=when(lastDay){day->streak;day-1->streak+1;else->1}
        return copy(xp=xp+points,streak=newStreak,lastDay=day,today=daily+uniqueToday,scores=newScores,reviews=newReviews,lastPractice=practiced,lastReward=rewarded,skills=skillStats,songScores=music)
    }
}

class ProgressStore(context:Context) {
    private val prefs=context.getSharedPreferences("fluentune_progress_v1",Context.MODE_PRIVATE)
    fun load():Progress = try {
        val j=JSONObject(prefs.getString("progress","{}") ?: "{}")
        fun obj(key:String)=j.optJSONObject(key)?:JSONObject()
        fun ints(key:String)=obj(key).let{ob->ob.keys().asSequence().associateWith{ob.optInt(it)}}
        fun longs(key:String)=obj(key).let{ob->ob.keys().asSequence().associateWith{ob.optLong(it,-1)}}
        val r=obj("reviews");val sk=obj("skills")
        Progress(j.optInt("xp"),j.optInt("streak"),j.optLong("lastDay",-1),j.optInt("today"),j.optInt("goal",10).coerceIn(5,50),
            j.optString("level","A0").takeIf{code->Curriculum.levels.any{it.code==code}}?:"A0",ints("scores"),
            r.keys().asSequence().associateWith { val v=r.getJSONObject(it);Review(v.optInt("step"),v.optLong("due")) },
            longs("lastPractice"),longs("lastReward"),
            sk.keys().asSequence().associateWith{ val v=sk.getJSONObject(it);SkillStat(v.optInt("right"),v.optInt("attempts")) },ints("songScores"))
    }catch(_:Exception){Progress()}
    fun save(p:Progress) {
        val r=JSONObject();p.reviews.forEach{(id,v)->r.put(id,JSONObject().put("step",v.step).put("due",v.due))}
        val sk=JSONObject();p.skills.forEach{(id,v)->sk.put(id,JSONObject().put("right",v.right).put("attempts",v.attempts))}
        val j=JSONObject().put("xp",p.xp).put("streak",p.streak).put("lastDay",p.lastDay).put("today",p.today).put("goal",p.goal)
            .put("level",p.level).put("scores",JSONObject(p.scores)).put("reviews",r)
            .put("lastPractice",JSONObject(p.lastPractice)).put("lastReward",JSONObject(p.lastReward)).put("skills",sk).put("songScores",JSONObject(p.songScores))
        prefs.edit().putString("progress",j.toString()).apply()
    }
}
