# Fluentune 0.2.0

**Inglês em ritmo de vida real.** Android nativo (português brasileiro); implementação inicial de um curso organizado de A0 a C2. Os níveis são rótulos de trilha, não certificação CEFR nem evidência de eficácia clínica/pedagógica validada.

## Conteúdo e aprendizagem

- 70 lições (10 por nível), 210 frases bilíngues, 840 exercícios curriculares (12 por lição).
- Passagens inéditas de leitura, gramática aplicada a novas frases, vocabulário contextual, escrita, banco de palavras, escuta, cenários e fala por transcrição Android.
- 12 aulas musicais, 96 exercícios adicionais, total de 936 atividades corrigíveis. Player oficial do YouTube incorporado via WebView com identificação do aplicativo, alternativa de abrir fora do app, importação de vídeos por link, diário de estudo e roteiro de escuta global, focada e produção.
- Atividades musicais e exemplos são conteúdo didático original; não são transcrições ou letras de gravações. O YouTube fornece mídia, controles, anúncios e legendas do titular; alguns vídeos podem não permitir reprodução incorporada. Links importados oferecem diário, não correção automática.
- Prática adaptativa por habilidade, avaliação inicial de 14 itens de leitura/gramática, revisão espaçada por acerto/erro.
- XP por acertos novos ou revisões devidas, metas por exercícios distintos, conquistas por aprendizado, indicadores de conclusão e consolidação. Dados mantidos localmente, inclusive notas. Não há login, IA remota ou sincronização.
- Conteúdo offline, mas vídeo exige internet; voz depende da configuração do Android. A fala usa comparação de transcrição, não avaliação acústica de pronúncia.

## Build

JDK 17, SDK Android 36, Gradle 8.11.1 e Android Gradle Plugin 8.10.1.

```sh
gradle testDebugUnitTest lintDebug assembleDebug
```

O GitHub Actions publica o artefato Fluentune-APK e uma pré-release com Fluentune.apk e SHA256SUMS.txt. É APK de avaliação com chave de depuração do runner; atualizações entre builds podem exigir reinstalação. Em produção, configure assinatura persistente com segredos de repositório ou Play App Signing.

## Referências das integrações
- [YouTube — requisitos do player incorporado e identificação do cliente](https://developers.google.com/youtube/terms/required-minimum-functionality)
- [YouTube — parâmetros do player](https://developers.google.com/youtube/player_parameters)

## Próximas etapas

Ampliar conteúdos com revisão de professores, avaliar uso e desempenho em aparelho físico; ampliar exercícios de conversação aberta e escrita com critérios e feedback; adicionar integração opcional de IA e sincronização autenticada; integrar letras comerciais apenas com licenciamento adequado; adoção de assinatura persistente para distribuição.
