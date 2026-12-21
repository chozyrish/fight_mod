package com.example.testmod.client

import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode
import dev.kosmx.playerAnim.api.layered.IAnimation
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer
import dev.kosmx.playerAnim.api.layered.ModifierLayer
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier
import dev.kosmx.playerAnim.core.util.Ease
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry
import net.minecraft.client.player.AbstractClientPlayer
import net.minecraft.resources.ResourceLocation

object CombatAnimationHelper {
    val STANCE_LAYER_ID = ResourceLocation("testmod", "stance_layer")
    val ACTION_LAYER_ID = ResourceLocation("testmod", "action_layer")

    // Настройка отображения рук и оружия от первого лица
    private val fpConfig = FirstPersonConfiguration()
        .setShowRightArm(true)
        .setShowLeftArm(true)
        .setShowRightItem(true)
        .setShowLeftItem(true)

    // Регистрация слоёв анимации (вызывается в TestModClient.onInitializeClient)
    fun registerLayers() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(STANCE_LAYER_ID, 42) {
            ModifierLayer<IAnimation>()
        }
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(ACTION_LAYER_ID, 1500) {
            ModifierLayer<IAnimation>()
        }
    }

    // Запуск или отключение зацикленной анимации стойки на базовом слое
    fun setStanceAnimation(player: AbstractClientPlayer, animName: String?, fadeTicks: Int = 6) {
        val layer = getLayer(player, STANCE_LAYER_ID) ?: return

        if (animName == null) {
            layer.replaceAnimationWithFade(
                AbstractFadeModifier.standardFadeIn(fadeTicks, Ease.INOUTSINE),
                null
            )
            return
        }

        val animation = PlayerAnimationRegistry.getAnimation(ResourceLocation("testmod", animName)) ?: return
        val animPlayer = KeyframeAnimationPlayer(animation)
            .setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL)
            .setFirstPersonConfiguration(fpConfig)

        layer.replaceAnimationWithFade(
            AbstractFadeModifier.standardFadeIn(fadeTicks, Ease.INOUTSINE),
            animPlayer
        )
    }

    // Запуск разовой анимации удара или техники на верхнем слое
    fun playActionAnimation(player: AbstractClientPlayer, animName: String, fadeTicks: Int = 2) {
        val layer = getLayer(player, ACTION_LAYER_ID) ?: return
        val animation = PlayerAnimationRegistry.getAnimation(ResourceLocation("testmod", animName)) ?: return

        val animPlayer = KeyframeAnimationPlayer(animation)
            .setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL)
            .setFirstPersonConfiguration(fpConfig)

        layer.replaceAnimationWithFade(
            AbstractFadeModifier.standardFadeIn(fadeTicks, Ease.INOUTSINE),
            animPlayer
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun getLayer(player: AbstractClientPlayer, layerId: ResourceLocation): ModifierLayer<IAnimation>? {
        return PlayerAnimationAccess.getPlayerAssociatedData(player).get(layerId) as? ModifierLayer<IAnimation>
    }
}
