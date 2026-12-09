package com.herocastle;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.village.VillagerProfession;

/**
 * NPCs are frozen, invulnerable villagers with a name and a tag.
 * Right-click one to hear the next line of dialogue.
 *
 * To change what they say, edit the lines below.
 */
public final class Npcs {
    public record Npc(String tag, String name, Formatting color, VillagerProfession prof,
                      int dx, double dy, int dz, float yaw, String[] lines) {}

    public static final List<Npc> ALL = List.of(
        new Npc("hc_king", "King Aldric", Formatting.GOLD, VillagerProfession.LIBRARIAN,
            0, 0.5, -3, 0f, new String[] {
                "Welcome to Castle Dawnspire, traveller. Few dare cross our drawbridge these days.",
                "The Shadow Lord's gloom creeps over the land, and my knights are too few.",
                "The old legends spoke of a hero who would arrive and wield the Power Wand.",
                "Seek Archmage Zephyr on the upper floor of this keep. The ladder is in the corner.",
                "Go, hero. All of Dawnspire believes in you."
            }),
        new Npc("hc_guard", "Captain Brenna", Formatting.RED, VillagerProfession.WEAPONSMITH,
            2, 0, 12, 0f, new String[] {
                "Halt! State your... wait. Is that the hero from the prophecy?",
                "Hold your wand, then sneak and right-click to switch powers. Right-click to unleash them.",
                "I've seen the Shadow Lord's campfires beyond the hills. Be careful out there.",
                "The King is in the throne room, straight ahead through the big doors."
            }),
        new Npc("hc_wizard", "Archmage Zephyr", Formatting.LIGHT_PURPLE, VillagerProfession.CLERIC,
            2, 8, 0, 0f, new String[] {
                "Ah, the chosen one. I have waited a very long time.",
                "The Power Wand holds seven powers: Fireball, Lightning, Teleport Dash, Flight, Super Speed and Jump, Healing Light, and Shockwave.",
                "Sneak and right-click to cycle through them. Flight is a toggle: double-tap jump to soar.",
                "Use them wisely. Here, take a wand. I always keep a spare."
            }),
        new Npc("hc_smith", "Old Torvin", Formatting.GRAY, VillagerProfession.ARMORER,
            10, 0, 5, 180f, new String[] {
                "Mind the sparks! Best forge in the kingdom, this.",
                "I'd forge you a sword, but with that wand, who needs one?",
                "Tell Captain Brenna her helmet is ready. She never listens."
            }),
        new Npc("hc_merchant", "Mira the Merchant", Formatting.GREEN, VillagerProfession.FARMER,
            -10, 0, 0, 270f, new String[] {
                "Fresh apples, finest in the land! ...Okay, only apples in the land.",
                "Please keep the lightning away from my barrels. Last time was... smoky.",
                "Business is slow since the Shadow Lord came. Free the land and I'll give you a discount!"
            })
    );

    private static final Map<String, Integer> PROGRESS = new HashMap<>();

    public static Npc byTag(String tag) {
        for (Npc n : ALL) {
            if (n.tag().equals(tag)) {
                return n;
            }
        }
        return null;
    }

    public static void talk(ServerPlayerEntity p, Entity e, Npc n) {
        String key = p.getUuidAsString() + e.getUuidAsString();
        int i = PROGRESS.getOrDefault(key, 0);
        int idx = i % n.lines().length;
        PROGRESS.put(key, i + 1);
        p.sendMessage(Text.empty()
            .append(Text.literal("[" + n.name() + "] ").formatted(n.color(), Formatting.BOLD))
            .append(Text.literal(n.lines()[idx]).formatted(Formatting.WHITE)));
        if (n.tag().equals("hc_wizard") && idx == n.lines().length - 1) {
            HeroCastleMod.giveWandIfMissing(p);
        }
    }

    public static void spawnAll(ServerWorld w, BlockPos o) {
        // Remove NPCs from an earlier /castle so they don't pile up.
        for (VillagerEntity old : w.getEntitiesByClass(VillagerEntity.class, new Box(o).expand(40),
                x -> x.getCommandTags().stream().anyMatch(t -> t.startsWith("hc_")))) {
            old.discard();
        }
        for (Npc n : ALL) {
            VillagerEntity v = EntityType.VILLAGER.create(w);
            if (v == null) {
                continue;
            }
            v.refreshPositionAndAngles(o.getX() + n.dx() + 0.5, o.getY() + n.dy(), o.getZ() + n.dz() + 0.5, n.yaw(), 0f);
            v.setVillagerData(v.getVillagerData().withProfession(n.prof()).withLevel(2));
            v.setAiDisabled(true);
            v.setInvulnerable(true);
            v.setPersistent();
            v.setCustomName(Text.literal(n.name()).formatted(n.color()));
            v.setCustomNameVisible(true);
            v.addCommandTag(n.tag());
            v.setHeadYaw(n.yaw());
            v.setBodyYaw(n.yaw());
            w.spawnEntity(v);
        }
    }

    private Npcs() {}
}
