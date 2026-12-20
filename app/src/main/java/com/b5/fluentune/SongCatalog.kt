package com.b5.fluentune

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

data class SongWord(val word:String,val meaning:String)
data class SongLesson(
    val id:String,val title:String,val artist:String,val genre:String,val level:String,val videoId:String,
    val mission:String,val words:List<SongWord>,val sample:Phrase,val themeQuestion:String,
    val themeOptions:List<String>,val grammar:String,val grammarOptions:List<String>
) {
    val watchUrl get() = "https://www.youtube.com/watch?v=$videoId"
}

/** Official artist/label videos. No song lyrics are stored or extracted.
 * Language exercises, examples and interpretations are original teaching material.
 */
object SongCatalog {
    private val source = """
S1|Three Little Birds|Bob Marley & The Wailers|Reggae|A1|HNBCVM4KbUM|Na primeira escuta, observe a repetição e o sentimento de tranquilidade. Depois procure palavras relacionadas à manhã e às emoções.|worry~preocupar-se;calm~calmo;morning~manhã;hope~esperança|I feel calm when I hear music.~Sinto-me calmo quando ouço música.|Qual sentimento predomina na canção?|Tranquilidade e esperança~Raiva e vingança~Pressa para trabalhar~Medo de viajar|Don't ___ about small problems.|worry~worries~worried~worrying
S2|Happy|Pharrell Williams|Pop|A1|ZbZSe6N_BXs|Ouça o contraste entre partes rápidas e repetidas. Identifique palavras relacionadas ao bem-estar e observe expressões de sentimento.|happy~feliz;feeling~sentimento;dance~dançar;joy~alegria|We dance when we feel joyful.~Dançamos quando nos sentimos alegres.|Qual é o tema mais evidente?|Felicidade e celebração~Solidão no inverno~Uma viagem de trem~A rotina de trabalho|She ___ happy today.|is~am~are~be
S3|What a Wonderful World|Louis Armstrong|Jazz / soul|A1|rBrd_3VMC3c|Escute como a canção descreve o mundo ao redor. Observe imagens da natureza e palavras relacionadas a cores e pessoas.|wonderful~maravilhoso;sky~céu;friend~amigo;beautiful~bonito|We saw a beautiful sky this morning.~Vimos um céu bonito esta manhã.|O tema principal é...?|Apreciação das coisas simples da vida~Medo da natureza~Competição esportiva~Crítica a uma escola|It is a ___ day.|beautiful~beautifully~beauty~beautify
S4|Count on Me|Bruno Mars|Pop acústico|A2|6k8cpUkKK4c|Escute pensando no significado de amizade e apoio. Observe verbos modais e expressões de promessa; confira o contexto pelo vídeo oficial.|count on~contar com;trust~confiar;help~ajudar;promise~prometer|You can count on your friends in difficult moments.~Você pode contar com seus amigos em momentos difíceis.|Qual relação é central?|Amizade e apoio mútuo~Competição e fama~Viagem espacial~Compra de uma casa|You can ___ me tomorrow.|call~calls~called~calling
S5|Here Comes the Sun|The Beatles|Rock acústico|A2|KQetemT1sWc|Escute imaginando mudanças de estação e de humor. Procure contrastes entre um período difícil e a expectativa de dias melhores.|sunshine~luz do sol;season~estação do ano;change~mudança;warm~quente|After a cold week, the weather is getting warmer.~Depois de uma semana fria, o tempo está ficando mais quente.|Que ideia melhor representa a música?|Renovação e alívio após dificuldades~Preparação para um exame~Disputa por dinheiro~Uma despedida no aeroporto|The days are getting ___.|warmer~warmest~more warm than~warmly
S6|Let It Be|The Beatles|Rock / pop|B1|CGj85pVzRJs|Observe expressões de aceitação, consolo e conselhos. Depois pense em uma situação em que aceitar uma mudança pode ser útil.|accept~aceitar;wisdom~sabedoria;peace~paz;guidance~orientação|Sometimes we need to accept what we cannot change.~Às vezes precisamos aceitar o que não podemos mudar.|Qual ideia predomina?|Aceitação diante de dificuldades~Uma competição de dança~Um convite para viajar~Um debate científico|We need ___ what we cannot change.|to accept~accepted~accepts~to accepting
S7|Fix You|Coldplay|Rock alternativo|B1|k4V3Mo61fJM|Na primeira escuta, observe mudanças de intensidade. Depois identifique o contraste emocional entre dificuldades e apoio.|support~apoio;loss~perda;comfort~consolo;effort~esforço|I will support you if you need help.~Vou apoiar você se precisar de ajuda.|Que tema é mais adequado?|Apoiar alguém em momentos difíceis~Decorar uma casa~Comprar ingressos~Estudar história|If you feel overwhelmed, I ___ help you.|will~would have yesterday~was~am to
S8|Someone Like You|Adele|Soul / balada|B1|hLQl3WQQoQ0|Ouça tentando distinguir passado de presente. Observe a emoção e pense em como expressar lembranças e sentimentos em inglês.|memory~lembrança;regret~arrependimento;relationship~relacionamento;move on~seguir em frente|She remembered their friendship and decided to move on.~Ela lembrou da amizade e decidiu seguir em frente.|Que experiência a canção aborda?|Lembranças e o fim de um relacionamento~Primeiro dia de trabalho~Uma viagem escolar~Mudança de estação|She ___ him at a party last year.|met~meet~has meet~meeting
S9|Imagine|John Lennon|Pop / rock|B2|rAn-AWXtHv0|Observe como o cantor propõe imaginar um mundo diferente. Pense no uso de hipóteses e valores coletivos.|imagine~imaginar;unity~união;possibility~possibilidade;ideal~ideal|If people listened to each other, the world might be different.~Se as pessoas se ouvissem, o mundo poderia ser diferente.|Qual interpretação é mais adequada?|Imaginar uma sociedade em paz e união~Fazer planos para um negócio~Ensinar regras de trânsito~Descrever um prato|If we had more time, we ___ discuss the issue.|would~will yesterday~had~are
S10|Fast Car|Tracy Chapman|Folk rock|B2|AIOAlaACuv4|Preste atenção à narrativa e às mudanças de perspectiva. Relacione expectativas de mudança com dificuldades da vida cotidiana.|opportunity~oportunidade;escape~escapar;responsibility~responsabilidade;struggle~luta|She hoped that a new job would give her more opportunities.~Ela esperava que um novo emprego lhe desse mais oportunidades.|Qual leitura respeita melhor a narrativa?|Desejo de melhorar de vida diante de dificuldades~Celebração exclusiva de carros esportivos~Conto de fantasia medieval~Instruções de direção|She hoped that things ___ improve.|would~will always to~improving~improves
S11|Counting Stars|OneRepublic|Pop rock|C1|hT_nvWreIhg|Ouça procurando contrastes entre ambição, sonhos e valores materiais. Explique em suas palavras a tensão entre diferentes formas de sucesso.|ambition~ambição;wealth~riqueza;fulfilment~realização;priorities~prioridades|Financial success does not necessarily bring personal fulfilment.~O sucesso financeiro não traz necessariamente realização pessoal.|Qual tensão é mais plausível?|Ambição material e busca de realização~Regras de um campeonato~Uma visita ao parque~A programação de uma escola|Money does not ___ guarantee happiness.|necessarily~necessary~necessity~necessitate
S12|The Sound of Silence|Simon & Garfunkel|Folk rock|C2|NAEppFUWLfc|Escute as imagens e os contrastes. Pense na diferença entre comunicação superficial e compreensão, e em como metáforas podem influenciar uma interpretação.|alienation~alienação;isolation~isolamento;metaphor~metáfora;connection~conexão|The metaphor suggests a lack of meaningful communication.~A metáfora sugere falta de comunicação significativa.|Qual interpretação é sustentada pelo contraste central?|Isolamento e limites da comunicação~Celebração literal de uma academia~Receita culinária~Descrição técnica de um instrumento|The imagery ___ a sense of isolation.|evokes~evoke~evoking to~evoked to
""".trimIndent()
    val songs=source.lines().filter{it.isNotBlank()}.map { line ->
        val s=line.split('|')
        SongLesson(s[0],s[1],s[2],s[3],s[4],s[5],s[6],s[7].split(';').map{ val w=it.split('~');SongWord(w[0],w[1]) },
            s[8].split('~').let{Phrase(it[0],it[1])},s[9],s[10].split('~'),s[11],s[12].split('~'))
    }
    val questions:List<Question> by lazy { songs.flatMap(::build) }
    fun questionsFor(song:SongLesson)=questions.filter{it.lessonId==song.id}
    private fun build(s:SongLesson):List<Question> {
        fun mix(v:List<String>,i:Int)=v.shuffled(kotlin.random.Random(s.id.hashCode()+i))
        return listOf(
            Question("${s.id}-0",s.id,Kind.READING,s.themeQuestion,"Após assistir ao vídeo, escolha a interpretação mais plausível.",s.themeOptions.first(),mix(s.themeOptions,0),explanation="Uma interpretação possível: "+s.themeOptions.first()+". Compare-a com o contexto do vídeo."),
            *s.words.mapIndexed { i,w -> Question("${s.id}-${i+1}",s.id,Kind.MEANING,"Qual o sentido desta expressão?",w.word,w.meaning,mix(s.words.map{it.meaning},i+1),w.word,w.word+" — "+w.meaning) }.toTypedArray(),
            Question("${s.id}-5",s.id,Kind.GRAMMAR,"Aplique a estrutura a uma frase nova.",s.grammar,s.grammarOptions.first(),mix(s.grammarOptions,5),explanation="Resposta: "+s.grammarOptions.first()+". Esta é uma frase didática original, não um verso da música."),
            Question("${s.id}-6",s.id,Kind.ORDER,"Monte a frase didática.",s.sample.pt,s.sample.en,explanation=s.sample.en+" — "+s.sample.pt),
            Question("${s.id}-7",s.id,Kind.SPEAK,"Pratique a fala.",s.sample.en,s.sample.en,audio=s.sample.en,explanation=s.sample.pt)
        )
    }
}

/** Restrict all accepted imports to a single, validated public YouTube video ID. */
fun youtubeVideoId(raw:String):String? {
    val trimmed=raw.trim()
    val pattern=Regex("^[A-Za-z0-9_-]{11}$")
    if(pattern.matches(trimmed))return trimmed
    return try {
        val u=URI(trimmed)
        if(u.scheme!="https" && u.scheme!="http")return null
        if(u.userInfo!=null || u.port!=-1)return null
        val host=u.host?.lowercase() ?: return null
        val paths=u.path.orEmpty().trim('/').split('/')
        val id=when(host) {
            "youtu.be" -> paths.firstOrNull()
            "youtube.com","www.youtube.com","m.youtube.com","music.youtube.com" -> when(paths.firstOrNull()) {
                "watch" -> u.rawQuery?.split('&')?.firstOrNull{it.startsWith("v=")}?.substringAfter('=')?.let{URLDecoder.decode(it,StandardCharsets.UTF_8.name())}
                "shorts","embed","live" -> paths.getOrNull(1)
                else -> null
            }
            else -> null
        }
        id?.takeIf{pattern.matches(it)}
    }catch(_:Exception){null}
}
