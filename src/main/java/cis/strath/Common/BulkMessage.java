package cis.strath.Common;

import java.io.Serializable;
import java.util.List;

import cis.strath.Interface.ISpecialObject;

public record BulkMessage(List<Message> messages) implements Serializable, ISpecialObject {

}
