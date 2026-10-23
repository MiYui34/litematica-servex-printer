package me.aleksilassila.litematica.printer.network.client;

import me.aleksilassila.litematica.printer.Reference;
import me.aleksilassila.litematica.printer.network.PrinterNetworking;
import net.minecraft.client.Minecraft;

/**
 * Decides once per connection whether the server speaks the guarded placement channel.
 *
 * <p>Servers that only run an older printer build (for example the SGU server plugin) never
 * advertise our payload types. In that case the client must keep sending plain
 * {@code ServerboundUseItemOnPacket}s, which is exactly what the original printer does, so a
 * player can use this client on a server that has no copy of this mod.</p>
 */
public final class ServerProtocolProbe {
    private static Object observedConnection;
    private static boolean guardedPlacementSupported;

    private ServerProtocolProbe() {
    }

    public static boolean guardedPlacementSupported() {
        Minecraft client = Minecraft.getInstance();
        Object connection = client.getConnection();
        if (connection != observedConnection) {
            observedConnection = connection;
            guardedPlacementSupported = connection != null && PrinterNetworking.serverSupportsAcks();
            if (connection == null) {
                return false;
            }
            if (guardedPlacementSupported) {
                Reference.LOGGER.info("[print] server accepts guarded placement; clicks are sequenced and verified server side");
            } else {
                Reference.LOGGER.info("[print] server has no printer channels; using vanilla placement packets (SGU compatible)");
            }
        }
        return guardedPlacementSupported && connection != null;
    }
}
