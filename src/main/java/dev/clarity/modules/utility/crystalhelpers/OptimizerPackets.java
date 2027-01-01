package dev.clarity.modules.utility.crystalhelpers;

import java.nio.charset.StandardCharsets;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

public final class OptimizerPackets {
    private static final String NAMESPACE = "marlowcrystal";

    private OptimizerPackets() {}

    static Identifier mkId(String string) {
        return Identifier.fromNamespaceAndPath("marlowcrystal", string);
    }

    public record Challenge(int id) implements CustomPacketPayload {
        public static final Type<Challenge> /* @NotNull */ TYPE = new Type<>(OptimizerPackets.mkId("challenge"));
        public static final StreamCodec<FriendlyByteBuf, Challenge> /* @NotNull @NotNull */ STREAM_CODEC =
                new StreamCodec<FriendlyByteBuf, Challenge>() {
                    public void encode(
                            FriendlyByteBuf friendlyByteBuf, OptimizerPackets.Challenge challenge) {
                        friendlyByteBuf.writeInt(challenge.id());
                    }

                    @NotNull
                    public OptimizerPackets.Challenge decode(FriendlyByteBuf friendlyByteBuf) {
                        return new OptimizerPackets.Challenge(friendlyByteBuf.readInt());
                    }
                };

        @NotNull
        public Type /* @NotNull */ type() {
            return TYPE;
        }

    }

    public record ChallengeResponse(int id) implements CustomPacketPayload {
        public static final Type<ChallengeResponse> /* @NotNull */ TYPE = new Type<>(OptimizerPackets.mkId("challenge_response"));
        public static final StreamCodec<FriendlyByteBuf, ChallengeResponse> /* @NotNull @NotNull */ STREAM_CODEC =
                new StreamCodec<FriendlyByteBuf, ChallengeResponse>() {
                    public void encode(
                            FriendlyByteBuf friendlyByteBuf,
                            OptimizerPackets.ChallengeResponse challengeResponse) {
                        friendlyByteBuf.writeInt(challengeResponse.id());
                    }

                    @NotNull
                    public OptimizerPackets.ChallengeResponse decode(
                            FriendlyByteBuf friendlyByteBuf) {
                        return new OptimizerPackets.ChallengeResponse(friendlyByteBuf.readInt());
                    }
                };

        @NotNull
        public Type /* @NotNull */ type() {
            return TYPE;
        }

    }

    public static final class OptOut implements CustomPacketPayload {
        public static final Type<OptOut> /* @NotNull */ TYPE = new Type<>(OptimizerPackets.mkId("opt_out"));
        public static final OptimizerPackets.OptOut INSTANCE = new OptimizerPackets.OptOut();
        public static final StreamCodec<FriendlyByteBuf, OptOut> /* @NotNull @NotNull */ STREAM_CODEC =
                new StreamCodec<FriendlyByteBuf, OptOut>() {
                    public void encode(
                            FriendlyByteBuf friendlyByteBuf, OptimizerPackets.OptOut optOut) {}

                    @NotNull
                    public OptimizerPackets.OptOut decode(FriendlyByteBuf friendlyByteBuf) {
                        return OptimizerPackets.OptOut.INSTANCE;
                    }
                };

        private OptOut() {}

        @NotNull
        public Type /* @NotNull */ type() {
            return TYPE;
        }

    }

    public static final class OptOutAck implements CustomPacketPayload {
        public static final Type<OptOutAck> /* @NotNull */ TYPE = new Type<>(OptimizerPackets.mkId("opt_out_ack"));
        public static final OptimizerPackets.OptOutAck INSTANCE = new OptimizerPackets.OptOutAck();
        public static final StreamCodec<FriendlyByteBuf, OptOutAck> /* @NotNull @NotNull */ STREAM_CODEC =
                new StreamCodec<FriendlyByteBuf, OptOutAck>() {
                    public void encode(
                            FriendlyByteBuf friendlyByteBuf,
                            OptimizerPackets.OptOutAck optOutAck) {}

                    @NotNull
                    public OptimizerPackets.OptOutAck decode(FriendlyByteBuf friendlyByteBuf) {
                        return OptimizerPackets.OptOutAck.INSTANCE;
                    }
                };

        private OptOutAck() {}

        @NotNull
        public Type /* @NotNull */ type() {
            return TYPE;
        }

    }

    public record Version(int major, int minor, int patch, boolean snapshot)
            implements CustomPacketPayload {
        public static final Type<Version> TYPE = new Type<>(OptimizerPackets.mkId("version"));
        public static final StreamCodec<FriendlyByteBuf, Version> STREAM_CODEC =
                new StreamCodec<FriendlyByteBuf, Version>() {
                    public void encode(
                            FriendlyByteBuf friendlyByteBuf, OptimizerPackets.Version version) {
                        friendlyByteBuf.writeVarInt(version.major());
                        friendlyByteBuf.writeVarInt(version.minor());
                        friendlyByteBuf.writeVarInt(version.patch());
                        friendlyByteBuf.writeBoolean(version.snapshot());
                    }

                    public OptimizerPackets.Version decode(FriendlyByteBuf friendlyByteBuf) {
                        return new OptimizerPackets.Version(
                                friendlyByteBuf.readVarInt(),
                                friendlyByteBuf.readVarInt(),
                                friendlyByteBuf.readVarInt(),
                                friendlyByteBuf.readBoolean());
                    }
                };

        @NotNull
        public Type type() {
            return TYPE;
        }

    }
}
