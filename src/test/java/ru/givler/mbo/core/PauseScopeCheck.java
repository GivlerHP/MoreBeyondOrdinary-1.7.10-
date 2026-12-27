package ru.givler.mbo.core;

import cpw.mods.fml.relauncher.ReflectionHelper;
import io.netty.channel.Channel;
import io.netty.channel.local.LocalChannel;
import java.util.List;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.NetworkSystem;

public final class PauseScopeCheck {
    private static void verifyLocalLogin() {
        NetworkSystem network = new NetworkSystem(null);
        List<NetworkManager> managers = ReflectionHelper.getPrivateValue(NetworkSystem.class, network,
                "networkManagers", "field_151272_f");
        class LocalLogin extends NetworkManager {
            Channel transport;
            int processed;
            boolean open;
            LocalLogin() { super(false); }
            @Override public Channel channel() { return transport; }
            @Override public boolean isChannelOpen() { return open; }
            @Override public void processReceivedPackets() { processed++; }
        }
        LocalLogin login = new LocalLogin();
        managers.add(login);
        LocalEntryPause.tickConnections(network, managers);
        if (!managers.contains(login) || login.processed != 0) throw new AssertionError("Lost pending login");
        login.transport = new LocalChannel();
        login.open = true;
        LocalEntryPause.tickConnections(network, managers);
        if (login.processed != 1) throw new AssertionError("Login not processed after activation");
        login.open = false;
        LocalEntryPause.tickConnections(network, managers);
        if (!managers.isEmpty()) throw new AssertionError("Closed channel retained");
        System.out.println("PASS local login before activation, after activation and after disconnect");
    }

    public static void verify() throws InterruptedException {
        verifyLocalLogin();
        if (LocalEntryPause.batchSize(0, false) != 8 || LocalEntryPause.batchSize(64, false) != 16
                || LocalEntryPause.batchSize(8, true) != 12 || LocalEntryPause.batchSize(64, true) != 24)
            throw new AssertionError("Local transfer pacing");
        for (int i = 0; i < 2; i++) {
            if (!EntryPopulation.tickingStarted(true) || EntryPopulation.tickingStarted(false))
                throw new AssertionError("Changed scheduler outside entry");
            EntryPopulation.begin();
            try {
                boolean[] seen = new boolean[1];
                Thread worker = new Thread(() -> {
                    seen[0] = EntryPopulation.tickingStarted(true) && !EntryPopulation.tickingStarted(false);
                    EntryPopulation.end(Thread.currentThread());
                });
                worker.start();
                worker.join();
                if (!seen[0] || EntryPopulation.tickingStarted(true) || EntryPopulation.tickingStarted(false))
                    throw new AssertionError("Pause must only affect the loading thread");
            } finally {
                EntryPopulation.end(Thread.currentThread());
            }
        }
        if (!EntryPopulation.tickingStarted(true)) throw new AssertionError("Pause not released");
        System.out.println("PASS repeated entry, scheduler isolation and cleanup");
    }
}
