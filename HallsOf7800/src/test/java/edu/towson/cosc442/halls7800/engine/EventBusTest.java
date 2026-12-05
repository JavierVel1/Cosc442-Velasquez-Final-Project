package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.world.Position;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EventBusTest {

    @Test
    void publishesToSubscribersAndSupportsUnsubscription() {
        EventBus bus = new EventBus();
        List<GameEvent> received = new ArrayList<>();
        GameEventListener listener = received::add;
        GameEvent event = new GameEvent(GameEvent.Type.TURN_ENDED, null, new Position(1, 2), 3);
        bus.subscribe(listener);

        bus.publish(event);

        assertEquals(List.of(event), received);
        assertEquals(1, bus.listenerCount());
        assertTrue(bus.unsubscribe(listener));
        assertFalse(bus.unsubscribe(listener));
        assertEquals(0, bus.listenerCount());
    }

    @Test
    void changesToSubscriptionsDuringPublishTakeEffectOnTheNextEvent() {
        EventBus bus = new EventBus();
        List<String> received = new ArrayList<>();
        GameEventListener added = event -> received.add("added");
        GameEventListener[] firstHolder = new GameEventListener[1];
        GameEventListener first = event -> {
            received.add("first");
            bus.unsubscribe(firstHolder[0]);
            bus.subscribe(added);
        };
        firstHolder[0] = first;
        bus.subscribe(first);
        GameEvent event = new GameEvent(GameEvent.Type.MESSAGE, "hello", null, 0);

        bus.publish(event);
        assertEquals(List.of("first"), received);
        bus.publish(event);

        assertEquals(List.of("first", "added"), received);
    }
}
