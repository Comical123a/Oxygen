package dev.oxygen.client.modules.render;

import dev.oxygen.client.events.EventHandler;
import dev.oxygen.client.events.ScreenChangeEvent;
import dev.oxygen.client.modules.Module;
import dev.oxygen.client.modules.ModuleCategory;
import dev.oxygen.client.render.FastBlurRenderer;
import dev.oxygen.client.settings.BooleanSetting;
import dev.oxygen.client.settings.NumberSetting;
import dev.oxygen.client.settings.Setting;

/**
 * Swaps the per-pixel gaussian used by {@link BlurModule} (and the ClickGUI)
 * for a Dual Kawase blur, and reuses cached snapshots of the blurred scene
 * instead of re-blurring the whole framebuffer every frame.
 *
 * <p>BlurModule still decides <i>where</i> and <i>how strongly</i> to blur; its
 * radius is converted to an equivalent Dual Kawase strength. With this module
 * off, the original gaussian path runs unchanged.
 */
public class FastBlurModule extends Module {
   private static final long NANOS_PER_MILLI = 1_000_000L;
   private final Setting<Integer> iterationsSetting;
   private final Setting<Float> strengthSetting;
   private final Setting<Boolean> cacheSetting;
   private final Setting<Integer> refreshSetting;

   public FastBlurModule() {
      super(
         "FastBlur",
         "Even faster blur",
         ModuleCategory.RENDER,
         new String[0]
      );
      this.iterationsSetting = this.add(new NumberSetting<>("Iterations", 5, 1, 6));
      this.strengthSetting = this.add(new NumberSetting<>("Strength", 1.0F, 0.5F, 2.0F));
      this.cacheSetting = this.add(new BooleanSetting("Cache", true));
      this.refreshSetting = this.add(
         new NumberSetting<>("Refresh", 50, 0, 1000).withUnit("ms").dependsOn(this.cacheSetting)
      );
      this.setToggled(true);
   }

   /** Upper bound on down/up levels. The renderer picks the fewest that reach the requested radius. */
   public int getMaxIterations() {
      return this.iterationsSetting.getValue();
   }

   /** Multiplier on the gaussian-equivalent blur width. */
   public float getStrength() {
      return this.strengthSetting.getValue();
   }

   public boolean isCacheEnabled() {
      return this.cacheSetting.getValue();
   }

   /** How long a cached snapshot may be reused; 0 means it is rebuilt on every use. */
   public long getRefreshNanos() {
      return this.refreshSetting.getValue() * NANOS_PER_MILLI;
   }

   @Override
   public void onEnable() {
      FastBlurRenderer.reset();
   }

   @Override
   public void onDisable() {
      FastBlurRenderer.reset();
   }

   @EventHandler
   private void onScreenChange(ScreenChangeEvent.Before event) {
      // A new screen means a new backdrop, so the next blur must take a fresh snapshot.
      FastBlurRenderer.invalidate();
   }
}
