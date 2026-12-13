package com.apocollis.aqtweaks.twilightforest;

import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.TwilightForestModuleConfig;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * A short gray hint when Salis Mundus is used on a Carminite Reactor inside an unfinished or useless casing. It runs
 * after the two ritual handlers and only for clicks they left alone, never cancels, and so leaves Twilight Forest's own
 * arming (six redstone blocks) untouched. Needs only Forge and vanilla types; registered with the rituals' parents.
 */
public final class CarminiteReactorShellHintHandler {

    private static final ResourceLocation TOWER_DEVICE_RL = new ResourceLocation("twilightforest", "tower_device");
    private static final ResourceLocation SALIS_MUNDUS_RL = new ResourceLocation("thaumcraft", "salis_mundus");
    private static final EnumFacing[] FACES = {EnumFacing.UP, EnumFacing.DOWN, EnumFacing.NORTH, EnumFacing.SOUTH,
            EnumFacing.EAST, EnumFacing.WEST};
    private static final int COOLDOWN_TICKS = 60;

    private final Map<UUID, Long> lastHint = new HashMap<>();
    private String cachedCasing;
    private String cachedCap;
    private VoidBreachShell.Resolved cachedShell;

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!TwilightForestModuleConfig.reactor.enableCasingHints || event.getHand() != EnumHand.MAIN_HAND) {
            return;
        }
        World world = event.getWorld();
        if (world.isRemote) {
            return;
        }
        BlockPos pos = event.getPos();
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        if (!TOWER_DEVICE_RL.equals(block.getRegistryName()) || block.getMetaFromState(state) != 12) {
            return;
        }
        ItemStack held = event.getItemStack();
        if (held.isEmpty() || !SALIS_MUNDUS_RL.equals(held.getItem().getRegistryName())) {
            return;
        }
        String[] names = new String[VoidBreachShell.FACE_COUNT];
        int[] metas = new int[VoidBreachShell.FACE_COUNT];
        for (int i = 0; i < FACES.length; i++) {
            IBlockState s = world.getBlockState(pos.offset(FACES[i]));
            ResourceLocation rl = s.getBlock().getRegistryName();
            names[i] = rl == null ? null : rl.toString();
            metas[i] = s.getBlock().getMetaFromState(s);
        }
        int hint = VoidBreachShell.hint(names, metas, shell());
        if (hint == VoidBreachShell.HINT_NONE) {
            return;
        }
        EntityPlayer player = event.getEntityPlayer();
        long now = world.getTotalWorldTime();
        Long last = lastHint.get(player.getUniqueID());
        if (last != null && now - last < COOLDOWN_TICKS) {
            return;
        }
        lastHint.put(player.getUniqueID(), now);
        TextComponentTranslation msg = new TextComponentTranslation(hint == VoidBreachShell.HINT_INCOMPLETE
                ? "chat.aqtweaks.twilightforest.reactor_shell_incomplete"
                : "chat.aqtweaks.twilightforest.reactor_shell_wrong");
        msg.getStyle().setColor(TextFormatting.GRAY);
        player.sendMessage(msg);
    }

    private VoidBreachShell.Resolved shell() {
        com.apocollis.aqtweaks.ArcanaQuestTweaksConfig.VoidBreach cfg = TwilightForestModuleConfig.voidBreach;
        if (cachedShell == null || !Objects.equals(cachedCasing, cfg.casingBlock) || !Objects.equals(cachedCap, cfg.capBlock)) {
            cachedCasing = cfg.casingBlock;
            cachedCap = cfg.capBlock;
            cachedShell = VoidBreachShell.resolve(cfg.casingBlock, cfg.capBlock);
        }
        return cachedShell;
    }
}
