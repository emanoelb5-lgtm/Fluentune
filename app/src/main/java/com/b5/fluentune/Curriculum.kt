package com.b5.fluentune

import java.text.Normalizer
import java.util.Locale

data class Level(val code: String, val title: String, val description: String, val color: Long)
data class Phrase(val en: String, val pt: String)
data class Lesson(val id: String, val level: String, val title: String, val focus: String, val tip: String, val phrases: List<Phrase>, val scene: String, val response: String)
data class Question(val id: String, val lessonId: String, val kind: Kind, val prompt: String, val detail: String, val answer: String, val options: List<String> = emptyList(), val audio: String? = null, val explanation: String = "")
enum class Kind(val title: String) { MEANING("Vocabulário"), WRITE("Escrita"), LISTEN("Escuta"), GAP("Gramática"), SPEAK("Fala"), SCENE("Conversação"), RECALL("Revisão"), ORDER("Construção de frase"), GRAMMAR("Gramática aplicada"), READING("Leitura"), LISTEN_CHOICE("Compreensão auditiva") }

object Curriculum {
    val levels = listOf(
        Level("A0", "Primeiros passos", "Comece sem saber nenhuma palavra", 0xFFC6F56D),
        Level("A1", "Vida cotidiana", "Apresente-se e converse em situações simples", 0xFF80D9D0),
        Level("A2", "Explorador", "Conte experiências e resolva situações reais", 0xFF91C7FF),
        Level("B1", "Independência", "Explique opiniões e mantenha uma conversa", 0xFFFFCE85),
        Level("B2", "Confiança", "Argumente e use inglês natural", 0xFFFFA5A5),
        Level("C1", "Expressão avançada", "Explore nuances, registros e ideias abstratas", 0xFFC4B1FF),
        Level("C2", "Precisão", "Trabalhe sutileza, estilo e compreensão crítica", 0xFFF0B8E2)
    )
    private val source = """
A0|Olá, mundo!|Saudações|Use Hello para cumprimentar e I'm (I am) para se apresentar.|Hello, my name is Ana.~Olá, meu nome é Ana.|Nice to meet you.~Prazer em conhecer você.|I'm from Brazil.~Eu sou do Brasil.|Você acaba de conhecer alguém. Como responde a uma apresentação?|Nice to meet you.
A0|Sim, não e obrigado|Cortesia|Please torna pedidos mais educados. Thank you agradece; you're welcome responde ao agradecimento.|Yes, please.~Sim, por favor.|No, thank you.~Não, obrigado.|You're welcome.~De nada.|Alguém agradeceu a sua ajuda. O que você diz?|You're welcome.
A0|Meu pequeno mundo|Objetos e pessoas|This aponta para algo próximo; that aponta para algo distante. A/an vêm antes de substantivos contáveis singulares.|This is my book.~Este é meu livro.|That is a chair.~Aquela é uma cadeira.|I have a pen.~Eu tenho uma caneta.|Mostre seu livro a um colega.|This is my book.
A0|Cores e números|Quantidades|Adjetivos como blue normalmente vêm antes do substantivo. O plural regular termina em s.|I have two apples.~Eu tenho duas maçãs.|The bag is blue.~A bolsa é azul.|I see three birds.~Eu vejo três pássaros.|Diga quantas maçãs você tem.|I have two apples.
A0|O dia começa|Rotina inicial|I + verbo no presente descreve hábitos. Use at antes de um horário.|I wake up at seven.~Eu acordo às sete.|I drink water.~Eu bebo água.|I go to school.~Eu vou à escola.|Seu colega pergunta a que horas você acorda.|I wake up at seven.
A1|Minha família|Possessivos|My, your, his e her indicam posse; is indica estado ou identidade.|My sister is a teacher.~Minha irmã é professora.|His name is Leo.~O nome dele é Leo.|Her father is kind.~O pai dela é gentil.|Apresente a profissão de sua irmã.|My sister is a teacher.
A1|Café da manhã|Comida e pedidos|Use I'd like (I would like) em pedidos. Some indica quantidade não especificada.|I'd like some coffee.~Eu gostaria de um pouco de café.|Do you have any bread?~Você tem algum pão?|Can I have the menu?~Posso ver o cardápio?|Você entra em um restaurante e quer o cardápio.|Can I have the menu?
A1|Na cidade|Direções|Where is...? pergunta localização. Next to significa ao lado de e across from significa em frente a.|Where is the station?~Onde fica a estação?|It's next to the bank.~Fica ao lado do banco.|Turn left at the corner.~Vire à esquerda na esquina.|Você procura a estação de trem.|Where is the station?
A1|O que está acontecendo?|Presente contínuo|Am/is/are + verbo com ing descreve ações em curso. Compare I study com I'm studying.|I'm studying English.~Estou estudando inglês.|She is cooking dinner.~Ela está preparando o jantar.|They are playing outside.~Eles estão brincando lá fora.|Alguém pergunta o que você está fazendo agora.|I'm studying English.
A1|Compras simples|Preços e preferências|How much pergunta preço. Use too antes de um adjetivo para indicar excesso.|How much is this shirt?~Quanto custa esta camisa?|It's too expensive.~É caro demais.|I prefer the green one.~Eu prefiro o verde.|Pergunte o preço de uma camisa.|How much is this shirt?
A2|Ontem e hoje|Passado simples|Use did para perguntar sobre o passado, e o verbo principal na forma base. Went e saw são formas irregulares.|I went to the market.~Eu fui ao mercado.|Did you see the film?~Você viu o filme?|We stayed at home.~Nós ficamos em casa.|Pergunte a um amigo se viu o filme.|Did you see the film?
A2|Planos de viagem|Futuro com going to|Be going to + verbo expressa intenção ou plano já formado.|I'm going to visit my aunt.~Vou visitar minha tia.|We're going to take a bus.~Vamos pegar um ônibus.|Are you going to travel?~Você vai viajar?|Pergunte se seu colega pretende viajar.|Are you going to travel?
A2|Saúde e rotina|Conselhos|Should + verbo expressa conselho; shouldn't expressa recomendação negativa.|You should get some rest.~Você deveria descansar um pouco.|I have a sore throat.~Estou com dor de garganta.|You shouldn't skip breakfast.~Você não deveria pular o café da manhã.|Dê um conselho simples sobre descanso.|You should get some rest.
A2|Comparando lugares|Comparativos|Adjetivos curtos geralmente recebem -er; use more para muitos adjetivos longos. Than introduz a comparação.|This room is bigger than mine.~Este quarto é maior que o meu.|The train is more comfortable.~O trem é mais confortável.|Which place is quieter?~Qual lugar é mais silencioso?|Pergunte qual lugar é mais tranquilo.|Which place is quieter?
A2|Experiências de vida|Present perfect|Have/has + particípio conecta uma experiência passada ao presente. Ever aparece em perguntas sobre experiências.|Have you ever been abroad?~Você já esteve no exterior?|I've never flown before.~Eu nunca viajei de avião antes.|She has visited three countries.~Ela visitou três países.|Pergunte sobre uma experiência internacional.|Have you ever been abroad?
B1|Um problema no hotel|Pedidos educados|Could you... e would you mind + ing suavizam pedidos. O verbo mind é seguido de gerúndio neste padrão.|Could you check my reservation?~Você poderia verificar minha reserva?|Would you mind opening the window?~Você se importaria de abrir a janela?|There seems to be a mistake.~Parece haver um engano.|O atendente não encontrou sua reserva. Peça que confira.|Could you check my reservation?
B1|Se chover|Primeira condicional|If + presente, will + verbo descreve uma consequência possível no futuro.|If it rains, we'll stay inside.~Se chover, ficaremos dentro de casa.|If you leave now, you'll arrive on time.~Se você sair agora, chegará na hora.|I'll call you if I need help.~Ligarei para você se precisar de ajuda.|Explique seu plano em caso de chuva.|If it rains, we'll stay inside.
B1|Histórias que contamos|Passado contínuo|Was/were + ing apresenta uma ação em andamento no passado; when pode introduzir uma interrupção.|I was walking when it started to rain.~Eu estava caminhando quando começou a chover.|They were talking when I arrived.~Eles estavam conversando quando cheguei.|She found her keys while cleaning.~Ela encontrou as chaves enquanto limpava.|Diga o que estava fazendo quando começou a chover.|I was walking when it started to rain.
B1|Minha opinião|Conectores|Although indica contraste; because apresenta causa; in my view introduz opinião.|Although it's difficult, it's worth trying.~Embora seja difícil, vale a pena tentar.|In my view, practice matters most.~Na minha opinião, a prática é o que mais importa.|I agree because it saves time.~Concordo porque economiza tempo.|Expresse sua opinião sobre a importância da prática.|In my view, practice matters most.
B1|Aprendizado contínuo|Hábitos e duração|Use used to + verbo para hábito passado. Since marca ponto inicial; for, duração.|I used to study at night.~Eu costumava estudar à noite.|I've lived here for five years.~Moro aqui há cinco anos.|She's worked there since May.~Ela trabalha lá desde maio.|Diga como era seu antigo hábito de estudo.|I used to study at night.
B2|E se fosse diferente?|Segunda condicional|If + passado simples, would + verbo imagina situações pouco prováveis ou hipotéticas.|If I had more time, I'd learn another language.~Se tivesse mais tempo, aprenderia outro idioma.|I'd travel more if I could.~Eu viajaria mais se pudesse.|If I were you, I'd double-check.~Se eu fosse você, verificaria novamente.|Sugira cautela a um amigo usando uma hipótese.|If I were you, I'd double-check.
B2|Notícias e processos|Voz passiva|Be + particípio foca o que recebe a ação, sem necessariamente identificar o agente.|The report was published yesterday.~O relatório foi publicado ontem.|The results will be announced soon.~Os resultados serão anunciados em breve.|The issue is being investigated.~O problema está sendo investigado.|Diga quando o relatório foi publicado.|The report was published yesterday.
B2|O que ela disse|Discurso indireto|Em muitos relatos no passado, will muda para would e o presente pode mudar para passado.|She said she would call later.~Ela disse que ligaria mais tarde.|He asked whether I needed help.~Ele perguntou se eu precisava de ajuda.|They told us the meeting had ended.~Eles nos disseram que a reunião havia terminado.|Relate a promessa de alguém de ligar depois.|She said she would call later.
B2|Discordar sem conflito|Argumentação|Use while e however para equilibrar argumentos. I see your point reconhece a perspectiva alheia.|I see your point, but I disagree.~Entendo seu ponto, mas discordo.|While that's true, there are risks.~Embora isso seja verdade, há riscos.|However, the evidence is limited.~Contudo, as evidências são limitadas.|Reconheça uma opinião sem concordar com ela.|I see your point, but I disagree.
B2|Deduzindo o passado|Modais de dedução|Must have + particípio indica dedução forte; might have, possibilidade; can't have, improbabilidade lógica.|She must have missed the bus.~Ela deve ter perdido o ônibus.|They might have forgotten the date.~Eles podem ter esquecido a data.|He can't have seen the message.~Ele não pode ter visto a mensagem.|Expresse uma possibilidade sobre o esquecimento da data.|They might have forgotten the date.
C1|A força da ênfase|Inversão|Após expressões negativas como rarely e never no início, invertemos auxiliar e sujeito em registros formais.|Rarely do we consider the consequences.~Raramente consideramos as consequências.|Never have I felt so certain.~Nunca me senti tão seguro.|Not only was it useful, but it was also elegant.~Não só foi útil, como também foi elegante.|Enfatize que raramente consideramos as consequências.|Rarely do we consider the consequences.
C1|Atenuando afirmações|Hedging acadêmico|Appears to, suggests that e may reduzem o grau de certeza; são úteis ao interpretar dados limitados.|The findings appear to support the hypothesis.~Os resultados parecem apoiar a hipótese.|This may reflect a broader trend.~Isso pode refletir uma tendência mais ampla.|The evidence suggests further research is needed.~As evidências sugerem que mais pesquisas são necessárias.|Relate uma interpretação provisória de tendência.|This may reflect a broader trend.
C1|Reunião profissional|Negociação|Would it be possible e provided that ajudam a negociar com condições e diplomacia.|Would it be possible to adjust the deadline?~Seria possível ajustar o prazo?|We can proceed provided that the terms are clear.~Podemos prosseguir desde que os termos estejam claros.|I appreciate your willingness to compromise.~Agradeço sua disposição de chegar a um acordo.|Solicite ajuste de prazo com diplomacia.|Would it be possible to adjust the deadline?
C1|Nem sempre literal|Expressões idiomáticas|An idiom não é necessariamente interpretado palavra por palavra. On the same page indica entendimento compartilhado.|Let's make sure we're on the same page.~Vamos garantir que estamos alinhados.|She raised a valid point.~Ela levantou um ponto válido.|We need to get to the bottom of this.~Precisamos descobrir a causa disso.|Confirme se todos compartilham o mesmo entendimento.|Let's make sure we're on the same page.
C1|Coesão no texto|Concessão e contraste|Notwithstanding e nevertheless são conectores formais; however introduz contraste e exige pontuação apropriada.|Nevertheless, the proposal deserves consideration.~Ainda assim, a proposta merece consideração.|The approach is promising, albeit costly.~A abordagem é promissora, embora cara.|Notwithstanding these limitations, the study is useful.~Apesar dessas limitações, o estudo é útil.|Reconheça o custo de uma abordagem promissora.|The approach is promising, albeit costly.
C2|Precisão e subtexto|Implicatura|A frase could have been better pode implicar crítica moderada; contexto e tom revelam o sentido além das palavras.|The presentation left much to be desired.~A apresentação deixou muito a desejar.|I wouldn't go so far as to call it a failure.~Não chegaria a chamá-lo de fracasso.|That's one way of putting it.~Essa é uma maneira de dizer isso.|Faça uma crítica moderada a uma apresentação ruim.|The presentation left much to be desired.
C2|Reescrevendo com elegância|Nominalização e registro|Nominalização transforma verbos em substantivos e pode aumentar a densidade formal. Use apenas quando melhorar o texto.|The implementation of the policy proved challenging.~A implementação da política revelou-se desafiadora.|The team's reluctance was understandable.~A relutância da equipe era compreensível.|A lack of clarity undermined the argument.~A falta de clareza enfraqueceu o argumento.|Descreva formalmente uma implementação difícil.|The implementation of the policy proved challenging.
C2|Perspectivas em tensão|Qualificação de argumentos|Admittedly reconhece um ponto; nonetheless retoma a tese; by no means enfatiza uma negação.|Admittedly, the evidence is inconclusive.~É verdade que as evidências são inconclusivas.|The conclusion is by no means inevitable.~A conclusão de modo algum é inevitável.|Plausible though it may be, the claim remains unproven.~Por mais plausível que seja, a afirmação continua sem comprovação.|Qualifique uma afirmação plausível, porém não comprovada.|Plausible though it may be, the claim remains unproven.
C2|Estilos e registros|Tom e conotação|Scrutinize é mais intenso que examine; tentative sinaliza provisoriedade. Escolha o registro de acordo com interlocutor e propósito.|The committee will scrutinize the proposal.~O comitê examinará minuciosamente a proposta.|Our assessment remains tentative.~Nossa avaliação continua provisória.|The remark was surprisingly candid.~O comentário foi surpreendentemente franco.|Diga que a avaliação ainda não é definitiva.|Our assessment remains tentative.
C2|Pensamento crítico|Pressupostos e evidência|Merely limita a relevância de algo; distinguish between evita confundir conceitos; warrants significa justifica.|Correlation does not necessarily imply causation.~Correlação não implica necessariamente causalidade.|We must distinguish between claims and evidence.~Devemos distinguir entre afirmações e evidências.|The discrepancy warrants closer examination.~A discrepância justifica uma análise mais cuidadosa.|Explique por que uma correlação não basta para estabelecer causa.|Correlation does not necessarily imply causation.
""".trimIndent()
    val lessons = (source+"\n"+Expansion.source).lines().filter { it.isNotBlank() }.mapIndexed { index, line ->
        val s = line.split('|')
        Lesson("L${index+1}", s[0], s[1], s[2], s[3], s.subList(4,7).map { val p=it.split('~'); Phrase(p[0],p[1]) }, s[7], s[8])
    }
    val questions: List<Question> by lazy { lessons.flatMap { build(it) } }
    fun questionsFor(lesson: Lesson) = questions.filter { it.lessonId == lesson.id }
    private fun build(l: Lesson): List<Question> {
        val p = l.phrases
        val peers = lessons.filter { it.level == l.level && it.id != l.id }.flatMap { it.phrases }
        fun choices(a: String, pool: List<String>, index: Int) = (listOf(a) + pool.filter { it != a }.distinct().shuffled(kotlin.random.Random(l.id.hashCode()+index)).take(3)).shuffled(kotlin.random.Random(l.id.hashCode()-index))
        val words = p[1].en.split(' ')
        val blankIndex = words.indexOfFirst { it.length >= 4 }.coerceAtLeast(0)
        val blank = words[blankIndex].trim('.', '?', '!', ',')
        val task = Expansion.byLesson.getValue(l.id)
        val gap = words.mapIndexed { i, w -> if (i == blankIndex) "____" else w }.joinToString(" ")
        return listOf(
            Question("${l.id}-0",l.id,Kind.MEANING,"O que esta frase significa?",p[0].en,p[0].pt,choices(p[0].pt,p.drop(1).map{it.pt}+peers.map{it.pt},0),p[0].en,p[0].pt),
            Question("${l.id}-1",l.id,Kind.MEANING,"Escolha a frase em inglês.",p[1].pt,p[1].en,choices(p[1].en,p.filter{it!=p[1]}.map{it.en}+peers.map{it.en},1),null,p[1].en),
            Question("${l.id}-2",l.id,Kind.GAP,"Complete a frase estudada.",gap,blank,emptyList(),null,p[1].en+" — "+l.tip),
            Question("${l.id}-3",l.id,Kind.LISTEN,"Ouça e digite o que ouviu.","Toque em reproduzir. Você pode ouvir novamente.",p[2].en,emptyList(),p[2].en,p[2].pt),
            Question("${l.id}-4",l.id,Kind.WRITE,"Escreva em inglês.",p[0].pt,p[0].en,emptyList(),null,p[0].en),
            Question("${l.id}-5",l.id,Kind.SCENE,"O que você diria nesta situação?",l.scene,l.response,choices(l.response,(p.map{it.en}+peers.map{it.en}),5),null,l.response),
            Question("${l.id}-6",l.id,Kind.SPEAK,"Fale em inglês.",p[2].en,p[2].en,emptyList(),p[2].en,p[2].pt),
            Question("${l.id}-7",l.id,Kind.RECALL,"Traduza sem consultar.","Em inglês: "+p[1].pt,p[1].en,emptyList(),null,p[1].en),
            Question("${l.id}-8",l.id,Kind.ORDER,"Organize as palavras.",p[2].pt,p[2].en,explanation=p[2].en+" — "+p[2].pt),
            Question("${l.id}-9",l.id,Kind.GRAMMAR,"Complete a nova frase.",task.grammar,task.choices.first(),task.choices.shuffled(kotlin.random.Random(l.id.hashCode()+99)),explanation=l.tip),
            Question("${l.id}-10",l.id,Kind.READING,task.question,task.reading,task.readingChoices.first(),task.readingChoices.shuffled(kotlin.random.Random(l.id.hashCode()+10)),explanation="Resposta: "+task.readingChoices.first()+". Confira a informação e a inferência no texto."),
            Question("${l.id}-11",l.id,Kind.LISTEN_CHOICE,"Escute a frase e identifique o sentido.","Ouça sem ler a frase em inglês.",p[2].pt,choices(p[2].pt,p.take(2).map{it.pt}+peers.map{it.pt},11),p[2].en,p[2].en+" — "+p[2].pt)
        )
    }
    // Stable IDs keep revision records from earlier versions intact.
    val placement by lazy {
        levels.flatMap { level ->
            val group=lessons.filter{it.level==level.code}
            listOf(questions.first{it.lessonId==group.first().id && it.kind==Kind.GRAMMAR},
                questions.first{it.lessonId==group.last().id && it.kind==Kind.READING})
        }
    }
    fun suggestedLevel(answers:List<Boolean?>):String {
        val completed=answers.chunked(2).takeWhile{it.size==2 && it.all{answer->answer==true}}.size
        return levels[completed.coerceAtMost(levels.lastIndex)].code
    }
    val reviewQuestions by lazy { questions + SongCatalog.questions }
    fun forLevel(code:String) = questions.filter{q->lessons.any{it.id==q.lessonId && it.level==code}}

}

fun normalized(s: String): String {
    var str = Normalizer.normalize(s.lowercase(Locale.ROOT), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
        .replace('’','\'')
    val contractions = mapOf("i'm" to "i am","you're" to "you are","we're" to "we are","they're" to "they are","i've" to "i have","we've" to "we have","we'll" to "we will","i'll" to "i will","you'll" to "you will","can't" to "cannot","don't" to "do not","doesn't" to "does not","wouldn't" to "would not","shouldn't" to "should not")
    contractions.forEach { (a,b) -> str = str.replace(Regex("\\b"+Regex.escape(a)+"\\b"),b) }
    val numbers=listOf("zero","one","two","three","four","five","six","seven","eight","nine","ten","eleven","twelve","thirteen","fourteen","fifteen","sixteen","seventeen","eighteen","nineteen","twenty")
    return str.replace(Regex("[^a-z0-9 ]")," ").trim().replace(Regex("\\s+")," ").split(' ').joinToString(" "){word->word.toIntOrNull()?.takeIf{it in numbers.indices}?.let{numbers[it]}?:word}
}
private fun acceptedForms(value:String):Set<String> {
    var forms=listOf(value.lowercase(Locale.ROOT).replace('’','\''))
    val ambiguous=Regex("\\b(i|you|he|she|it|we|they)'d\\b|\\b(he|she|it|that|there|who)'s\\b")
    repeat(5) {
        if(forms.none{ambiguous.containsMatchIn(it)})return forms.map(::normalized).toSet()
        forms=forms.flatMap { text->
            val match=ambiguous.find(text)?:return@flatMap listOf(text)
            val subject=match.value.substringBefore("'")
            val expansions=if(match.value.endsWith("'d"))listOf("$subject had","$subject would") else listOf("$subject is","$subject has")
            expansions.map{text.replaceRange(match.range,it)}
        }.distinct().take(32)
    }
    return forms.map(::normalized).toSet()
}
fun correct(answer:String,expected:String)=acceptedForms(answer).any{it in acceptedForms(expected)}

fun wordTokens(sentence:String) = sentence.trim().split(Regex("\\s+")).filter{it.isNotBlank()}
enum class Skill(val label:String) { VOCABULARY("Vocabulário"), GRAMMAR("Gramática"), READING("Leitura"), LISTENING("Escuta"), WRITING("Escrita"), SPEAKING("Fala"), CONVERSATION("Conversação") }
fun Kind.skill():Skill = when(this) {
    Kind.MEANING -> Skill.VOCABULARY
    Kind.GAP,Kind.GRAMMAR -> Skill.GRAMMAR
    Kind.READING -> Skill.READING
    Kind.LISTEN,Kind.LISTEN_CHOICE -> Skill.LISTENING
    Kind.WRITE,Kind.RECALL,Kind.ORDER -> Skill.WRITING
    Kind.SPEAK -> Skill.SPEAKING
    Kind.SCENE -> Skill.CONVERSATION
}

fun reviewInterval(previous: Int, success: Boolean) = if (!success) 0 else listOf(1, 3, 7, 14, 30, 60)[previous.coerceIn(0,5)]
