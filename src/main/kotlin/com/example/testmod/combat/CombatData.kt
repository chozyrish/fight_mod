package com.example.testmod.combat

import dev.onyxstudios.cca.api.v3.component.Component
import dev.onyxstudios.cca.api.v3.component.ComponentKey
import dev.onyxstudios.cca.api.v3.component.ComponentRegistry
import dev.onyxstudios.cca.api.v3.component.sync.AutoSyncedComponent
import dev.onyxstudios.cca.api.v3.entity.EntityComponentFactoryRegistry
import dev.onyxstudios.cca.api.v3.entity.EntityComponentInitializer
import dev.onyxstudios.cca.api.v3.entity.RespawnCopyStrategy
import net.minecraft.nbt.CompoundTag
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.player.Player

enum class CombatStance(val idleAnim: String?) {
    NONE(null),
    NEUTRAL("stance_flash"),
    HEAVY("stance_heavy");

    fun next(): CombatStance = entries[(ordinal + 1) % entries.size]
}

// Интерфейс данных игрока
interface ICombatComponent : Component, AutoSyncedComponent {
    var stance: CombatStance
    var comboStep: Int          // Номер текущего удара в цепочке (0, 1, 2)
    var actionLockTicks: Int    // Таймер блокировки спама во время анимации удара
    var comboResetTicks: Int    // Таймер до сброса серии комбо обратно в 0
    fun tick()
}

// Реализация логики хранения и таймеров
class PlayerCombatComponent(private val player: Player) : ICombatComponent {
    override var stance: CombatStance = CombatStance.NONE
        set(value) {
            if (field != value) {
                field = value
                comboStep = 0
                // Автоматическая отправка новой стойки всем игрокам вокруг
                ModComponents.COMBAT.sync(player)
            }
        }

    override var comboStep: Int = 0
    override var actionLockTicks: Int = 0
    override var comboResetTicks: Int = 0

    override fun tick() {
        if (actionLockTicks > 0) actionLockTicks--
        if (comboResetTicks > 0) {
            comboResetTicks--
            if (comboResetTicks == 0) comboStep = 0
        }
    }

    override fun readFromNbt(tag: CompoundTag) {
        stance = CombatStance.entries.getOrElse(tag.getInt("Stance")) { CombatStance.NONE }
    }

    override fun writeToNbt(tag: CompoundTag) {
        tag.putInt("Stance", stance.ordinal)
    }
}

// Регистрация компонента в Cardinal Components API
object ModComponents : EntityComponentInitializer {
    val COMBAT: ComponentKey<ICombatComponent> = ComponentRegistry.getOrCreate(
        ResourceLocation("testmod", "combat"),
        ICombatComponent::class.java
    )

    override fun registerEntityComponentFactories(registry: EntityComponentFactoryRegistry) {
        registry.registerForPlayers(COMBAT, ::PlayerCombatComponent, RespawnCopyStrategy.NEVER_COPY)
    }
}

