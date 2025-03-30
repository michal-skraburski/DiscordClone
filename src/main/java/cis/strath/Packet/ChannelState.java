package cis.strath.Packet;

import cis.strath.Common.ChannelMessage;

// I'm not very good at naming things, am I?
public record ChannelState(String channelId, ChannelMessage.Type type) {
}
