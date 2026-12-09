package dev.oxygen.client.gui.components;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState.LeashState;
import net.minecraft.client.renderer.item.ItemStackRenderState.FoilType;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * A {@link SubmitNodeStorage} that forces a flat colour on every submitted model, block model and
 * item. Used by the shader/chams pipelines so extracted entities can be replayed in one tint.
 */
public class ColorSubmitNodeStorage extends SubmitNodeStorage {
   private int colorArgb;
   private int[] itemTintColors;
   private boolean improvedTransparency;

   @Override
   public void setUseImprovedTransparency(boolean useImprovedTransparency) {
      this.improvedTransparency = useImprovedTransparency;
      super.setUseImprovedTransparency(useImprovedTransparency);
   }

   @Override
   public SubmitNodeCollection order(int order) {
      return this.getSubmitsPerOrder()
         .computeIfAbsent(order, ignoredOrder -> new ColorSubmitNodeStorage.ColoredSubmitNodeCollection(this));
   }

   public void setColorArgb(int argb) {
      this.colorArgb = argb;
   }

   public int getColorArgb() {
      return this.colorArgb;
   }

   private int[] coloredTint() {
      if (this.itemTintColors == null || this.itemTintColors[0] != this.colorArgb) {
         this.itemTintColors = new int[]{this.colorArgb, this.colorArgb, this.colorArgb, this.colorArgb};
      }

      return this.itemTintColors;
   }

   private class ColoredSubmitNodeCollection extends SubmitNodeCollection {
      public ColoredSubmitNodeCollection(ColorSubmitNodeStorage storage) {
         super(storage.improvedTransparency, storage.seeThrough());
      }

      @Override
      public void submitShadow(PoseStack poseStack, float shadowRadius, List<EntityRenderState.ShadowPiece> shadowPieces) {
      }

      @Override
      public void submitNameTag(
         PoseStack poseStack,
         Vec3 nameTagPosition,
         int y,
         Component nameTag,
         boolean notSneaking,
         int packedLight,
         CameraRenderState cameraState
      ) {
      }

      @Override
      public void submitText(
         PoseStack poseStack,
         float x,
         float y,
         FormattedCharSequence text,
         boolean dropShadow,
         DisplayMode displayMode,
         int packedLight,
         int color,
         int backgroundColor,
         int outlineColor
      ) {
      }

      @Override
      public void submitFlame(PoseStack poseStack, EntityRenderState renderState, Quaternionf rotation) {
      }

      @Override
      public void submitLeash(PoseStack poseStack, LeashState leashState) {
      }

      @Override
      public <S> void submitModel(
         Model<? super S> model,
         S state,
         PoseStack poseStack,
         RenderType renderType,
         int packedLight,
         int packedOverlay,
         int tintColor,
         UvMapping uvMapping,
         int outlineColor
      ) {
         super.submitModel(
            model,
            state,
            poseStack,
            renderType,
            packedLight,
            packedOverlay,
            ColorSubmitNodeStorage.this.colorArgb,
            uvMapping,
            0
         );
      }

      @Override
      public void submitMovingBlock(PoseStack poseStack, MovingBlockRenderState movingBlockState, int outlineColor) {
      }

      @Override
      public void submitBlockModel(
         PoseStack poseStack,
         RenderType renderType,
         List<BlockStateModelPart> parts,
         int[] tintColors,
         int packedLight,
         int packedOverlay,
         int outlineColor
      ) {
         super.submitBlockModel(
            poseStack,
            renderType,
            parts,
            ColorSubmitNodeStorage.this.coloredTint(),
            packedLight,
            packedOverlay,
            outlineColor
         );
      }

      @Override
      public void submitItem(
         PoseStack poseStack,
         ItemDisplayContext displayContext,
         int packedLight,
         int packedOverlay,
         int outlineColor,
         int[] tintColors,
         ItemQuads quads,
         FoilType foilType
      ) {
         super.submitItem(
            poseStack,
            displayContext,
            packedLight,
            packedOverlay,
            outlineColor,
            ColorSubmitNodeStorage.this.coloredTint(),
            quads,
            foilType
         );
      }

      @Override
      public void submitCustomGeometry(PoseStack poseStack, RenderType renderType, SubmitNodeCollector.CustomGeometryRenderer renderer) {
      }

      @Override
      public void submitQuadParticleGroup(QuadParticleRenderState renderState) {
      }
   }
}
