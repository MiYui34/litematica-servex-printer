package me.aleksilassila.litematica.printer.handler;

import com.google.common.collect.ImmutableList;
import me.aleksilassila.litematica.printer.config.Configs;
import me.aleksilassila.litematica.printer.core.runtime.RuntimeComponent;
import me.aleksilassila.litematica.printer.core.runtime.RuntimeEvent;
import me.aleksilassila.litematica.printer.handler.handlers.GuiHandler;
import me.aleksilassila.litematica.printer.core.action.ResourceLease;
import net.minecraft.client.Minecraft;
import me.aleksilassila.litematica.printer.runtime.PrinterRuntime;


final class TickScheduler implements RuntimeComponent {
    private final ImmutableList<FeatureModuleBase> modules;
    private final PrinterRuntime runtime;
    private int packetTick;
    private String lastPauseReason;
    private boolean runtimeActive;
    private int roundRobinOffset;

    TickScheduler(ImmutableList<FeatureModuleBase> modules, PrinterRuntime runtime) {
        this.modules = modules;
        this.runtime = runtime;
    }

    void tick() {
        Minecraft mc = this.runtime.client();
        this.runtime.inventoryAvailability().tick(mc.player);
        this.runtime.hudStats().tick();
        this.runtime.missingMaterials().tick(
                mc.player,
                mc.level != null ? mc.level.getGameTime() : 0L
        );
        if (!Configs.Core.WORK_SWITCH.getBooleanValue()) {
            if (this.runtimeActive) {
                this.runtime.reset("work_switch_disabled");
            }
            this.runtimeActive = false;
            this.runtime.hudStats().resetAll();
            this.lastPauseReason = null;
            return;
        }
        this.runtimeActive = true;

        boolean lagPaused = this.pauseForLagCheck();
        boolean inventoryBusy = !lagPaused && this.pauseForInventoryState("shared_precheck");
        // Keep the number of unconfirmed placements small. Each click is a client-side prediction;
        // firing a hundred of them per tick desynchronises the prediction windows, which shows up as
        // ghost blocks (the server keeps "air" where the client already drew a block) and as extra
        // clicks on faces the server no longer sees.
        boolean placementBacklog = !lagPaused && !inventoryBusy && this.pauseForPendingPlacements();
        if (!lagPaused && !inventoryBusy) {
            this.advancePendingLookQueue(mc);
        }
        TickContext context = TickContext.capture();
        if (!inventoryBusy && !lagPaused && !placementBacklog) {
            this.resume();
        }
        for (FeatureModuleBase handler : this.modules) {
            if (handler instanceof GuiHandler) {
                handler.tick(context);
            }
        }
        if (lagPaused || inventoryBusy || placementBacklog) {
            return;
        }
        int actionableCount = Math.max(0, this.modules.size() - 1);
        if (actionableCount == 0) {
            return;
        }
        int startIndex = this.roundRobinOffset % actionableCount;
        this.roundRobinOffset = (this.roundRobinOffset + 1) % actionableCount;
        for (int offset = 0; offset < actionableCount; offset++) {
            FeatureModuleBase handler = this.modules.get(1 + (startIndex + offset) % actionableCount);
            if (this.pauseForHandlerPrecheck(handler)) {
                return;
            }
            handler.tick(context);
        }
    }

    int getPacketTick() {
        return this.packetTick;
    }

    void setPacketTick(int packetTick) {
        this.packetTick = packetTick;
    }

    void recordInboundPacket() {
        this.packetTick = 0;
    }

    void resetRuntime() {
        this.packetTick = 0;
        this.lastPauseReason = null;
        this.runtimeActive = false;
        this.roundRobinOffset = 0;
    }

    @Override
    public void onEpochChanged(RuntimeEvent.EpochChanged event) {
        this.resetRuntime();
    }

    String getLastPauseReason() {
        return this.lastPauseReason;
    }

    private void pause(String reason) {
        this.lastPauseReason = reason;
    }

    private void resume() {
        this.lastPauseReason = null;
    }

    private boolean pauseForInventoryState(String reasonPrefix) {
        boolean inventoryLease = this.runtime.actionBroker().isResourceHeld(ResourceLease.INVENTORY);
        boolean containerLease = this.runtime.actionBroker().isResourceHeld(ResourceLease.CONTAINER);
        boolean inventorySwitchPending = this.runtime.inventorySwitchGuard().isWaiting();
        var player = Minecraft.getInstance().player;
        boolean carrying = player != null && !player.containerMenu.getCarried().isEmpty();
        // Opening a shulker box (or any container) changes what a main-hand click would place: the
        // hand still holds the box, the cursor is inside a menu and the server is mid-sync. The
        // original printer stops all placement work for exactly as long as a container is open;
        // without this pause the printer keeps clicking and places the wrong block.
        boolean containerSession = this.runtime.quickShulkerAdapter().shouldPause()
                || this.runtime.quickShulkerAdapter().isOpenHandler();
        boolean containerMenuOpen = player != null && player.containerMenu != player.inventoryMenu;
        if (shouldPauseActions(inventoryLease || inventorySwitchPending || carrying
                || containerSession || containerMenuOpen, containerLease)) {
            this.pause(reasonPrefix + " inventoryLease=" + inventoryLease
                    + " containerLease=" + containerLease
                    + " inventorySwitchPending=" + inventorySwitchPending
                    + " containerSession=" + containerSession
                    + " containerMenuOpen=" + containerMenuOpen);
            return true;
        }
        return false;
    }

    static boolean shouldPauseActions(boolean inventoryBusy, boolean containerLease) {
        return inventoryBusy || containerLease;
    }

    private void advancePendingLookQueue(Minecraft mc) {
        if (!this.runtime.actionBroker().isWaitingForLook()) {
            return;
        }
        this.pause("send_queue_wait_modify_look");
        this.runtime.actionBroker().sendQueue(mc.player);
    }

    private boolean pauseForPendingPlacements() {
        int limit = pendingPlacementLimit();
        int pending = this.runtime.hudStats().pendingPrintPlacementCount();
        if (pending < limit) {
            return false;
        }
        this.pause("pending_placements pending=" + pending + " limit=" + limit);
        return true;
    }

    static int pendingPlacementLimit() {
        int configured = Configs.Placement.PLACE_BLOCKS_PER_TICK.getIntegerValue();
        if (configured <= 0) {
            return 10;
        }
        return Math.min(32, Math.max(2, configured * 2));
    }

    private boolean pauseForLagCheck() {
        if (!Configs.Core.LAG_CHECK.getBooleanValue()) {
            return false;
        }
        if (this.packetTick > Configs.Core.LAG_CHECK_MAX.getIntegerValue()) {
            this.pause("lag_check packetTick=" + this.packetTick + " max=" + Configs.Core.LAG_CHECK_MAX.getIntegerValue());
            return true;
        }
        this.packetTick++;
        return false;
    }

    private boolean pauseForHandlerPrecheck(FeatureModuleBase handler) {
        if (this.runtime.actionBroker().isResourceHeldByOther(ResourceLease.LOOK, handler.getId())) {
            this.pause("action_wait_modify_look handler=" + handler.getId());
        }
        return false;
    }


}
