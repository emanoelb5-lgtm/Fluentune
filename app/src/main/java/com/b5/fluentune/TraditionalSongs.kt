package com.b5.fluentune

/** Historical public-domain texts; links point to modern performances through the official player.
 * Each recording can differ in order/repetition. Times are intentionally not invented.
 */
object TraditionalSongs {
    val videos=listOf(
        SavedVideo("C2arm5ydeJc","Amazing Grace • John Newton (1772)"),
        SavedVideo("iCCY5HOxLno","Danny Boy • Frederic Weatherly (1913)"),
        SavedVideo("NHqLRZ95tMM","My Bonnie Lies Over the Ocean • tradicional")
    )
    private val texts=mapOf(
        "C2arm5ydeJc" to """
Amazing grace, how sweet the sound || Graça maravilhosa, quão doce é o som
That saved a wretch like me || Que salvou alguém miserável como eu
I once was lost, but now am found || Eu estava perdido, mas agora fui encontrado
Was blind, but now I see || Era cego, mas agora vejo
'Twas grace that taught my heart to fear || Foi a graça que ensinou meu coração a temer
And grace my fears relieved || E a graça aliviou meus temores
How precious did that grace appear || Quão preciosa aquela graça se revelou
The hour I first believed || Na hora em que acreditei pela primeira vez
""".trimIndent(),
        "iCCY5HOxLno" to """
Oh, Danny boy, the pipes, the pipes are calling || Oh, Danny, as gaitas estão chamando
From glen to glen, and down the mountain side || De vale em vale, descendo a encosta da montanha
The summer's gone, and all the roses falling || O verão passou e todas as rosas caem
'Tis you, 'tis you must go and I must bide || Você é quem deve partir, e eu devo esperar
But come ye back when summer's in the meadow || Mas volte quando o verão estiver no prado
Or when the valley's hushed and white with snow || Ou quando o vale estiver silencioso e branco de neve
'Tis I'll be here in sunshine or in shadow || Estarei aqui, no sol ou na sombra
Oh, Danny boy, oh, Danny boy, I love you so || Oh, Danny, oh, Danny, eu te amo tanto
""".trimIndent(),
        "NHqLRZ95tMM" to """
My Bonnie lies over the ocean || Minha amada está do outro lado do oceano
My Bonnie lies over the sea || Minha amada está do outro lado do mar
My Bonnie lies over the ocean || Minha amada está do outro lado do oceano
Oh, bring back my Bonnie to me || Oh, traga minha amada de volta para mim
Bring back, bring back || Traga de volta, traga de volta
Oh, bring back my Bonnie to me, to me || Oh, traga minha amada de volta para mim
Bring back, bring back || Traga de volta, traga de volta
Oh, bring back my Bonnie to me || Oh, traga minha amada de volta para mim
""".trimIndent()
    )
    fun template(id:String,title:String)=texts[id]?.let{LyricsParser.parse(id,title,it)}
}
