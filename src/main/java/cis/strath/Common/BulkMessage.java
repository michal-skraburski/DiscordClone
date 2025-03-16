package cis.strath.Common;

import java.io.Serializable;
import java.util.List;

import cis.strath.Interface.IMessage;

public record BulkMessage(List<IMessage> messages) implements Serializable, IMessage {

}
