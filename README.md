# Fluentune

**Inglês em ritmo de vida real.** Aplicativo Android nativo, em português brasileiro, com uma trilha de aprendizagem A0–C2. Esta é a primeira versão de avaliação, não um curso completo nem uma certificação CEFR.

- Lições com explicações de gramática, escuta, escrita, tradução e fala.
- Frases didáticas originais com leitura em voz alta e base instrumental original de 92 BPM, flashcards, simulados de diálogo e revisão espaçada.
- Indicadores de XP, sequência, progresso por trilha, meta diária e dados locais.
- Avaliação diagnóstica indicativa (não certificadora). Reconhecimento do Android compara a transcrição, não mede a qualidade fonética.
- Descoberta musical via links para pesquisas no YouTube, sem armazenar letras comerciais.
- Funciona offline para o conteúdo e o progresso; áudio depende da voz instalada e reconhecimento pode precisar de rede.

## Build
JDK 17, SDK Android 36, Gradle 8.11.1 e Android Gradle Plugin 8.10.1.
```sh
gradle testDebugUnitTest lintDebug assembleDebug
```
O GitHub Actions publica o artefato `Fluentune-APK` e uma pré-release com `Fluentune.apk`. A assinatura de depuração não é adequada para publicação ou atualização distribuída em produção.

## Planejamento
- Aprofundar currículo com conteúdos revisados pedagogicamente, especialmente C1/C2.
- Integrações opcionais de IA conversacional, sincronização autenticada e reprodução autorizada via YouTube; nenhuma chave é necessária ou embutida nesta versão.
- Letras comerciais somente com licença adequada. As frases de prática incluídas são originais e não são letras de músicas comerciais.
