package io.github.realyusufismail.yusufcoretest;

import io.github.realyusufismail.yusufcore.network.ClientPackets;
import io.github.realyusufismail.yusufcore.network.Packets;
import io.github.realyusufismail.yusufcore.player.ClientPlayerData;
import io.github.realyusufismail.yusufcore.player.ForgetPlayerPayload;
import io.github.realyusufismail.yusufcore.player.PlayerDataType;
import io.github.realyusufismail.yusufcore.player.SyncDataPayload;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/** Sync checks every loader runs. The sending is done by the loader's real end of tick. */
public final class SyncChecks {
    private SyncChecks() {
    }

    public static void onlyChangesAreSent(GameTestHelper helper, TestClient client) {
        MockPlayer mock = MockPlayer.join(helper, client);
        YusufCoreTest.MANA.set(mock.player, 2);
        YusufCoreTest.OTHER_COINS.set(mock.player, 100);
        YusufCoreTest.NOTES.set(mock.player, Map.of("secret", 1));
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    expectSelf(helper, mock, "after joining", 0, 2);
                    mock.forgetPackets();
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(mine(mock).isEmpty(), "unchanged data was sent again");
                    YusufCoreTest.COINS.set(mock.player, 4);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    expectValues(helper, mine(mock), YusufCoreTest.COINS, "after a change", 4);
                    helper.assertTrue(mine(mock).size() == 1, "one change sent " + mine(mock).size() + " values");
                    mock.forgetPackets();
                    YusufCoreTest.COINS.set(mock.player, 4);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(mine(mock).isEmpty(), "setting the same value sent it again");
                    mock.respawn(false);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    expectSelf(helper, mock, "after respawning", 4, 0);
                    mock.forgetPackets();
                    PlayerDataChecks.moveTo(mock.player,
                            helper.getLevel().getServer().getLevel(Level.NETHER));
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    expectSelf(helper, mock, "after changing dimension", 4, 0);
                    mock.leave();
                })
                .thenSucceed();
    }

    public static void othersGetOnlyWhatIsForEveryone(GameTestHelper helper, TestClient client) {
        MockPlayer subject = MockPlayer.join(helper, client);
        MockPlayer watcher = MockPlayer.join(helper, client);
        MockPlayer vanilla = MockPlayer.joinWithoutMods(helper, client);
        Vec3 here = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
        Vec3 farAway = here.add(400, 0, 0);
        List<MockPlayer> all = List.of(subject, watcher, vanilla);
        all.forEach(mock -> place(mock.player, here));
        UUID uuid = subject.player.getUUID();
        YusufCoreTest.COINS.set(subject.player, 10);
        YusufCoreTest.MANA.set(subject.player, 20);
        YusufCoreTest.Pong pong = new YusufCoreTest.Pong("about " + uuid);

        helper.startSequence()
                .thenWaitUntil(() -> expectTracking(helper, subject, all, watcher, true))
                .thenIdle(3)
                .thenExecute(() -> {
                    expectValues(helper, about(watcher, uuid), YusufCoreTest.COINS, "when tracking", 10);
                    expectValues(helper, about(watcher, uuid), YusufCoreTest.MANA, "owner only data", new int[0]);
                    watcher.forgetPackets();
                    subject.forgetPackets();
                    YusufCoreTest.COINS.set(subject.player, 11);
                    YusufCoreTest.MANA.set(subject.player, 21);
                    Packets.sendToTracking(subject.player, pong);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    expectValues(helper, about(watcher, uuid), YusufCoreTest.COINS, "a watched change", 11);
                    helper.assertTrue(about(watcher, uuid).size() == 1, "the watcher got owner only data");
                    expectValues(helper, about(subject, uuid), YusufCoreTest.MANA, "the owner's change", 21);
                    helper.assertTrue(watcher.received(YusufCoreTest.Pong.class).equals(List.of(pong))
                                    && subject.received(YusufCoreTest.Pong.class).equals(List.of(pong)),
                            "sendToTracking should reach the player and the watcher once each");
                    helper.assertTrue(vanilla.received().isEmpty(), "a vanilla client was sent "
                            + vanilla.received());
                    watcher.forgetPackets();
                    place(watcher.player, farAway);
                })
                .thenWaitUntil(() -> expectTracking(helper, subject, all, watcher, false))
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(about(watcher, uuid).isEmpty(), "sent to a client that cannot see them");
                    place(watcher.player, here);
                })
                .thenWaitUntil(() -> expectTracking(helper, subject, all, watcher, true))
                .thenIdle(3)
                .thenExecute(() -> {
                    // Unchanged, but everything is sent again to a client that starts tracking.
                    expectValues(helper, about(watcher, uuid), YusufCoreTest.COINS, "on tracking again", 11);
                    watcher.forgetPackets();
                    subject.leave();
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    List<ForgetPlayerPayload> forgotten = watcher.received(ForgetPlayerPayload.class).stream()
                            .filter(payload -> payload.player().equals(uuid))
                            .toList();
                    helper.assertTrue(forgotten.size() == 1, "the leaver was forgotten " + forgotten.size()
                            + " times");
                    helper.assertTrue(vanilla.received().isEmpty() && vanilla.isStillConnected(),
                            "a vanilla client was sent something or dropped");
                    watcher.leave();
                    vanilla.leave();
                })
                .thenSucceed();
    }

    /** Forge refuses a packet over 1 MiB, so the player would be dropped on every join. */
    public static void aValueTooBigToSendIsSkipped(GameTestHelper helper, TestClient client) {
        MockPlayer mock = MockPlayer.join(helper, client);
        // The largest that fits: reading it goes through the loader's codec and its limit.
        int fits = 999_990;
        YusufCoreTest.BLOB.set(mock.player, fits);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    expectBlobs(helper, mock, "a value that fits", 1);
                    mock.forgetPackets();
                    YusufCoreTest.BLOB.set(mock.player, 1_000_000);
                    YusufCoreTest.COINS.set(mock.player, 2);
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    expectBlobs(helper, mock, "a value that is too big", 0);
                    expectValues(helper, mine(mock), YusufCoreTest.COINS, "beside a big value", 2);
                    helper.assertTrue(mock.isStillConnected(), "the player was dropped");
                    mock.leave();
                })
                .thenSucceed();
    }

    private static void expectBlobs(GameTestHelper helper, MockPlayer mock, String what, int count) {
        long sent = mine(mock).stream()
                .filter(payload -> payload.data().equals(YusufCoreTest.BLOB.id()))
                .count();
        helper.assertTrue(sent == count, what + " was sent " + sent + " times");
    }

    /**
     * What the server sends is what the client store reads back. No real client is involved, so nothing
     * here shows that the loaders clear the store on joining or leaving.
     */
    public static void theClientStoreReadsAndForgets(GameTestHelper helper, TestClient client) {
        MockPlayer mock = MockPlayer.join(helper, client);
        UUID uuid = mock.player.getUUID();
        YusufCoreTest.COINS.set(mock.player, 7);
        YusufCoreTest.SPELLS.set(mock.player, List.of(PlayerDataChecks.sharpness(helper)));
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    RegistryAccess registries = mock.player.registryAccess();
                    mine(mock).forEach(ClientPackets::receive);
                    helper.assertTrue(ClientPlayerData.get(uuid, YusufCoreTest.COINS, registries) == 7,
                            "the client did not keep the coins");
                    helper.assertTrue(ClientPlayerData.get(uuid, YusufCoreTest.SPELLS, registries)
                                    .equals(List.of(PlayerDataChecks.sharpness(helper))),
                            "the client did not keep the spells");
                    ClientPackets.receive(new SyncDataPayload(uuid,
                            ResourceLocation.fromNamespaceAndPath("nobody", "data"), new byte[] {1}));
                    helper.assertTrue(ClientPlayerData.get(uuid, YusufCoreTest.OTHER_COINS, registries) == 0,
                            "data that is not sent should read as the default");
                    ClientPackets.receive(new ForgetPlayerPayload(uuid));
                    helper.assertTrue(ClientPlayerData.get(uuid, YusufCoreTest.COINS, registries) == 0,
                            "the client did not forget the player");
                    mine(mock).forEach(ClientPackets::receive);
                    ClientPlayerData.clear();
                    helper.assertTrue(ClientPlayerData.get(uuid, YusufCoreTest.COINS, registries) == 0,
                            "clearing the client store left data behind");
                    mock.leave();
                })
                .thenSucceed();
    }

    private static void place(ServerPlayer player, Vec3 position) {
        player.teleportTo(position.x, position.y, position.z);
        player.serverLevel().getChunkSource().move(player);
    }

    private static void expectTracking(GameTestHelper helper, MockPlayer subject, List<MockPlayer> all,
            MockPlayer watcher, boolean tracking) {
        // A real client confirms the chunks it got, and the server waits for that before sending more.
        all.forEach(mock -> {
            mock.player.connection.chunkSender.onChunkBatchReceivedByClient(64);
            mock.player.serverLevel().getChunkSource().move(mock.player);
        });
        helper.assertTrue(Packets.trackers(subject.player).contains(watcher.player) == tracking,
                "waiting for tracking to be " + tracking);
    }

    private static List<SyncDataPayload> mine(MockPlayer mock) {
        return about(mock, mock.player.getUUID());
    }

    private static List<SyncDataPayload> about(MockPlayer mock, UUID subject) {
        return mock.received(SyncDataPayload.class).stream()
                .filter(payload -> payload.player().equals(subject))
                .toList();
    }

    /** Each synced value once: coins and mana as given, and the spells. Nothing else. */
    private static void expectSelf(GameTestHelper helper, MockPlayer mock, String when, int coins, int mana) {
        expectValues(helper, mine(mock), YusufCoreTest.COINS, when, coins);
        expectValues(helper, mine(mock), YusufCoreTest.MANA, when, mana);
        List<ResourceLocation> ids = mine(mock).stream().map(SyncDataPayload::data).sorted().toList();
        List<ResourceLocation> expected = Stream.of(YusufCoreTest.COINS, YusufCoreTest.MANA,
                YusufCoreTest.SPELLS, YusufCoreTest.BLOB).map(PlayerDataType::id).sorted().toList();
        helper.assertTrue(ids.equals(expected), when + " the server sent " + ids);
    }

    private static void expectValues(GameTestHelper helper, List<SyncDataPayload> payloads,
            PlayerDataType<Integer> type, String when, int... values) {
        List<Integer> sent = payloads.stream()
                .filter(payload -> payload.data().equals(type.id()))
                .map(payload -> new FriendlyByteBuf(Unpooled.wrappedBuffer(payload.value())).readVarInt())
                .toList();
        List<Integer> expected = Arrays.stream(values).boxed().toList();
        helper.assertTrue(sent.equals(expected), when + ", " + type.id() + " was sent as " + sent
                + " instead of " + expected);
    }
}
