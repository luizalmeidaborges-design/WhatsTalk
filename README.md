# WhatsTalk

App Android da Senembi T-Apps para praticar idiomas conversando por áudio, numa interface de
mensagens. **Sem IA generativa**: toda fala do contato está escrita em pacotes de lição; o app só
reconhece a fala do usuário e escolhe o próximo bloco da conversa.

> Estado: **esboço funcional** (protótipo). Nome, monetização e demais decisões ainda a confirmar
> na nota "Projetos - App de Idiomas" do Second Brain.

## Como funciona

1. O contato fala uma frase em inglês (texto + voz).
2. O usuário responde pelo microfone (ou digita).
3. O motor normaliza o que foi reconhecido e procura a resposta no **bloco atual** do grafo:
   - acerto exato: **busca binária** num índice ordenado de frases normalizadas;
   - senão: comparação aproximada (distância de edição por palavras) só com as poucas respostas do bloco.
4. Resposta aceita → o contato responde com o bloco seguinte.
5. Não sabe dizer? Botão de tradução: o usuário fala **em português**, o app acha a resposta
   correspondente e mostra/fala a frase em inglês para ele repetir.

## Estrutura

| Pasta | Conteúdo |
|---|---|
| `engine/` | Motor em Kotlin puro (sem Android): modelo da lição, normalizador, índice com busca binária, similaridade, sessão de diálogo e validação do grafo. Testes na JVM. |
| `app/` | App Android (Kotlin + Jetpack Compose): tela de chat, reconhecimento de fala, voz. |
| `app/src/main/assets/packs/<idioma>/` | Pacote de idioma embutido: `pack.json` (manifesto) + lições JSON (+ áudios Opus no futuro). |

### Formato da lição

```json
{
  "id": "en-01-cafe", "language": "en-US", "base": "pt-BR", "title": "No café",
  "contact": { "name": "Emma", "avatar": "E" },
  "start": "greet",
  "blocks": [
    {
      "id": "greet",
      "say": { "text": "How are you today?", "pt": "Como você está hoje?", "audio": "audio/greet.opus" },
      "hint": "Diga que está bem.",
      "replies": [
        { "say": "I'm fine, thank you.", "pt": "Estou bem, obrigado.",
          "accept": ["fine thanks"], "acceptPt": ["tudo bem"], "next": "order" }
      ]
    },
    { "id": "order", "say": { "text": "Bye!" } }
  ]
}
```

Bloco sem `replies` encerra a lição. Os testes do motor validam todas as lições dos pacotes
(blocos inexistentes, inalcançáveis, falta de bloco final).

## Reconhecimento de fala

`SpeechRecognizer` do Android. No Android 12+ usa o reconhecedor **no aparelho** quando disponível;
se o pacote offline do idioma faltar, cai para o reconhecedor padrão com `EXTRA_PREFER_OFFLINE`.
O app não envia áudio a servidor nenhum.

## Build

```bash
./gradlew :engine:test        # testes do motor
./gradlew :app:assembleDebug  # APK de teste
```

O CI (`.github/workflows/android.yml`) roda os dois a cada PR e publica o APK como artefato.

- applicationId: `com.senembi.whatstalk`
- minSdk 26, target/compileSdk 36
