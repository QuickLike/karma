package ru.quickliker.karma_mod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;


public class KarmaMod implements ModInitializer {

    Map<String, Integer> playerKarma = new HashMap<>();

    final int FIRST_KARMA_POINTS = 30;
    final int SECOND_KARMA_POINTS = 100;
    final int ZOMBIE_COUNT = 10;
    final int ZOMBIE_SPAWN_RADIUS = 15;
    final int SKELETON_COUNT = 10;
    final int SKELETON_SPAWN_RADIUS = 20;
    static final double MOB_SPEED = 0.35;

    @Override
    public void onInitialize() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            player.sendMessage(Text.literal(
                    "§6Карма МОД\n" +
                            "§7Карает за атаку на мирных существ\n\n" +
                            "§cКарма " + FIRST_KARMA_POINTS + "§7: Зомби\n" +
                            "§cКарма " + SECOND_KARMA_POINTS + "§7: Скелеты\n\n" +
                            "§aВаша карма: §e" +
                            playerKarma.getOrDefault(player.getName().getString(), 0)
            ), false);
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {

            if (!world.isClient() && entity instanceof PassiveEntity) {
                int karma = playerKarma.getOrDefault(player.getName().getString(), 0) + 1;
                playerKarma.put(player.getName().getString(), karma);
                if (karma % 10 == 0) {
                    player.sendMessage(Text.literal("Ваша карма увеличена до " + karma));
                }
                if (karma == FIRST_KARMA_POINTS) {
                    firstKarma(world, player);
                } else if (karma == SECOND_KARMA_POINTS) {
                    secondKarma(world, player);
                }
            }

            return ActionResult.PASS;
        });
    }

    public void firstKarma(World world, PlayerEntity player) {
        if (world.isClient()) return;
        sendTitle(
                player,
                Text.literal("НУ ВСЁ ЁПТАБЛЯ"),
                Text.literal("я наспавнил тебе зомби, получай"),
                10,   // fade in (тики)
                60,   // stay
                10    // fade out
        );
        player.playSound(
                SoundEvents.ENTITY_WITHER_SPAWN,
                2.0f,
                1.2f
        );

        ServerWorld serverWorld = (ServerWorld) world;

        spawnMobsAround(player.getX(), player.getY(), player.getZ(), serverWorld, EntityType.ZOMBIE, ZOMBIE_COUNT, ZOMBIE_SPAWN_RADIUS);
    }

    public void secondKarma(World world, PlayerEntity player) {
        sendTitle(
                player,
                Text.literal("НУ ПИЗДЕЦ"),
                Text.literal("ТЕБЯ СКЕЛЕТЫ ЩАС РАССТРЕЛЯЮТ"),
                10,   // fade in (тики)
                60,   // stay
                10    // fade out
        );

        ServerWorld serverWorld = (ServerWorld) world;

        spawnMobsAround(player.getX(), player.getY(), player.getZ(), serverWorld, EntityType.SKELETON, SKELETON_COUNT, SKELETON_SPAWN_RADIUS);
    }

    public static void sendTitle(
            PlayerEntity player,
            Text title,
            Text subtitle,
            int fadeIn,
            int stay,
            int fadeOut
    ) {
        ServerPlayerEntity serverPlayerEntity = (ServerPlayerEntity) player;
        serverPlayerEntity.networkHandler.sendPacket(new TitleFadeS2CPacket(fadeIn, stay, fadeOut));
        serverPlayerEntity.networkHandler.sendPacket(new TitleS2CPacket(title));
        serverPlayerEntity.networkHandler.sendPacket(new SubtitleS2CPacket(subtitle));
    }

    public static void spawnMobsAround(
            double x,
            double y,
            double z,
            ServerWorld serverWorld,
            EntityType<? extends HostileEntity> mobType,
            int spawnCount,
            int spawnRadius
    ) {
        for (int i = 0; i < spawnCount; i++) {

            HostileEntity mob = mobType.create(serverWorld);
            if (mob == null) continue;

            double angle = 2 * Math.PI * i / spawnCount;
            double xi = x + spawnRadius * Math.cos(angle);
            double zi = z + spawnRadius * Math.sin(angle);

            mob.refreshPositionAndAngles(
                    xi,
                    y + 1,
                    zi,
                    serverWorld.random.nextFloat() * 360f,
                    0f
            );

            if (mob.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED) != null) {
                Objects.requireNonNull(mob.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED))
                        .setBaseValue(MOB_SPEED);
            }

            mob.initialize(
                    serverWorld,
                    serverWorld.getLocalDifficulty(mob.getBlockPos()),
                    SpawnReason.EVENT,
                    null
            );

            serverWorld.spawnEntity(mob);
        }
    }
}
