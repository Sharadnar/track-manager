package io.github.sharadnar.trackmanager.config;

/**
 * Thrown when the config file is missing, malformed or invalid.
 *
 * <p>This is a <em>checked</em> exception (it extends {@code Exception}, not
 * {@code RuntimeException}). C# has nothing like it: the compiler forces every
 * caller to either catch it or declare {@code throws ConfigException}.
 */
public class ConfigException extends Exception {

    private static final long serialVersionUID = 1L;

    public ConfigException(String message) {
        super(message);
    }

    public ConfigException(String message, Throwable cause) {
        super(message, cause);
    }
}
