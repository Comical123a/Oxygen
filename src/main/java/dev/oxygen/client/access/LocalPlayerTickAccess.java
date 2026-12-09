package dev.oxygen.client.access;

public interface LocalPlayerTickAccess {
   void sendMovementPacketsWrapper();

   void superTick();

   void resetEvent();

   void oxygen$updateServer(float yaw, float pitch);

   void resetRotations();
}
