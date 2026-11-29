package com.senembi.whatstalk.engine

import kotlinx.serialization.Serializable

/**
 * Formato de uma lição (arquivo JSON dentro de um pacote de idioma).
 *
 * A conversa é um grafo de blocos: cada [Block] tem a fala do contato e as respostas esperadas do
 * usuário; cada [Reply] aponta para o próximo bloco. Um bloco sem respostas encerra a lição.
 * Não há geração de texto: tudo o que o contato diz está escrito no pacote.
 */
@Serializable
data class Lesson(
    val id: String,
    /** Idioma estudado, como tag BCP 47 usada pelo reconhecedor e pela voz (ex.: "en-US"). */
    val language: String,
    /** Idioma base do usuário, usado na ajuda "não sei dizer" (ex.: "pt-BR"). */
    val base: String = "pt-BR",
    val title: String,
    val contact: Contact,
    /** Id do primeiro bloco. */
    val start: String,
    val blocks: List<Block>,
)

@Serializable
data class Contact(
    val name: String,
    /** Texto curto mostrado no avatar redondo (normalmente a inicial). */
    val avatar: String = name.take(1),
    val status: String = "online",
)

@Serializable
data class Block(
    val id: String,
    /** Fala do contato neste bloco. */
    val say: Line,
    /** Respostas aceitas. Vazio = fim da lição. */
    val replies: List<Reply> = emptyList(),
    /** Dica em português mostrada quando o usuário não sabe o que dizer. */
    val hint: String? = null,
) {
    val isEnd: Boolean get() = replies.isEmpty()
}

@Serializable
data class Line(
    /** Texto no idioma estudado. */
    val text: String,
    /** Tradução no idioma base. */
    val pt: String? = null,
    /** Áudio gravado (Opus) dentro do pacote, relativo à pasta do pacote. Nulo = voz do sistema. */
    val audio: String? = null,
)

@Serializable
data class Reply(
    /** Frase-modelo que o app ensina o usuário a dizer. Também é aceita automaticamente. */
    val say: String,
    /** Tradução da frase-modelo; também serve para achar a resposta quando o usuário fala em português. */
    val pt: String? = null,
    /** Outras formas aceitas no idioma estudado (além de [say]). */
    val accept: List<String> = emptyList(),
    /** Outras formas em português que levam a esta resposta (além de [pt]). */
    val acceptPt: List<String> = emptyList(),
    /** Áudio gravado da frase-modelo, opcional. */
    val audio: String? = null,
    /** Bloco seguinte. */
    val next: String,
)

/** Manifesto de um pacote de idioma (pack.json): lista as lições do pacote. */
@Serializable
data class PackManifest(
    val id: String,
    val language: String,
    val title: String,
    val version: Int = 1,
    /** Arquivos das lições, relativos à pasta do pacote, na ordem do curso. */
    val lessons: List<String>,
)
