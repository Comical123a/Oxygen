package dev.oxygen.client.utils.math;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MathConstantsTest {
   @Test
   void angleConstantsAreInDegrees() {
      assertEquals(45, MathConstants.FORTY_FIVE_DEGREES);
      assertEquals(90, MathConstants.NINETY_DEGREES);
      assertEquals(360, MathConstants.FULL_TURN_DEGREES);
      assertEquals(2 * MathConstants.NINETY_DEGREES, MathConstants.FULL_TURN_DEGREES / 2);
   }

   @Test
   void fractionsAreWhatTheirNamesSay() {
      assertEquals(0.5, MathConstants.ONE_HALF, 0.0);
      assertEquals(0.5, MathConstants.HALF, 0.0);
      assertEquals(0.25, MathConstants.ONE_QUARTER, 0.0);
   }

   @Test
   void piIsMathPi() {
      assertEquals(Math.PI, MathConstants.PI, 0.0);
   }

   @Test
   void radiansPerDegreeMatchesTheJdkConversion() {
      assertEquals((float)Math.toRadians(1.0), MathConstants.RADIANS_PER_DEGREE, 1.0E-7F);
      assertEquals((float)Math.toRadians(180.0), 180.0F * MathConstants.RADIANS_PER_DEGREE, 1.0E-5F);
   }

   @Test
   void degreesPerRadianMatchesTheJdkConversion() {
      assertEquals((float)Math.toDegrees(1.0), MathConstants.DEGREES_PER_RADIAN, 1.0E-4F);
      assertEquals(180.0F, (float)Math.PI * MathConstants.DEGREES_PER_RADIAN, 1.0E-3F);
   }

   @Test
   void theTwoConversionFactorsAreInverses() {
      assertEquals(1.0F, MathConstants.RADIANS_PER_DEGREE * MathConstants.DEGREES_PER_RADIAN, 1.0E-6F);
   }

   @Test
   void aFullTurnIsTwoPiRadians() {
      assertEquals(2 * Math.PI, MathConstants.FULL_TURN_DEGREES * MathConstants.RADIANS_PER_DEGREE, 1.0E-5);
   }
}
