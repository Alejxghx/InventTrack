package com.inventtrack.data.repository.supabase

import com.inventtrack.data.chat.RuleBasedChatEngine
import com.inventtrack.data.remote.SupabaseClientProvider
import com.inventtrack.data.repository.ChatRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.functions.functions
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * InvenBot con IA: llama a la Edge Function invenbot (la clave de Anthropic vive allí).
 * Si no hay red o la función falla, responde con [RuleBasedChatEngine].
 */
class SupabaseChatRepository(
    private val supabase: SupabaseClient,
    private val fallback: RuleBasedChatEngine,
    private val ioDispatcher: CoroutineDispatcher
) : ChatRepository {

    override suspend fun ask(pregunta: String): String = withContext(ioDispatcher) {
        try {
            val response = supabase.functions.invoke(
                function = "invenbot",
                body = buildJsonObject { put("pregunta", pregunta) }
            )
            SupabaseClientProvider.json.parseToJsonElement(response.bodyAsText())
                .jsonObject["respuesta"]?.jsonPrimitive?.contentOrNull
                ?.takeIf { it.isNotBlank() }
                ?: fallback.responder(pregunta)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            fallback.responder(pregunta)
        }
    }
}
