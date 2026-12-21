package com.example.testmod

import com.example.testmod.combat.CombatEngine
import com.example.testmod.combat.ModComponents
import com.example.testmod.network.CombatServerPackets
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents

object TestMod : ModInitializer {
	override fun onInitialize() {
		CombatServerPackets.registerServer()

		ServerTickEvents.END_SERVER_TICK.register { server ->
			CombatEngine.tick() // Обрабатываем отложенные удары по таймингу

			for (player in server.playerList.players) {
				ModComponents.COMBAT.get(player).tick()
			}
		}
	}
}
