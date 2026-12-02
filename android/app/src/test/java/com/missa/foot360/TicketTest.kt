package com.missa.foot360

import com.missa.foot360.moteur.JambeCombine
import com.missa.foot360.moteur.RegleTicket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import com.missa.foot360.ui.Statut
import com.missa.foot360.ui.statutSelection

class TicketTest {
    private fun j(m: String, c: String, cote: Double? = null) = JambeCombine(m, c, m, c, cote)

    @Test
    fun unSeulPariParMatch() {
        var r = RegleTicket.basculer(emptyList(), j("a", "1X2:1"), true)
        r = RegleTicket.basculer(r.ticket, j("b", "OU:2.5:plus"), true)
        r = RegleTicket.basculer(r.ticket, j("a", "BTTS:oui"), true)   // même match : remplace
        assertEquals(listOf("BTTS:oui", "OU:2.5:plus"), r.ticket.map { it.code })
        assertNotNull(r.message)
        // un combiné officiel est UNE sélection
        r = RegleTicket.basculer(r.ticket, j("a", "1X2:1 & BTTS:oui"), true)
        assertEquals(2, r.ticket.size)
        // toucher à nouveau la même option la retire
        r = RegleTicket.basculer(r.ticket, j("b", "OU:2.5:plus"), true)
        assertEquals(listOf("1X2:1 & BTTS:oui"), r.ticket.map { it.code })
        assertNull(r.message)
    }

    @Test
    fun modeAnalyseLibre() {
        var r = RegleTicket.basculer(emptyList(), j("a", "1X2:1"), false)
        r = RegleTicket.basculer(r.ticket, j("a", "BTTS:oui"), false)
        assertEquals(2, r.ticket.size)
        assertEquals(listOf("BTTS:oui"), RegleTicket.normaliser(r.ticket).map { it.code })
    }

    @Test
    fun limitesEtBonus() {
        var t = (1..60).map { j("m$it", "1X2:1") }
        val r = RegleTicket.basculer(t, j("m61", "1X2:1"), true)
        assertEquals(60, r.ticket.size)
        assertNotNull(r.message)
        t = listOf(j("a", "DC:1N", 1.05), j("b", "1X2:1", 1.8), j("c", "1X2:1"))
        val hors = RegleTicket.horsBonus(t) { if (it.matchId == "c") 1.08 else 2.0 }
        assertEquals(listOf("a", "c"), hors.map { it.matchId })
    }

    @Test
    fun assistantRemplace() {
        val t = listOf(j("a", "1X2:1"), j("b", "1X2:2"))
        val r = RegleTicket.ajouterPlusieurs(t, listOf(j("a", "DC:1N"), j("c", "OU:1.5:plus")), true)
        assertEquals(listOf("DC:1N", "1X2:2", "OU:1.5:plus"), r.ticket.map { it.code })
    }

    @Test
    fun verificationDesTickets() {
        fun v(c: String, sc: List<Int>?) = statutSelection(c, sc)
        assertEquals(Statut.ATTENTE, v("1X2:1", null))
        assertEquals(Statut.GAGNE, v("1X2:1", listOf(2, 1)))
        assertEquals(Statut.PERDU, v("OU:3.5:plus", listOf(2, 1)))
        // sans détail publié : mi-temps et corners non vérifiables
        assertEquals(Statut.INVERIFIABLE, v("MTFT:N/1", listOf(2, 1)))
        assertEquals(Statut.INVERIFIABLE, v("CORNERS_OU:9.5:plus", listOf(2, 1)))
        // avec détail : [2-1 final, 1-0 mi-temps, corners 7-3, jaunes 2-?]
        val d = listOf(2, 1, 1, 0, 7, 3, 2, -1)
        assertEquals(Statut.GAGNE, v("MTFT:1/1", d))
        assertEquals(Statut.PERDU, v("1X2@MT1:N", d))
        assertEquals(Statut.GAGNE, v("CORNERS_OU:9.5:plus", d))
        assertEquals(Statut.INVERIFIABLE, v("CARTONS_OU:3.5:plus", d))
        assertEquals(Statut.GAGNE, v("1X2:1 & BTTS:oui", d))
    }
}
