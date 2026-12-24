package com.apocollis.aqtweaks.reskillable;

import com.apocollis.aqtweaks.ArcanaQuestTweaks;
import com.apocollis.aqtweaks.ArcanaQuestTweaksConfig;
import com.apocollis.aqtweaks.reskillable.client.PacketProspectorMarks;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * Ore positions counted by one prospecting-pick click. {@code ItemProspector.onItemUse} also runs on the client thread
 * in single player (the HEAD and RETURN hooks fire there too), so the state is per thread; only the server sends marks.
 */
public final class ProspectorSample {

    private static final int CAP = 8192;

    private static final class State {
        final List<BlockPos> marks = new ArrayList<>();
        EntityPlayer player;
        BlockPos pos;
    }

    private static final ThreadLocal<State> STATE = ThreadLocal.withInitial(State::new);

    private ProspectorSample() {}

    public static void begin(EntityPlayer clicker) {
        State s = STATE.get();
        s.player = clicker;
        s.pos = null;
        s.marks.clear();
    }

    public static EntityPlayer player() {
        return STATE.get().player;
    }

    public static void pos(BlockPos scanned) {
        STATE.get().pos = scanned;
    }

    public static void note() {
        State s = STATE.get();
        if (s.pos == null || s.marks.size() >= CAP) return;
        s.marks.add(s.pos.toImmutable());
    }

    public static void finish() {
        State s = STATE.get();
        EntityPlayer clicker = s.player;
        s.player = null;
        s.pos = null;
        if (clicker == null || clicker.world.isRemote || !(clicker instanceof EntityPlayerMP)) {
            s.marks.clear();
            return;
        }
        if (!PerkAccess.on(clicker, "aqtweaks:prospector",
                ArcanaQuestTweaksConfig.ReskillableModuleConfig.perks.prospector.enable)) {
            s.marks.clear();
            return;
        }
        List<BlockPos> copy = new ArrayList<>(s.marks);
        s.marks.clear();
        ArcanaQuestTweaks.NETWORK.sendTo(new PacketProspectorMarks(copy), (EntityPlayerMP) clicker);
    }
}
