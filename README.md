# Fluentune 0.4.2 — aprenda inglês pela letra

Android nativo em português brasileiro. Música é a entrada principal, não um módulo secundário.

## Experiência inicial — 0.4.2
- SplashScreen nativa do Android, logotipo de onda musical e transição visual curta. Tutorial guiado de primeira abertura.
- Preferências locais de gêneros (10), artistas (30 sugeridos e nomes personalizados), músicas favoritas individuais, nível e meta de exercícios. As recomendações da biblioteca priorizam faixas favoritas, artistas favoritos, gênero e nível. A edição fica no Perfil e no botão de preferências na tela musical.
- Biblioteca com miniaturas reais de vídeo e busca local por título/artista/gênero. Busca externa oficial do YouTube, sem chave nem scraping. Use Compartilhar → Fluentune para estudar o vídeo escolhido, ou cole um link. O endpoint oEmbed do YouTube sugere título e artista, quando disponíveis; o canal não é tratado como artista.
- Player IFrame oficial usa origem HTTPS do identificador do aplicativo, referer explícito no iframe, eventos de erro e bloqueio, tempo real, carregamento limitado, controle nativo Reproduzir/Pausar via playVideo/pauseVideo, tentativa novamente e tratamento de falha da WebView. Não existe reprodução oculta, download de áudio, remoção de anúncios ou captura de legendas.
- Vídeos cuja incorporação é bloqueada pelo titular precisam de outra gravação. A busca abre o YouTube; não é uma pesquisa Data API dentro do app. A reprodução externa não fornece relógio de sincronização.
- O workflow inclui teste adicional em emulador do lançamento, preferências, compartilhamento, e observação do player online. A disponibilidade remota do YouTube é registrada separadamente; o APK é publicado independentemente da disponibilidade desse serviço.

## Aula de música

- Biblioteca de 12 vídeos oficiais de músicas populares e 3 textos tradicionais bilíngues, com links para performances. Os textos históricos incluídos podem divergir da ordem de versos de cada gravação; a sincronização usa os tempos da performance escolhida.
- Busca de letras por título e artista via API pública documentada do LRCLIB. Mostra versões, álbum, disponibilidade de tempos e duração; prioriza correspondências e permite escolher a gravação. A consulta só é feita por ação do usuário e respeita os limites do serviço.
- Importação local de LRC (marcação de tempo), TXT e letras em texto, incluindo múltiplos timestamps, offsets e tradução por linha com separador `||`. Não inventa tempos de letras sem marcação.
- Player oficial do YouTube IFrame API com identificação do cliente por origem/referenciador, relógio real via getCurrentTime, busca via seekTo e pausa via pauseVideo. A letra nativa fica **fora** do player, com destaque da linha, acompanhamento e tradução.
- Marcação de linhas durante a reprodução, ajuste individual de 250 ms, ajuste global de 500 ms, repetição de trecho com início/fim da linha.
- Exercícios a partir das linhas importadas: lacunas, ditado quando há tempo, ordenação de palavras e interpretação da tradução. O áudio é a gravação original do player, não TTS. Cada exercício tem ID estável derivado da linha; acertos/erros entram na revisão espaçada e no XP.
- Traduções podem ser importadas/editadas. Tradução automática EN→PT no aparelho via Google ML Kit, com download de modelo quando solicitado, atribuição oficial e revisão humana recomendada. CI tenta obter o badge oficial; se não estiver disponível, o botão automático fica desabilitado e a tradução manual continua funcionando.
- Letras e traduções do usuário ficam no diretório privado sem backup do aplicativo, nunca no repositório, sem envio para um backend. Não há scraping, download de áudio/vídeo, ou extração não autorizada de legendas. O repositório não contém letras comerciais. A busca consulta o LRCLIB e armazena somente os resultados selecionados no dispositivo; a cobertura e os direitos de uso de cada versão dependem do acervo. Use apenas material que você tem autorização para utilizar.
- Player depende da internet e das permissões de incorporação do titular. Um vídeo indisponível deve ser substituído por outro que permita reprodução.

## Curso complementar
70 lições, 840 exercícios curriculares, 12 aulas temáticas com 96 exercícios adicionais. As atividades musicais baseadas em letras pessoais são geradas no telefone, portanto sua quantidade depende da biblioteca de letras. A0–C2 organizam assuntos, não constituem certificação nem garantia de fluência.

## Build
JDK 17, SDK 36, Gradle 8.11.1 e AGP 8.10.1. O workflow baixa o badge oficial para cumprir a atribuição, roda `testDebugUnitTest lintDebug assembleDebug` e publica o APK e checksum em uma pré-release. Assinatura de depuração de avaliação; builds novos podem exigir desinstalação se a chave mudar. Desinstalar apaga dados locais; não desinstale sem considerar isso. Antes de publicar, configure assinatura persistente.

## Referências técnicas
- [API LRCLIB](https://lrclib.net/docs)
- [YouTube IFrame API](https://developers.google.com/youtube/iframe_api_reference)
- [Requisitos de incorporação](https://developers.google.com/youtube/terms/required-minimum-functionality)
- [Google ML Kit tradução](https://developers.google.com/ml-kit/language/translation/android)
- [Atribuição de tradução](https://docs.cloud.google.com/translate/attribution)
- [Origem histórica de Amazing Grace — Library of Congress](https://www.loc.gov/collections/amazing-grace/articles-and-essays/creation-of-amazing-grace/)
- [Danny Boy, 1913 — Wikipedia Wikisource](https://en.wikisource.org/wiki/Danny_Boy)
