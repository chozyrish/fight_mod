package com.example.testmod.combat

import com.example.testmod.network.CombatServerPackets
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.Attributes

data class AttackMove(
    val animName: String,
    val damageMultiplier: Float,
    val lockTicks: Int,     // Общая длительность анимации
    val hitDelayTicks: Int, // Задержка до активного кадра удара (20 тиков = 1 сек)
    val reach: Double,
    val angleCos: Double
)

private data class PendingHit(
    val player: ServerPlayer,
    val move: AttackMove,
    var ticksLeft: Int
)

object CombatEngine {
    private val pendingHits = mutableListOf<PendingHit>()

    private val comboMap = mapOf(
        CombatStance.NEUTRAL to listOf(
            // hitDelayTicks = 6 (0.30 сек — ровно конец замаха и начало проноса меча)
            AttackMove("flash_slash_1", 1.0f, 14, 6, 3.2, 0.5),
            AttackMove("neutral_slash_2", 1.15f, 14, 6, 3.2, 0.5),
            AttackMove("neutral_thrust_3", 1.5f, 18, 8, 4.0, 0.85)
        ),
        CombatStance.HEAVY to listOf(
            AttackMove("heavy_cleave_1", 1.6f, 20, 10, 3.8, 0.3),
            AttackMove("heavy_slam_2", 2.2f, 24, 12, 3.5, 0.4)
        )
    )

    // Шаг 1: Старт анимации при клике ЛКМ
    fun performAttack(player: ServerPlayer) {
        val comp = ModComponents.COMBAT.get(player)
        if (comp.stance == CombatStance.NONE || comp.actionLockTicks > 0) return

        val moves = comboMap[comp.stance] ?: return
        val currentMove = moves[comp.comboStep % moves.size]

        comp.actionLockTicks = currentMove.lockTicks
        comp.comboResetTicks = currentMove.lockTicks + 25
        comp.comboStep = (comp.comboStep + 1) % moves.size

        // Сразу запускаем анимацию замаха
        CombatServerPackets.broadcastAnimation(player, currentMove.animName, fadeTicks = 2)

        // Ставим сам удар в очередь на срабатывание через hitDelayTicks тиков
        pendingHits.add(PendingHit(player, currentMove, currentMove.hitDelayTicks))
    }

    // Шаг 2: Вызывается каждый тик сервера и наносит урон в нужный кадр
    fun tick() {
        val iterator = pendingHits.iterator()
        while (iterator.hasNext()) {
            val hit = iterator.next()
            hit.ticksLeft--

            if (hit.ticksLeft <= 0) {
                executeHitbox(hit.player, hit.move)
                iterator.remove()
            }
        }
    }

    // Шаг 3: Расчёт попадания, звук взмаха и урон
    private fun executeHitbox(player: ServerPlayer, move: AttackMove) {
        if (!player.isAlive) return

        player.level().playSound(
            null, player.blockPosition(),
            SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 1.0f
        )

        val lookVec = player.lookAngle
        val searchBox = player.boundingBox.inflate(move.reach)
        val baseDamage = player.getAttributeValue(Attributes.ATTACK_DAMAGE).toFloat()

        for (target in player.level().getEntitiesOfClass(LivingEntity::class.java, searchBox)) {
            if (target == player || !player.hasLineOfSight(target)) continue

            val dirToTarget = target.position().subtract(player.position()).normalize()
            if (lookVec.dot(dirToTarget) >= move.angleCos) {
                target.hurt(player.damageSources().playerAttack(player), baseDamage * move.damageMultiplier)
            }
        }
    }
}
