package dev.oxygen.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import org.junit.jupiter.api.Test;

class IrisShaderBridgeTest {
   private static final Object FALLBACK = new Object();

   static String staticAnswer() {
      return "static answer";
   }

   static String failing() {
      throw new IllegalStateException("boom");
   }

   private static MethodHandle staticHandle(String name) throws ReflectiveOperationException {
      return MethodHandles.lookup().findStatic(IrisShaderBridgeTest.class, name, MethodType.methodType(String.class));
   }

   // --- Without Iris on the classpath ---------------------------------------------------------

   @Test
   void withoutIrisNoShaderPackIsReportedAsPresent() {
      assertFalse(IrisShaderBridge.isShaderPackPresent());
   }

   @Test
   void withoutIrisTheHandRendererIsNeitherAvailableNorActive() {
      assertFalse(IrisShaderBridge.isHandRendererAvailable());
      assertFalse(IrisShaderBridge.isHandRendererActive());
   }

   @Test
   void theAnswersAreStableAcrossCalls() {
      for (int index = 0; index < 3; index++) {
         assertFalse(IrisShaderBridge.isShaderPackPresent());
         assertFalse(IrisShaderBridge.isHandRendererActive());
      }
   }

   // --- invokeOrDefault -----------------------------------------------------------------------

   @Test
   void aStaticHandleIsInvokedWithoutAReceiver() throws Exception {
      assertEquals("static answer", IrisShaderBridge.invokeOrDefault(staticHandle("staticAnswer"), null, FALLBACK));
   }

   @Test
   void anInstanceHandleIsInvokedOnTheReceiver() throws Exception {
      MethodHandle length = MethodHandles.lookup().findVirtual(String.class, "length", MethodType.methodType(int.class));
      assertEquals(5, IrisShaderBridge.invokeOrDefault(length, "hello", FALLBACK));
   }

   @Test
   void aThrowingHandleYieldsTheFallback() throws Exception {
      assertSame(FALLBACK, IrisShaderBridge.invokeOrDefault(staticHandle("failing"), null, FALLBACK));
   }

   @Test
   void aHandleWithTheWrongShapeYieldsTheFallback() throws Exception {
      // A receiver is passed to a handle that takes no arguments.
      assertSame(FALLBACK, IrisShaderBridge.invokeOrDefault(staticHandle("staticAnswer"), "unexpected", FALLBACK));
   }

   @Test
   void aNullFallbackIsReturnedAsIs() throws Exception {
      assertEquals(null, IrisShaderBridge.invokeOrDefault(staticHandle("failing"), null, null));
   }
}
