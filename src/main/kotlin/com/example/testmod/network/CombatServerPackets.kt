package com.example.testmod.network

import com.example.testmod.combat.CombatEngine
import com.example.testmod.combat.ModComponents
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs
import net.fabricmc.fabric.api.networking.v1.PlayerLookup
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer

object CombatServerPackets {
    val SWITCH_STANCE_C2S = ResourceLocation("testmod", "switch_stance")
    val ATTACK_C2S = ResourceLocation("testmod", "attack")
    val PLAY_ANIM_S2C = ResourceLocation("testmod", "play_anim")

    fun registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(SWITCH_STANCE_C2S) { server, player, _, _, _ ->
            server.execute {
                val comp = ModComponents.COMBAT.get(player)
                if (comp.actionLockTicks == 0) {
                    comp.stance = comp.stance.next()
                }
            }
        }

        ServerPlayNetworking.registerGlobalReceiver(ATTACK_C2S) { server, player, _, _, _ ->
            server.execute {
                CombatEngine.performAttack(player)
            }
        }
    }

    fun broadcastAnimation(player: ServerPlayer, animName: String, fadeTicks: Int = 2) {
        val buf = PacketByteBufs.create()
        buf.writeUUID(player.uuid)
        buf.writeUtf(animName)
        buf.writeInt(fadeTicks)

        ServerPlayNetworking.send(player, PLAY_ANIM_S2C, buf)
        for (tracker in PlayerLookup.tracking(player)) {
            ServerPlayNetworking.send(tracker, PLAY_ANIM_S2C, buf)
        }
    }
}
