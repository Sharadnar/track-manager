package io.github.sharadnar.trackmanager.bus;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A {@link MessageBus} that delivers messages on one background thread.
 *
 * <p>One delivery thread keeps messages in publish order and means
 * subscribers never run concurrently with each other. Publishing only queues
 * the message, so publishers are never held up by a slow subscriber.
 */
public final class InMemoryMessageBus<T> implements MessageBus<T> {

    private static final Logger LOG = Logger.getLogger(InMemoryMessageBus.class.getName());

    // Safe to iterate while another thread subscribes. Good for lists that are read far more than written.
    private final List<Consumer<? super T>> subscribers = new CopyOnWriteArrayList<>();
    private final ExecutorService delivery;

    public InMemoryMessageBus(String name) {
        this.delivery = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "bus-" + name);
            thread.setDaemon(true);
            return thread;
        });
    }

    @Override
    public void subscribe(Consumer<? super T> handler) {
        subscribers.add(handler);
    }

    @Override
    public void publish(T message) {
        try {
            delivery.execute(() -> deliver(message));
        } catch (RejectedExecutionException e) {
            throw new IllegalStateException("bus is closed", e);
        }
    }

    private void deliver(T message) {
        for (Consumer<? super T> subscriber : subscribers) {
            try {
                subscriber.accept(message);
            } catch (RuntimeException e) {
                // One bad subscriber must not stop delivery to the others.
                LOG.log(Level.WARNING, "subscriber failed on " + message, e);
            }
        }
    }

    @Override
    public void close() {
        delivery.shutdown();
        try {
            if (!delivery.awaitTermination(2, TimeUnit.SECONDS)) {
                delivery.shutdownNow();
            }
        } catch (InterruptedException e) {
            delivery.shutdownNow();
            Thread.currentThread().interrupt(); // keep the interrupt visible to our caller
        }
    }
}
