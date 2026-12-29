package io.github.yanney.cobblemonskyblock.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.yanney.cobblemonskyblock.CobblemonSkyblock;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Minage du générateur de cobble sans les mains (demandé par Yann, 29/12).
 *
 * <p>Ne casse qu'une seule case, celle où l'eau et la lave se touchent : ni les murs, ni le reste de l'île.
 * Rien ne s'affiche pendant le minage ; un message n'apparaît que s'il s'arrête tout seul.</p>
 */
public final class CobbleMiner {
    private static final KeyMapping KEY = new KeyMapping("key.cobblemonskyblock.mine", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_I, "key.categories.cobblemonskyblock");
    /** Coups gardés sur la pioche. */
    private static final int DURABILITY_LEFT = 5;
    /** Temps laissé pour viser la cobble après l'appui (la case peut être vide à cet instant). */
    private static final int AIM_TICKS = 60;
    /** Sans cobble pendant ce temps (hors Pokémon devant la case), le générateur est cassé. */
    private static final int LOST_TICKS = 600;

    private static boolean active;
    private static BlockPos target;
    private static Vec3 start;
    private static Level level;
    private static float health;
    private static int slot;
    private static int idleTicks;

    private CobbleMiner() {}

    static void register() {
        KeyBindingHelper.registerKeyBinding(KEY);
        ClientTickEvents.END_CLIENT_TICK.register(CobbleMiner::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> active = false);
    }

    public static boolean isActive() {
        return active;
    }

    /** Vrai si le viseur est sur la case du générateur et qu'elle contient de la pierre. */
    public static boolean isOnTarget() {
        Minecraft client = Minecraft.getInstance();
        return active && target != null && client.level != null
                && client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && hit.getBlockPos().equals(target) && isStone(client.level.getBlockState(target));
    }

    private static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        while (KEY.consumeClick()) {
            if (active) {
                active = false;
            } else if (player != null) {
                begin(player);
            }
        }
        if (!active) return;
        if (player == null || player.level() != level || !player.isAlive()) {
            active = false;
            return;
        }
        String reason = stopReason(client, player);
        if (reason != null) stop(client, player, reason);
    }

    private static void begin(LocalPlayer player) {
        active = true;
        target = null;
        start = player.position();
        level = player.level();
        health = player.getHealth() + player.getAbsorptionAmount();
        slot = player.getInventory().selected;
        idleTicks = 0;
    }

    private static String stopReason(Minecraft client, LocalPlayer player) {
        float now = player.getHealth() + player.getAbsorptionAmount();
        if (now < health || player.hurtTime > 0) return "hurt";
        health = now;
        Vec3 position = player.position();
        if (position.y < start.y - 0.6 || position.distanceToSqr(start) > 2.25) return "moved";
        ItemStack tool = player.getMainHandItem();
        boolean pickaxe = tool.is(ItemTags.PICKAXES);
        if (target == null && !pickaxe) return "aim";
        if (!pickaxe || player.getInventory().selected != slot
                || tool.isDamageableItem() && tool.getMaxDamage() - tool.getDamageValue() <= DURABILITY_LEFT) return "tool";
        ItemStack cobble = new ItemStack(Items.COBBLESTONE);
        if (player.getInventory().getFreeSlot() < 0 && player.getInventory().getSlotWithRemainingSpace(cobble) < 0) return "full";

        if (target == null && client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && isStone(level.getBlockState(hit.getBlockPos())) && isGenerator(level, hit.getBlockPos())) {
            target = hit.getBlockPos().immutable();
        }
        boolean blocked = client.hitResult != null && client.hitResult.getType() == HitResult.Type.ENTITY;
        idleTicks = isOnTarget() || blocked ? 0 : idleTicks + 1;
        if (target == null) return idleTicks > AIM_TICKS ? "aim" : null;
        return idleTicks > LOST_TICKS ? "lost" : null;
    }

    private static void stop(Minecraft client, LocalPlayer player, String reason) {
        active = false;
        player.displayClientMessage(Component.translatable("message.cobblemonskyblock.mine." + reason), true);
        CobblemonSkyblock.LOGGER.info("Minage automatique arrêté : {}", reason);
        // Le jeu clignote dans la barre des tâches si Yann est sur une autre fenêtre.
        if (!client.isWindowActive()) GLFW.glfwRequestWindowAttention(client.getWindow().getWindow());
    }

    private static boolean isStone(BlockState state) {
        return state.is(Blocks.COBBLESTONE) || state.is(Blocks.STONE);
    }

    /** L'eau et la lave touchent toutes les deux la case : c'est là que la cobble se reforme. */
    private static boolean isGenerator(Level level, BlockPos pos) {
        boolean water = false;
        boolean lava = false;
        for (Direction side : Direction.values()) {
            FluidState fluid = level.getFluidState(pos.relative(side));
            water |= fluid.is(FluidTags.WATER);
            lava |= fluid.is(FluidTags.LAVA);
        }
        return water && lava;
    }
}
