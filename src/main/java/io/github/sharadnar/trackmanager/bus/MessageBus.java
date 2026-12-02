package io.github.sharadnar.trackmanager.bus;

import java.util.function.Consumer;

/**
 * Publish/subscribe channel for one message type.
 *
 * <p>Publishers and subscribers do not know about each other, which is how
 * the parts of a larger system stay decoupled. {@code Consumer<T>} is Java's
 * equivalent of C#'s {@code Action<T>}.
 *
 * @param <T> the message type
 */
public interface MessageBus<T> extends AutoCloseable {

    /** Registers a handler that receives every message published after this call. */
    void subscribe(Consumer<? super T> handler);

    /** Sends a message to all current subscribers. Must not block the caller on slow handlers. */
    void publish(T message);

    /** Stops delivery. {@code AutoCloseable} lets callers use try-with-resources (C#'s {@code using}). */
    @Override
    void close();
}
