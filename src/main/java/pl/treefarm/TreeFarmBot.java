package pl.treefarm;

import net.minecraft.block.BlockState;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.SaplingBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.Generic3x3ContainerScreenHandler;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Petla: skrzynka -> bone meal -> dispenser -> sadzonka -> (przycisk) -> drzewo -> rabanie -> zbieranie -> od nowa.
 * Miejsce sadzenia = blok bezposrednio PRZED dispenserem (tam wystrzeliwuje bone meal).
 */
public class TreeFarmBot {
    private enum State { IDLE, DECIDE, CONTAINER_GO, CONTAINER_WAIT, CONTAINER_WORK, CONTAINER_SETTLE, PLANT, GROW, CHOP, COLLECT, HOME }
    private enum Purpose { SUPPLY, STOCK }
    private enum Walk { ARRIVED, MOVING, STUCK }

    private boolean running = false;
    private State state = State.IDLE;
    private Purpose purpose = Purpose.SUPPLY;
    private int timer = 0;
    private int cooldown = 0;

    private BlockPos saplingPos;
    private Vec3d home = Vec3d.ZERO;

    // bone meal / zapasy
    private int dispenserEstimate = -1;
    private int sinceStock = 0;
    private boolean starvedBone = false;
    private boolean starvedSapling = false;
    private int consecutiveStock = 0;

    // kontener
    private int openTries = 0;
    private final ArrayDeque<Integer> clickQueue = new ArrayDeque<>();
    private boolean queuedBone = false;
    private boolean queuedSapling = false;
    private boolean neededSapling = false;
    private boolean neededBone = false;

    // ruch
    private Vec3d lastWalkPos = Vec3d.ZERO;
    private int walkStuck = 0;

    // sadzenie / wzrost
    private int plantTries = 0;
    private int equipTries = 0;
    private int growClicks = 0;

    // rabanie
    private final Set<BlockPos> treeLogs = new HashSet<>();
    private final Set<BlockPos> ignoredLogs = new HashSet<>();
    private BlockPos targetLog = null;
    private int chopStuck = 0;

    // zbieranie
    private int collectTicks = 0;
    private int homeTicks = 0;
    private final Set<Integer> ignoredItems = new HashSet<>();

    public boolean isRunning() {
        return running;
    }

    public void toggle(MinecraftClient mc) {
        if (running) stop(mc, "§e[TreeFarm] Zatrzymano.");
        else start(mc);
    }

    // ------------------------------------------------------------------ start / stop

    public void start(MinecraftClient mc) {
        TreeFarmConfig cfg = TreeFarmConfig.INSTANCE;
        if (mc.player == null || mc.world == null) return;

        BlockPos dp = TreeFarmConfig.toPos(cfg.dispenser);
        if (dp == null) { msg(mc, "§c[TreeFarm] Najpierw ustaw DISPENSER (klawisz J)."); return; }
        if (TreeFarmConfig.toPos(cfg.chest) == null) { msg(mc, "§c[TreeFarm] Najpierw ustaw SKRZYNKĘ (klawisz J)."); return; }

        BlockState ds = mc.world.getBlockState(dp);
        if (!(ds.getBlock() instanceof DispenserBlock)) {
            msg(mc, "§c[TreeFarm] W zapisanym miejscu nie ma dispensera (albo stoisz za daleko i chunk nie jest załadowany).");
            return;
        }
        saplingPos = dp.offset(ds.get(DispenserBlock.FACING));
        home = mc.player.getPos();

        dispenserEstimate = -1;
        sinceStock = 0;
        starvedBone = false;
        starvedSapling = false;
        consecutiveStock = 0;
        cooldown = 0;
        timer = 0;
        growClicks = 0;
        treeLogs.clear();
        ignoredLogs.clear();
        clickQueue.clear();
        walkStuck = 0;

        running = true;
        state = State.DECIDE;
        msg(mc, "§a[TreeFarm] Start. Miejsce sadzenia: " + saplingPos.getX() + " " + saplingPos.getY() + " " + saplingPos.getZ());
        if (TreeFarmConfig.toPos(cfg.trigger) == null) {
            msg(mc, "§7[TreeFarm] Nie ustawiono przycisku - dispenser musi być odpalany redstonem na zewnątrz.");
        }
    }

    public void stop(MinecraftClient mc, String reason) {
        State prev = state;
        running = false;
        state = State.IDLE;
        clickQueue.clear();
        if (mc == null) return;
        releaseKeys(mc);
        if (mc.interactionManager != null) mc.interactionManager.cancelBlockBreaking();
        if (mc.player != null) {
            boolean inContainer = prev == State.CONTAINER_WAIT || prev == State.CONTAINER_WORK || prev == State.CONTAINER_SETTLE;
            if (inContainer && mc.player.currentScreenHandler != mc.player.playerScreenHandler) {
                mc.player.closeHandledScreen();
            }
            if (reason != null) msg(mc, reason);
        }
    }

    private void msg(MinecraftClient mc, String text) {
        if (mc.player != null) mc.player.sendMessage(Text.literal(text), false);
    }

    private void releaseKeys(MinecraftClient mc) {
        if (mc.options == null) return;
        mc.options.forwardKey.setPressed(false);
        mc.options.jumpKey.setPressed(false);
    }

    // ------------------------------------------------------------------ tick

    public void tick(MinecraftClient mc) {
        if (!running) return;
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null) {
            running = false;
            state = State.IDLE;
            return;
        }
        releaseKeys(mc);

        if (p.getHealth() < 6.0f) { stop(mc, "§c[TreeFarm] Niskie HP - zatrzymuję bota."); return; }

        boolean containerState = state == State.CONTAINER_WAIT || state == State.CONTAINER_WORK || state == State.CONTAINER_SETTLE;
        if (mc.currentScreen != null && !(containerState && mc.currentScreen instanceof HandledScreen)) return; // pauza

        sinceStock++;
        if (cooldown > 0) { cooldown--; return; }

        switch (state) {
            case DECIDE -> decide(mc);
            case CONTAINER_GO -> containerGo(mc);
            case CONTAINER_WAIT -> containerWait(mc);
            case CONTAINER_WORK -> containerWork(mc);
            case CONTAINER_SETTLE -> containerSettle(mc);
            case PLANT -> plant(mc);
            case GROW -> grow(mc);
            case CHOP -> chop(mc);
            case COLLECT -> collect(mc);
            case HOME -> goHome(mc);
            default -> { }
        }
    }

    // ------------------------------------------------------------------ decyzje

    private boolean needStock() {
        if (TreeFarmConfig.toPos(TreeFarmConfig.INSTANCE.trigger) != null) return dispenserEstimate < 3;
        return dispenserEstimate < 0 || sinceStock > 3000;
    }

    private void decide(MinecraftClient mc) {
        TreeFarmConfig cfg = TreeFarmConfig.INSTANCE;
        BlockState s = mc.world.getBlockState(saplingPos);

        if (s.isIn(BlockTags.LOGS)) {
            if (!cfg.chop) { stop(mc, "§e[TreeFarm] Drzewo urosło, ale rąbanie jest wyłączone."); return; }
            startChop(mc);
            return;
        }

        if (s.isAir()) {
            if (!cfg.plant) { stop(mc, "§e[TreeFarm] Brak sadzonki, a sadzenie jest wyłączone."); return; }
            if (findSapling(mc.player) < 0) {
                if (starvedSapling) { stop(mc, "§c[TreeFarm] Brak sadzonek w skrzynce i w ekwipunku."); return; }
                beginContainer(Purpose.SUPPLY);
                return;
            }
            plantTries = 0;
            equipTries = 0;
            state = State.PLANT;
            return;
        }

        if (s.getBlock() instanceof SaplingBlock) {
            if (needStock()) {
                if (consecutiveStock > 4) {
                    stop(mc, "§c[TreeFarm] Nie mogę włożyć bone meala do dispensera (pełny / zła pozycja?).");
                    return;
                }
                int inv = invCount(mc.player, Items.BONE_MEAL);
                if (dispenserEstimate < 0 || inv > 0) { beginContainer(Purpose.STOCK); return; }
                if (!starvedBone) { beginContainer(Purpose.SUPPLY); return; }
                if (dispenserEstimate < 1) { stop(mc, "§c[TreeFarm] Brak bone meala w skrzynce, ekwipunku i dispenserze."); return; }
            }
            consecutiveStock = 0;
            state = State.GROW;
            return;
        }

        stop(mc, "§c[TreeFarm] Miejsce sadzenia zajęte przez: " + s.getBlock().getName().getString());
    }

    // ------------------------------------------------------------------ kontenery

    private void beginContainer(Purpose pu) {
        purpose = pu;
        openTries = 0;
        state = State.CONTAINER_GO;
    }

    private void containerGo(MinecraftClient mc) {
        TreeFarmConfig cfg = TreeFarmConfig.INSTANCE;
        ClientPlayerEntity p = mc.player;
        BlockPos tp = TreeFarmConfig.toPos(purpose == Purpose.SUPPLY ? cfg.chest : cfg.dispenser);
        if (tp == null) { stop(mc, "§c[TreeFarm] Brak ustawionej pozycji."); return; }
        Vec3d c = Vec3d.ofCenter(tp);

        if (p.getEyePos().distanceTo(c) > 4.0) {
            Walk w = walkTo(mc, c, 1.8);
            if (w != Walk.MOVING) {
                stop(mc, "§c[TreeFarm] Nie mogę podejść do " + (purpose == Purpose.SUPPLY ? "skrzynki" : "dispensera")
                        + ". Ustaw ją bliżej miejsca startu.");
            }
            return;
        }
        lookAt(p, c);
        useBlock(mc, tp);
        state = State.CONTAINER_WAIT;
        timer = 40;
    }

    private void containerWait(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        ScreenHandler h = p.currentScreenHandler;
        boolean open = h != p.playerScreenHandler
                && (purpose == Purpose.SUPPLY ? h instanceof GenericContainerScreenHandler : h instanceof Generic3x3ContainerScreenHandler);
        if (open) {
            buildQueue(mc, h);
            state = State.CONTAINER_WORK;
            timer = 3;
            return;
        }
        if (--timer <= 0) {
            if (++openTries >= 3) {
                stop(mc, "§c[TreeFarm] Nie udało się otworzyć " + (purpose == Purpose.SUPPLY ? "skrzynki" : "dispensera") + ".");
            } else {
                state = State.CONTAINER_GO;
            }
        }
    }

    private void buildQueue(MinecraftClient mc, ScreenHandler h) {
        TreeFarmConfig cfg = TreeFarmConfig.INSTANCE;
        PlayerInventory inv = mc.player.getInventory();
        clickQueue.clear();
        queuedBone = false;
        queuedSapling = false;

        if (purpose == Purpose.SUPPLY) {
            int bone = invCount(mc.player, Items.BONE_MEAL);
            neededBone = bone < cfg.boneMealCarry;
            neededSapling = cfg.plant && findSapling(mc.player) < 0;
            boolean needSap = neededSapling;
            for (Slot s : h.slots) {
                if (s.inventory == inv) continue;
                ItemStack st = s.getStack();
                if (st.isEmpty()) continue;
                if (st.isOf(Items.BONE_MEAL) && bone < cfg.boneMealCarry) {
                    clickQueue.add(s.id);
                    bone += st.getCount();
                    queuedBone = true;
                } else if (needSap && st.isIn(ItemTags.SAPLINGS)) {
                    clickQueue.add(s.id);
                    needSap = false;
                    queuedSapling = true;
                }
            }
        } else {
            for (Slot s : h.slots) {
                if (s.inventory != inv) continue;
                if (s.getStack().isOf(Items.BONE_MEAL)) clickQueue.add(s.id);
            }
        }
    }

    private void containerWork(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        ScreenHandler h = p.currentScreenHandler;
        if (h == p.playerScreenHandler) { state = State.DECIDE; return; } // zamkniete z zewnatrz
        if (timer > 0) { timer--; return; }

        Integer slot = clickQueue.poll();
        if (slot != null) {
            mc.interactionManager.clickSlot(h.syncId, slot, 0, SlotActionType.QUICK_MOVE, p);
            timer = 2;
            return;
        }

        if (purpose == Purpose.STOCK) {
            state = State.CONTAINER_SETTLE;
            timer = 10;
            return;
        }

        // SUPPLY gotowe
        if (neededBone) {
            if (queuedBone) starvedBone = false;
            else if (invCount(p, Items.BONE_MEAL) == 0) starvedBone = true;
        }
        if (neededSapling) {
            starvedSapling = !queuedSapling;
        }
        p.closeHandledScreen();
        state = State.DECIDE;
        cooldown = 6;
    }

    private void containerSettle(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        ScreenHandler h = p.currentScreenHandler;
        if (--timer > 0) return;
        int cnt = 0;
        if (h != p.playerScreenHandler) {
            for (Slot s : h.slots) {
                if (s.inventory == p.getInventory()) continue;
                ItemStack st = s.getStack();
                if (st.isOf(Items.BONE_MEAL)) cnt += st.getCount();
            }
        }
        dispenserEstimate = cnt;
        sinceStock = 0;
        consecutiveStock++;
        if (h != p.playerScreenHandler) p.closeHandledScreen();
        state = State.DECIDE;
        cooldown = 6;
    }

    // ------------------------------------------------------------------ sadzenie

    private void plant(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (timer > 0) { timer--; return; }

        BlockState s = mc.world.getBlockState(saplingPos);
        if (!s.isAir()) { growClicks = 0; consecutiveStock = 0; state = State.DECIDE; return; }

        BlockPos ground = saplingPos.down();
        if (!mc.world.getBlockState(ground).isIn(BlockTags.DIRT)) {
            stop(mc, "§c[TreeFarm] Pod miejscem sadzenia musi być ziemia/trawa.");
            return;
        }

        Vec3d top = new Vec3d(saplingPos.getX() + 0.5, saplingPos.getY(), saplingPos.getZ() + 0.5);
        if (p.getEyePos().distanceTo(top) > 4.0) {
            Walk w = walkTo(mc, top, 1.8);
            if (w != Walk.MOVING) stop(mc, "§c[TreeFarm] Nie mogę podejść do miejsca sadzenia.");
            return;
        }

        if (!equipSapling(mc)) {
            if (++equipTries > 12) stop(mc, "§c[TreeFarm] Nie mogę wziąć sadzonki do ręki.");
            timer = 3;
            return;
        }

        lookAt(p, top);
        BlockHitResult r = new BlockHitResult(top, Direction.UP, ground, false);
        mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, r);
        p.swingHand(Hand.MAIN_HAND);
        if (++plantTries > 5) { stop(mc, "§c[TreeFarm] Nie udało się posadzić sadzonki."); return; }
        timer = 8;
    }

    private boolean equipSapling(MinecraftClient mc) {
        PlayerInventory inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) {
            if (inv.getStack(i).isIn(ItemTags.SAPLINGS)) { inv.selectedSlot = i; return true; }
        }
        for (int i = 9; i < 36; i++) {
            if (inv.getStack(i).isIn(ItemTags.SAPLINGS)) {
                mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, i, inv.selectedSlot,
                        SlotActionType.SWAP, mc.player);
                return false;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ wzrost (bone meal)

    private void grow(MinecraftClient mc) {
        TreeFarmConfig cfg = TreeFarmConfig.INSTANCE;
        ClientPlayerEntity p = mc.player;
        if (timer > 0) { timer--; return; }

        BlockState s = mc.world.getBlockState(saplingPos);
        if (!(s.getBlock() instanceof SaplingBlock)) { state = State.DECIDE; return; }

        BlockPos tp = TreeFarmConfig.toPos(cfg.trigger);
        if (tp == null) {
            // dispenser odpalany z zewnatrz - tylko czekamy
            if (sinceStock > 3000) { state = State.DECIDE; return; }
            timer = 20;
            return;
        }

        if (dispenserEstimate < 1) { state = State.DECIDE; return; }

        Vec3d c = Vec3d.ofCenter(tp);
        if (p.getEyePos().distanceTo(c) > 4.0) {
            Walk w = walkTo(mc, c, 1.8);
            if (w != Walk.MOVING) stop(mc, "§c[TreeFarm] Nie mogę podejść do przycisku/dźwigni.");
            return;
        }

        BlockState ts = mc.world.getBlockState(tp);
        lookAt(p, c);
        useBlock(mc, tp);
        growClicks++;
        dispenserEstimate--;
        timer = ts.getBlock() instanceof LeverBlock ? 10 : 30;

        if (growClicks > 100) {
            stop(mc, "§c[TreeFarm] Sadzonka nie rośnie mimo wielu prób. Sprawdź: czy dispenser celuje w sadzonkę, "
                    + "czy przycisk go odpala i czy drzewo ma miejsce (min. ok. 7 bloków w górę).");
        }
    }

    // ------------------------------------------------------------------ rabanie

    private void startChop(MinecraftClient mc) {
        treeLogs.clear();
        ignoredLogs.clear();
        targetLog = null;
        chopStuck = 0;
        walkStuck = 0;

        // Tylko pnie polaczone z drzewem (zeby nie scinac cudzych budowli)
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        q.add(saplingPos);
        treeLogs.add(saplingPos);
        while (!q.isEmpty() && treeLogs.size() < 300) {
            BlockPos b = q.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos n = b.add(dx, dy, dz);
                        if (treeLogs.contains(n)) continue;
                        if (Math.abs(n.getX() - saplingPos.getX()) > 8 || Math.abs(n.getZ() - saplingPos.getZ()) > 8) continue;
                        if (n.getY() < saplingPos.getY() || n.getY() > saplingPos.getY() + 24) continue;
                        if (mc.world.getBlockState(n).isIn(BlockTags.LOGS)) {
                            treeLogs.add(n);
                            q.add(n);
                        }
                    }
                }
            }
        }
        state = State.CHOP;
    }

    private void chop(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        treeLogs.removeIf(b -> ignoredLogs.contains(b) || !mc.world.getBlockState(b).isIn(BlockTags.LOGS));

        if (treeLogs.isEmpty()) {
            mc.interactionManager.cancelBlockBreaking();
            collectTicks = 0;
            ignoredItems.clear();
            state = State.COLLECT;
            return;
        }
        if (inventoryFull(p)) { stop(mc, "§c[TreeFarm] Ekwipunek pełny - zrób miejsce i uruchom ponownie (K)."); return; }

        if (targetLog == null || !treeLogs.contains(targetLog)) {
            targetLog = pickLog(p);
            chopStuck = 0;
        }

        Vec3d c = Vec3d.ofCenter(targetLog);
        if (p.getEyePos().distanceTo(c) <= 4.3) {
            mineBlock(mc, targetLog);
            return;
        }

        Walk w = walkTo(mc, new Vec3d(c.x, p.getY(), c.z), 0.45);
        if (w == Walk.ARRIVED) {
            // stoimy pod klockiem, ale jest za wysoko - skacz
            if (p.isOnGround()) mc.options.jumpKey.setPressed(true);
            chopStuck++;
        }
        if (w == Walk.STUCK || chopStuck > 100) {
            ignoredLogs.add(targetLog);
            targetLog = null;
            walkStuck = 0;
            chopStuck = 0;
        }
    }

    private BlockPos pickLog(ClientPlayerEntity p) {
        BlockPos best = null;
        boolean bestReach = false;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos b : treeLogs) {
            Vec3d c = Vec3d.ofCenter(b);
            boolean reach = p.getEyePos().distanceTo(c) <= 4.3;
            double d = c.squaredDistanceTo(p.getPos());
            boolean better;
            if (best == null) better = true;
            else if (reach != bestReach) better = reach;
            else if (b.getY() != best.getY()) better = b.getY() < best.getY();
            else better = d < bestDist;
            if (better) {
                best = b;
                bestReach = reach;
                bestDist = d;
            }
        }
        return best;
    }

    private void mineBlock(MinecraftClient mc, BlockPos pos) {
        ClientPlayerEntity p = mc.player;
        BlockState st = mc.world.getBlockState(pos);
        if (st.isAir()) return;
        Vec3d c = Vec3d.ofCenter(pos);
        lookAt(p, c);
        selectBestTool(mc, st);
        Vec3d e = p.getEyePos();
        Direction side = Direction.getFacing(e.x - c.x, e.y - c.y, e.z - c.z);
        if (mc.interactionManager.updateBlockBreakingProgress(pos, side)) {
            p.swingHand(Hand.MAIN_HAND);
        }
    }

    private void selectBestTool(MinecraftClient mc, BlockState st) {
        PlayerInventory inv = mc.player.getInventory();
        int best = inv.selectedSlot;
        float bestSpeed = inv.getStack(best).getMiningSpeedMultiplier(st);
        for (int i = 0; i < 9; i++) {
            float sp = inv.getStack(i).getMiningSpeedMultiplier(st);
            if (sp > bestSpeed + 0.01f) {
                bestSpeed = sp;
                best = i;
            }
        }
        inv.selectedSlot = best;
    }

    // ------------------------------------------------------------------ zbieranie / powrot

    private void collect(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        collectTicks++;
        ItemEntity best = null;
        double bd = Double.MAX_VALUE;
        for (ItemEntity e : mc.world.getEntitiesByClass(ItemEntity.class, new Box(saplingPos).expand(9), x -> !x.isRemoved())) {
            if (ignoredItems.contains(e.getId())) continue;
            ItemStack st = e.getStack();
            if (!(st.isIn(ItemTags.LOGS) || st.isIn(ItemTags.SAPLINGS))) continue;
            double d = e.squaredDistanceTo(p);
            if (d < bd) { bd = d; best = e; }
        }
        if (best == null || collectTicks > 400) {
            homeTicks = 0;
            state = State.HOME;
            return;
        }
        Walk w = walkTo(mc, best.getPos(), 0.3);
        if (w == Walk.STUCK) {
            ignoredItems.add(best.getId());
            walkStuck = 0;
        }
    }

    private void goHome(MinecraftClient mc) {
        homeTicks++;
        Walk w = walkTo(mc, home, 0.5);
        if (w != Walk.MOVING || homeTicks > 200) {
            growClicks = 0;
            state = State.DECIDE;
        }
    }

    // ------------------------------------------------------------------ ruch / patrzenie / klikanie

    private Walk walkTo(MinecraftClient mc, Vec3d target, double dist) {
        ClientPlayerEntity p = mc.player;
        double dx = target.x - p.getX();
        double dz = target.z - p.getZ();
        double h = Math.sqrt(dx * dx + dz * dz);
        if (h <= dist) { walkStuck = 0; return Walk.ARRIVED; }

        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        p.setYaw(approach(p.getYaw(), yaw, 45f));
        p.setPitch(approach(p.getPitch(), 0f, 20f));

        if (Math.abs(MathHelper.wrapDegrees(yaw - p.getYaw())) < 50f) {
            mc.options.forwardKey.setPressed(true);
        }
        if (p.horizontalCollision) {
            BlockPos ob = obstacle(mc);
            if (ob != null) {
                mc.options.forwardKey.setPressed(false);
                mineBlock(mc, ob);
            } else if (p.isOnGround()) {
                mc.options.jumpKey.setPressed(true);
            }
        }

        if (p.getPos().squaredDistanceTo(lastWalkPos) < 0.0004) walkStuck++;
        else walkStuck = 0;
        lastWalkPos = p.getPos();
        return walkStuck > 100 ? Walk.STUCK : Walk.MOVING;
    }

    /** liscie przed graczem (na wysokosci nog / glowy) - te mozna zniszczyc, zeby przejsc */
    private BlockPos obstacle(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        BlockPos f = p.getBlockPos().offset(p.getHorizontalFacing());
        BlockPos[] cand = {f, f.up()};
        for (BlockPos b : cand) {
            if (mc.world.getBlockState(b).isIn(BlockTags.LEAVES)) return b;
        }
        return null;
    }

    private void lookAt(ClientPlayerEntity p, Vec3d t) {
        Vec3d e = p.getEyePos();
        double dx = t.x - e.x, dy = t.y - e.y, dz = t.z - e.z;
        double h = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, h));
        p.setYaw(approach(p.getYaw(), yaw, 40f));
        p.setPitch(MathHelper.clamp(approach(p.getPitch(), pitch, 30f), -90f, 90f));
    }

    private float approach(float cur, float target, float max) {
        float d = MathHelper.wrapDegrees(target - cur);
        return cur + MathHelper.clamp(d, -max, max);
    }

    private void useBlock(MinecraftClient mc, BlockPos pos) {
        ClientPlayerEntity p = mc.player;
        Vec3d c = Vec3d.ofCenter(pos);
        Vec3d e = p.getEyePos();
        Direction side = Direction.getFacing(e.x - c.x, e.y - c.y, e.z - c.z);
        Vec3d hit = c.add(side.getOffsetX() * 0.5, side.getOffsetY() * 0.5, side.getOffsetZ() * 0.5);
        BlockHitResult r = new BlockHitResult(hit, side, pos, false);
        mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, r);
        p.swingHand(Hand.MAIN_HAND);
    }

    // ------------------------------------------------------------------ ekwipunek

    private int invCount(ClientPlayerEntity p, Item item) {
        PlayerInventory inv = p.getInventory();
        int n = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack st = inv.getStack(i);
            if (st.isOf(item)) n += st.getCount();
        }
        return n;
    }

    private int findSapling(ClientPlayerEntity p) {
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < 36; i++) {
            if (inv.getStack(i).isIn(ItemTags.SAPLINGS)) return i;
        }
        return -1;
    }

    private boolean inventoryFull(ClientPlayerEntity p) {
        PlayerInventory inv = p.getInventory();
        if (inv.getEmptySlot() != -1) return false;
        for (int i = 0; i < 36; i++) {
            ItemStack st = inv.getStack(i);
            if (st.isIn(ItemTags.LOGS) && st.getCount() < st.getMaxCount()) return false;
        }
        return true;
    }
}
