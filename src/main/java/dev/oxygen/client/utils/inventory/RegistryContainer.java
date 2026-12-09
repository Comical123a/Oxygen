package dev.oxygen.client.utils.inventory;

import java.util.Collection;

public interface RegistryContainer {
   boolean register(Object entry);

   boolean unregister(Object entry);

   Collection getRegistry();
}
