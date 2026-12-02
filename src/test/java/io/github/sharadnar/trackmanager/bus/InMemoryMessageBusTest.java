package io.github.sharadnar.trackmanager.bus;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryMessageBusTest {

    @Test
    void deliversInPublishOrderToEverySubscriber() throws InterruptedException {
        List<Integer> first = new CopyOnWriteArrayList<>();
        List<Integer> second = new CopyOnWriteArrayList<>();
        CountDownLatch done = new CountDownLatch(2 * 100);

        try (MessageBus<Integer> bus = new InMemoryMessageBus<>("test")) {
            bus.subscribe(n -> { first.add(n); done.countDown(); });
            bus.subscribe(n -> { second.add(n); done.countDown(); });
            for (int i = 0; i < 100; i++) {
                bus.publish(i);
            }
            // Delivery is asynchronous, so wait for it instead of sleeping a guessed amount.
            assertTrue(done.await(2, TimeUnit.SECONDS), "messages were not delivered in time");
        }

        assertEquals(100, first.size());
        assertEquals(first, second);
        for (int i = 0; i < 100; i++) {
            assertEquals(i, first.get(i));
        }
    }

    @Test
    void failingSubscriberDoesNotBlockOthers() throws InterruptedException {
        CountDownLatch received = new CountDownLatch(1);
        try (MessageBus<String> bus = new InMemoryMessageBus<>("test")) {
            bus.subscribe(s -> { throw new IllegalStateException("boom (expected in this test)"); });
            bus.subscribe(s -> received.countDown());
            bus.publish("hello");
            assertTrue(received.await(2, TimeUnit.SECONDS));
        }
    }

    @Test
    void publishAfterCloseFails() {
        MessageBus<String> bus = new InMemoryMessageBus<>("test");
        bus.close();
        assertThrows(IllegalStateException.class, () -> bus.publish("late"));
    }
}
