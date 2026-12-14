package com.example.audio

import java.util.concurrent.atomic.AtomicInteger

/**
 * Portão de sessão do push-to-talk.
 *
 * Causa raiz do "falando" preso: a thread de captura (IO) podia estar no meio
 * de uma iteração quando o usuário soltava o botão. O stop publicava
 * isSpeaking=false, mas o pacote em voo da thread de captura publicava
 * isSpeaking=true logo depois, e ninguém mais desligava.
 *
 * Cada pressionar abre uma geração nova; soltar/cancelar invalida a geração
 * ANTES de qualquer publicação de parada. Pacotes de geração antiga são
 * descartados, então nada ressuscita o estado depois do stop.
 */
class PttSessionGate {
    private val generation = AtomicInteger(0)
    @Volatile
    private var activeGeneration: Int = -1

    /** Abre uma sessão nova e devolve o token dela. */
    fun begin(): Int {
        val gen = generation.incrementAndGet()
        activeGeneration = gen
        return gen
    }

    /** Encerra a sessão atual; pacotes em voo passam a ser obsoletos. */
    fun end() {
        activeGeneration = -1
        generation.incrementAndGet()
    }

    fun isCurrent(gen: Int): Boolean = gen == activeGeneration

    val isActive: Boolean
        get() = activeGeneration != -1
}
