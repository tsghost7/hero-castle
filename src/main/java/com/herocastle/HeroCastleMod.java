package com.herocastle;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.BlockPos;

public class HeroCastleMod implements ModInitializer {
    public static final String MODID = "herocastle";

    public static final Item WAND = Registry.register(Registries.ITEM,
        new Identifier(MODID, "power_wand"),
        new WandItem(new FabricItemSettings().maxCount(1).rarity(Rarity.EPIC)));

    @Override
    public void onInitialize() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(WAND));

        // First time a player joins: give them the wand.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity sp = handler.player;
            if (!sp.getCommandTags().contains("hc_got_wand")) {
                sp.addCommandTag("hc_got_wand");
                giveWandIfMissing(sp);
                sp.sendMessage(Text.literal("You received the Power Wand! Type /castle to build Castle Dawnspire here.")
                    .formatted(Formatting.GOLD));
            }
        });

        // Right-click an NPC to talk to it.
        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient || !(entity instanceof VillagerEntity)) {
                return ActionResult.PASS;
            }
            for (String t : entity.getCommandTags()) {
                Npcs.Npc n = Npcs.byTag(t);
                if (n != null) {
                    // Swallow both hands so the trading screen never opens.
                    if (hand == Hand.MAIN_HAND) {
                        Npcs.talk((ServerPlayerEntity) player, entity, n);
                    }
                    return ActionResult.SUCCESS;
                }
            }
            return ActionResult.PASS;
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("castle").executes(ctx -> {
                ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                ServerWorld sw = p.getServerWorld();
                BlockPos o = p.getBlockPos();
                ctx.getSource().sendFeedback(() -> Text.literal("Building Castle Dawnspire..."), false);
                new CastleBuilder(sw, o).build();
                Npcs.spawnAll(sw, o);
                p.teleport(sw, o.getX() + 0.5, o.getY(), o.getZ() + 22.5, 180f, 0f);
                ctx.getSource().sendFeedback(() -> Text.literal("Done! Walk across the drawbridge and talk to the King."), false);
                return 1;
            }));
            dispatcher.register(CommandManager.literal("wand").executes(ctx -> {
                giveWandIfMissing(ctx.getSource().getPlayerOrThrow());
                return 1;
            }));
        });
    }

    public static void giveWandIfMissing(ServerPlayerEntity p) {
        for (int i = 0; i < p.getInventory().size(); i++) {
            if (p.getInventory().getStack(i).isOf(WAND)) {
                return;
            }
        }
        p.giveItemStack(new ItemStack(WAND));
    }
}
