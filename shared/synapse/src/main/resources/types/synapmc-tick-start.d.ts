declare namespace Events {
    interface TickStart extends BaseEvent {
        joinable(): true;
    }
}

interface Events {
    TickStart: Events.TickStart;
}

declare namespace Packages.com.synapmc.event {
    interface EventTickStart extends Events.TickStart {}
}
