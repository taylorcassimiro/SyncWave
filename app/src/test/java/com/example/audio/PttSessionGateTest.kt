package com.example.audio

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PttSessionGateTest {

    @Test
    fun `pacote em voo apos soltar nao e mais da sessao atual`() {
        val gate = PttSessionGate()
        val gen = gate.begin()
        assertTrue(gate.isCurrent(gen))
        // Usuário soltou o botão enquanto a thread de captura lia um pacote.
        gate.end()
        // O pacote em voo chega depois do stop: deve ser descartado.
        assertFalse(gate.isCurrent(gen))
        assertFalse(gate.isActive)
    }

    @Test
    fun `nova sessao invalida pacotes da sessao anterior`() {
        val gate = PttSessionGate()
        val first = gate.begin()
        gate.end()
        val second = gate.begin()
        assertFalse(gate.isCurrent(first))
        assertTrue(gate.isCurrent(second))
        assertTrue(gate.isActive)
    }

    @Test
    fun `end repetido e idempotente`() {
        val gate = PttSessionGate()
        val gen = gate.begin()
        gate.end()
        gate.end()
        gate.end()
        assertFalse(gate.isCurrent(gen))
        assertFalse(gate.isActive)
    }
}
