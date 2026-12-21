package com.example.testmod.client

import com.example.testmod.combat.CombatStance
import com.example.testmod.combat.ModComponents
import com.example.testmod.network.CombatServerPackets
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs
import net.minecraft.client.Minecraft
import net.minecraft.client.player.AbstractClientPlayer
import java.util.UUID

object CombatClientHandler {
    fun registerClientPackets() {
        ClientPlayNetworking.registerGlobalReceiver(CombatServerPackets.PLAY_ANIM_S2C) { client, _, buf, _ ->
            val targetUuid: UUID = buf.readUUID()
            val animName: String = buf.readUtf()
            val fadeTicks: Int = buf.readInt()

            client.execute {
                val targetPlayer = client.level?.getPlayerByUUID(targetUuid) as? AbstractClientPlayer
                if (targetPlayer != null) {
                    CombatAnimationHelper.playActionAnimation(targetPlayer, animName, fadeTicks)
                }
            }
        }
    }

    fun onLeftClick(): Boolean {
        val player = Minecraft.getInstance().player ?: return false
        val comp = ModComponents.COMBAT.get(player)

        if (comp.stance == CombatStance.NONE) return false

        ClientPlayNetworking.send(CombatServerPackets.ATTACK_C2S, PacketByteBufs.empty())
        return true
    }
}