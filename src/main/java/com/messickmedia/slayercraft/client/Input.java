package com.messickmedia.slayercraft.client;

import com.messickmedia.slayercraft.breath.Form;
import com.messickmedia.slayercraft.client.fx.Trails;
import com.messickmedia.slayercraft.core.Net;
import com.messickmedia.slayercraft.item.NichirinKatana;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** V breathes the chosen form. Hold X to see them all: a number casts one at once, the wheel changes the choice. H moves the scabbard, comma offers another breathing, O shows the squad, J calls the crow, N opens the sense for demons. */
public final class Input {
    // B, U, Y and M belong to Xaero's maps, B to backpacks too, I to Essential: one press must never do two things
    private static final String CAT = "key.categories.slayercraft";
    public static final KeyMapping CAST = key("cast", GLFW.GLFW_KEY_V), STANCE = key("stance", GLFW.GLFW_KEY_X), CARRY = key("carry", GLFW.GLFW_KEY_H), STYLE = key("style", GLFW.GLFW_KEY_COMMA), CROW = key("crow", GLFW.GLFW_KEY_J), SENSE = key("sense", GLFW.GLFW_KEY_N), SQUAD = key("squad", GLFW.GLFW_KEY_O);
    /** A form pressed a moment too early waits here, so fast inputs are never swallowed. */
    private static Form queued;
    private static int queuedAt, chainedAt;
    private static boolean attackWas;
    public static boolean forceStance;

    private static KeyMapping key(String n, int code) { return new KeyMapping("key.slayercraft." + n, InputConstants.Type.KEYSYM, code, CAT); }

    static void register(RegisterKeyMappingsEvent e) {
        e.register(CAST);
        e.register(STANCE);
        e.register(CARRY);
        e.register(STYLE);
        e.register(CROW);
        e.register(SENSE);
        e.register(SQUAD);
    }

    static void init(IEventBus bus) {
        // while training, the mouse belongs to the exercise
        bus.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, (InputEvent.InteractionKeyMappingTriggered e) -> {
            if (Drills.kind == com.messickmedia.slayercraft.data.Drill.NONE) return;
            e.setCanceled(true);
            e.setSwingHand(false);
        });
        bus.addListener((ClientTickEvent.Pre e) -> pre());
        bus.addListener((ClientTickEvent.Post e) -> {
            if (!Minecraft.getInstance().isPaused()) Trails.tick();
        });
        bus.addListener(Input::scroll);
        bus.addListener((ViewportEvent.ComputeFov e) -> { if (e.usedConfiguredFov()) e.setFOV(e.getFOV() * com.messickmedia.slayercraft.client.fx.RollFx.fov((float) e.getPartialTick())); });
        bus.addListener((ViewportEvent.ComputeCameraAngles e) -> {
            float into = (float) e.getPartialTick();
            if (com.messickmedia.slayercraft.client.fx.RollFx.rolling() && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
                e.setPitch(e.getPitch() + com.messickmedia.slayercraft.client.fx.RollFx.pitch(into));
                e.setRoll(e.getRoll() + com.messickmedia.slayercraft.client.fx.RollFx.roll(into));
            }
            float s = ClientState.trauma * ClientState.trauma;
            if (s < 0.001f) return;
            double t = (ClientState.tick + e.getPartialTick()) * 2.1;
            e.setRoll(e.getRoll() + (float) Math.sin(t * 1.3) * s * 2.6f);
            e.setPitch(e.getPitch() + (float) Math.sin(t * 1.9 + 1) * s * 1.7f);
            e.setYaw(e.getYaw() + (float) Math.sin(t * 1.6 + 2) * s * 1.7f);
        });
    }

    /** A breathing needs its blade; an art needs only him. */
    static boolean ready(LocalPlayer p) { return ClientState.data.style.art() || NichirinKatana.holding(p); }

    public static boolean stance() {
        Minecraft mc = Minecraft.getInstance();
        return forceStance || mc.player != null && mc.screen == null && STANCE.isDown() && ready(mc.player) && ClientState.data.forms() > 0;
    }

    private static void pre() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.isPaused()) return;
        ClientState.tick();
        FormMotion.tick(p);
        Drills.tick();
        if (ClientState.tick % 20 == 3) Marks.tick();
        if (stance()) {
            for (int i = 0; i < 9; i++) while (mc.options.keyHotbarSlots[i].consumeClick()) if (i < ClientState.data.style.count()) cast(ClientState.data.style.form(i));
        }
        // the blood has done its work: what does he want to be?
        if (ClientState.data.nature == com.messickmedia.slayercraft.data.SlayerData.UNCHOSEN && mc.screen == null && p.isAlive() && ClientState.tick - ClientState.turnAt > com.messickmedia.slayercraft.combat.Kin.TURNING) mc.setScreen(new TurnScreen());
        while (CAST.consumeClick()) if (mc.screen == null) cast(ClientState.data.chosen());
        // held down, the First Form of Thunder goes on from one enemy to the next
        if (mc.screen == null && CAST.isDown() && ClientState.chains() && ClientState.busy() == 0 && ClientState.tick - chainedAt > 6 && ClientState.data.chosen() == Form.THUNDERCLAP && ClientState.data.breath >= Form.THUNDERCLAP.cost(1)) {
            chainedAt = ClientState.tick;
            queued = null;
            send(Net.CAST, Form.THUNDERCLAP.ordinal());
        }
        while (STYLE.consumeClick()) if (mc.screen == null && ClientState.busy() == 0) {
            if (ClientState.data.next() == null) p.displayClientMessage(net.minecraft.network.chat.Component.translatable("switch.slayercraft.only_one"), true);
            else mc.setScreen(new SwitchScreen(null));
        }
        while (SQUAD.consumeClick()) if (mc.screen == null) mc.setScreen(new SquadScreen());
        while (CROW.consumeClick()) if (mc.screen == null && ClientState.data.slayer()) mc.setScreen(new CrowScreen());
        while (SENSE.consumeClick()) if (mc.screen == null) com.messickmedia.slayercraft.client.fx.Sense.toggle();
        while (CARRY.consumeClick()) if (mc.screen == null) send(Net.CARRY, 0);
        if (queued != null) {
            if (ClientState.tick - queuedAt > 8) queued = null;
            else if (ClientState.busy() == 0) {
                Form f = queued;
                queued = null;
                cast(f);
            }
        }
        if (mc.screen == null && mc.options.keyAttack.isDown() && !attackWas && ClientState.asleep > ClientState.tick) send(Net.CLASH, 0);
        boolean attack = mc.screen == null && mc.options.keyAttack.isDown();
        if (attack && !attackWas && ClientState.tick - ClientState.clashAt <= ClientState.clashLen + 2 && ClientState.clashLen > 0 && !ClientState.clashPressed) {
            ClientState.clashPressed = true;
            send(Net.CLASH, 0);
        }
        attackWas = attack;
    }

    public static void cast(Form f) {
        if (!ClientState.data.knows(f)) {
            ClientState.refuse(com.messickmedia.slayercraft.breath.Forms.UNKNOWN, f);
            return;
        }
        int busy = ClientState.busy();
        if (busy > 0) {
            if (busy <= 6) {
                queued = f;
                queuedAt = ClientState.tick;
            }
            return;
        }
        send(Net.CAST, f.ordinal());
    }

    private static void scroll(InputEvent.MouseScrollingEvent e) {
        if (!stance()) return;
        e.setCanceled(true);
        int n = ClientState.data.forms(), d = e.getScrollDeltaY() > 0 ? -1 : 1;
        if (n == 0) return;
        Form f = ClientState.data.style.form(Mth.positiveModulo(ClientState.data.chosen().index + d, n));
        ClientState.data.choose(f);
        send(Net.SELECT, f.ordinal());
    }

    public static void send(int action, int arg) { PacketDistributor.sendToServer(new Net.Act(action, arg)); }

    private Input() {}
}
