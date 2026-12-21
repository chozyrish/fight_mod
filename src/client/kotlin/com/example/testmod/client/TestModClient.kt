package com.example.testmod.client

import com.example.testmod.combat.CombatStance
import com.example.testmod.combat.ModComponents
import com.example.testmod.network.CombatServerPackets
import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs
import net.minecraft.client.KeyMapping
import org.lwjgl.glfw.GLFW
import java.util.UUID

object TestModClient : ClientModInitializer {
    private val lastRenderedStances = mutableMapOf<UUID, CombatStance>()

    private val switchStanceKey = KeyBindingHelper.registerKeyBinding(
        KeyMapping(
            "key.testmod.switch_stance",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "category.testmod.combat"
        )
    )

    override fun onInitializeClient() {
        CombatAnimationHelper.registerLayers()
        CombatClientHandler.registerClientPackets()

        ClientTickEvents.END_CLIENT_TICK.register { client ->
            while (switchStanceKey.consumeClick()) {
                ClientPlayNetworking.send(CombatServerPackets.SWITCH_STANCE_C2S, PacketByteBufs.empty())
            }

            val level = client.level ?: return@register
            for (player in level.players()) {
                val comp = ModComponents.COMBAT.get(player)
                comp.tick()

                val previousStance = lastRenderedStances[player.uuid]
                if (comp.stance != previousStance) {
                    lastRenderedStances[player.uuid] = comp.stance
                    CombatAnimationHelper.setStanceAnimation(player, comp.stance.idleAnim)
                }
            }
        }
    }
}
