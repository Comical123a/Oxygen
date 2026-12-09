package dev.oxygen.client.config;

import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

public final class ClientDataDirectory {
    private ClientDataDirectory() {
    }

    public static Path resolve(Path destination) {
        if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS) && !Files.isDirectory(destination)) {
            throw new IllegalStateException("Oxygen data path is not a directory: " + destination);
        }
        return destination;
    }
}
