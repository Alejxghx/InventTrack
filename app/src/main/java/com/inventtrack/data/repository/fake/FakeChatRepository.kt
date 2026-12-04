package com.inventtrack.data.repository.fake

import com.inventtrack.data.chat.RuleBasedChatEngine
import com.inventtrack.data.repository.ChatRepository
import com.inventtrack.data.repository.MovementRepository
import com.inventtrack.data.repository.ProductRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** InvenBot simulado: responde con reglas simples usando los datos reales de los repositorios. */
class FakeChatRepository(
    productRepository: ProductRepository,
    movementRepository: MovementRepository,
    private val ioDispatcher: CoroutineDispatcher
) : ChatRepository {

    private val engine = RuleBasedChatEngine(productRepository, movementRepository)

    override suspend fun ask(pregunta: String): String = withContext(ioDispatcher) {
        delay(CHAT_DELAY_MS)
        engine.responder(pregunta)
    }
}
