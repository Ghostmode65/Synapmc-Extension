package com.synapmc.event;

import @CORE_PACKAGE@.core.Core;
import @CORE_PACKAGE@.core.event.BaseEvent;
import @CORE_PACKAGE@.core.event.Event;

@Event(value = "TickStart"@EVENT_JOINABLE@)
public final class EventTickStart extends BaseEvent {
    public EventTickStart(Core<?, ?> core) { @EVENT_SUPER@ }
    @Override public boolean joinable() { return true; }
    @Override public String toString() { return "TickStart:{}"; }
}
