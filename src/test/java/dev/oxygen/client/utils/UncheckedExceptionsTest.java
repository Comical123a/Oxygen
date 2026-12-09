package dev.oxygen.client.utils;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Test;

class UncheckedExceptionsTest {
   @Test
   void aCheckedExceptionIsThrownUnwrapped() {
      IOException original = new IOException("disk on fire");
      IOException thrown = assertThrows(IOException.class, () -> {
         throw UncheckedExceptions.rethrow(original);
      });
      assertSame(original, thrown);
   }

   @Test
   void differentCheckedTypesKeepTheirIdentity() {
      TimeoutException original = new TimeoutException("too slow");
      Throwable thrown = assertThrows(TimeoutException.class, () -> {
         throw UncheckedExceptions.rethrow(original);
      });
      assertSame(original, thrown);
   }

   @Test
   void runtimeExceptionsPassThroughUnchanged() {
      IllegalStateException original = new IllegalStateException("bad state");
      IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> {
         throw UncheckedExceptions.rethrow(original);
      });
      assertSame(original, thrown);
   }

   @Test
   void errorsPassThroughUnchanged() {
      AssertionError original = new AssertionError("nope");
      AssertionError thrown = assertThrows(AssertionError.class, () -> {
         throw UncheckedExceptions.rethrow(original);
      });
      assertSame(original, thrown);
   }

   @Test
   void itLetsCheckedExceptionsEscapeAFunctionalInterfaceThatDeclaresNone() {
      IOException original = new IOException("from a lambda");
      Runnable runnable = () -> {
         try {
            throw original;
         } catch (IOException failure) {
            throw UncheckedExceptions.rethrow(failure);
         }
      };
      assertSame(original, assertThrows(IOException.class, runnable::run));
   }

   @Test
   void theStackTraceIsPreserved() {
      IOException original = new IOException("trace me");
      StackTraceElement[] before = original.getStackTrace();
      IOException thrown = assertThrows(IOException.class, () -> {
         throw UncheckedExceptions.rethrow(original);
      });
      org.junit.jupiter.api.Assertions.assertArrayEquals(before, thrown.getStackTrace());
   }
}
