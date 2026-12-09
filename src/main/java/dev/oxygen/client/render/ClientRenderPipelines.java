package dev.oxygen.client.render;

import com.mojang.renderpearl.api.pipeline.ColorTargetState;

import com.mojang.renderpearl.api.pipeline.CompareOp;

import com.mojang.renderpearl.api.pipeline.DepthStencilState;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;

public final class ClientRenderPipelines {
   /**
    * 26.3 made the vanilla snippet constants private. They are still initialized and usable, so
    * resolve them reflectively to keep the exact uniform layouts instead of duplicating them here.
    */
   private static Snippet vanillaSnippet(String name) {
      try {
         java.lang.reflect.Field field = RenderPipelines.class.getDeclaredField(name);
         field.setAccessible(true);
         return (Snippet)field.get(null);
      } catch (ReflectiveOperationException failure) {
         throw new ExceptionInInitializerError(failure);
      }
   }
   public static final Snippet POSITION_TEX_COLOR_SNIPPET = RenderPipeline.builder(
         vanillaSnippet("GUI_TEXTURED_SNIPPET")
      )
      .withVertexShader("core/oxygen_pos_tex_color")
      .withFragmentShader("core/oxygen_pos_tex_color")
      .buildSnippet();
   public static final Snippet GUI_LINES_SNIPPET = RenderPipeline.builder(
         vanillaSnippet("GUI_SNIPPET")
      )
      .withVertexShader("core/gui")
      .withFragmentShader("core/gui")
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH).withPrimitiveTopology(PrimitiveTopology.LINES)
      .buildSnippet();
   public static final Snippet WORLD_LINES_SNIPPET = RenderPipeline.builder(
         vanillaSnippet("GUI_SNIPPET")
      )
      .withVertexShader("core/oxygen_lines_smooth")
      .withFragmentShader("core/oxygen_lines_smooth")
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH).withPrimitiveTopology(PrimitiveTopology.LINES)
      .withCull(false)
      .buildSnippet();
   public static final Snippet GUI_TRIANGLES_SNIPPET = RenderPipeline.builder(
         vanillaSnippet("GUI_SNIPPET")
      )
      .withVertexShader("core/gui")
      .withFragmentShader("core/gui")
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR).withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
      .buildSnippet();
   public static final Snippet GUI_TRIANGLE_STRIP_SNIPPET = RenderPipeline.builder(
         vanillaSnippet("GUI_SNIPPET")
      )
      .withVertexShader("core/gui")
      .withFragmentShader("core/gui")
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR).withPrimitiveTopology(PrimitiveTopology.TRIANGLE_STRIP)
      .buildSnippet();
   public static final RenderPipeline POSITION_TEX_COLOR = RenderPipeline.builder(
         POSITION_TEX_COLOR_SNIPPET
      )
      .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR).withPrimitiveTopology(PrimitiveTopology.QUADS)
      .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
      .withLocation("pipeline/oxygen_pos_tex_color")
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .build();
   public static final RenderPipeline ENTITY_SOLID_TRANSLUCENT = RenderPipeline.builder(
         vanillaSnippet("ENTITY_SNIPPET")
      )
      .withVertexBinding(0, DefaultVertexFormat.ENTITY).withPrimitiveTopology(PrimitiveTopology.QUADS)
      .withLocation("pipeline/entity_solid_transparent")
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .build();
   public static final RenderPipeline ENTITY_CUTOUT_NO_CULL_TRANSLUCENT = RenderPipeline.builder(
         vanillaSnippet("ENTITY_SNIPPET")
      )
      .withVertexBinding(0, DefaultVertexFormat.ENTITY).withPrimitiveTopology(PrimitiveTopology.QUADS)
      .withLocation("pipeline/entity_cutout_no_cull_transparent")
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withCull(false)
      .build();
   public static final RenderPipeline ARMOR_CUTOUT_NO_CULL_TRANSLUCENT = RenderPipeline.builder(
         vanillaSnippet("ENTITY_SNIPPET")
      )
      .withVertexBinding(0, DefaultVertexFormat.ENTITY).withPrimitiveTopology(PrimitiveTopology.QUADS)
      .withLocation("pipeline/armor_cutout_no_cull_transparent")
      .withShaderDefine("ALPHA_CUTOUT", 0.1F)
      .withCull(false)
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .build();
   public static final RenderPipeline FONT = RenderPipeline.builder(vanillaSnippet("GUI_TEXTURED_SNIPPET"))
      .withLocation("pipeline/oxygen_font")
      .withCull(false)
      .build();
   public static final RenderPipeline GUI_LINES = RenderPipeline.builder(
         GUI_LINES_SNIPPET
      )
      .withLocation("pipeline/gui_lines")
      .build();
   public static final RenderPipeline GUI_TRIANGLES = RenderPipeline.builder(
         GUI_TRIANGLES_SNIPPET
      )
      .withLocation("pipeline/gui_trigs")
      .build();
   public static final RenderPipeline GUI_TRIANGLE_STRIP = RenderPipeline.builder(
         GUI_TRIANGLE_STRIP_SNIPPET
      )
      .withLocation("pipeline/gui_trigs")
      .build();
   public static final RenderPipeline WORLD_TAG_QUADS = RenderPipeline.builder(vanillaSnippet("DEBUG_FILLED_SNIPPET"))
      .withLocation("pipeline/oxygen_world_tag_quads")
      .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
      .withCull(false)
      .build();
   public static final RenderPipeline WORLD_FILL = RenderPipeline.builder(
         vanillaSnippet("DEBUG_FILLED_SNIPPET")
      )
      .withLocation("pipeline/world_fill_pipeline")
      .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withCull(false)
      .build();
   public static final RenderPipeline WORLD_FILL_LIGHTNING = RenderPipeline.builder(
         vanillaSnippet("DEBUG_FILLED_SNIPPET")
      )
      .withLocation("pipeline/world_fill_light_pipeline")
      .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
      .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
      .withCull(false)
      .build();
   public static final RenderPipeline WORLD_FILL_DEPTH = RenderPipeline.builder(
         vanillaSnippet("DEBUG_FILLED_SNIPPET")
      )
      .withLocation("pipeline/world_fill_depth_pipeline")
      .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withCull(false)
      .build();
   public static final RenderPipeline WORLD_LINES = RenderPipeline.builder(
         WORLD_LINES_SNIPPET
      )
      .withLocation("pipeline/world_lines_pipeline")
      .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withCull(false)
      .build();
   public static final RenderPipeline WORLD_LINES_LIGHTNING = RenderPipeline.builder(
         WORLD_LINES_SNIPPET
      )
      .withLocation("pipeline/world_lines_light_pipeline")
      .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
      .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
      .withCull(false)
      .build();
   public static final RenderPipeline WORLD_LINES_DEPTH = RenderPipeline.builder(
         WORLD_LINES_SNIPPET
      )
      .withLocation("pipeline/world_lines_pipeline")
      .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withCull(false)
      .build();
   public static final RenderPipeline WORLD_LINE_STRIP = RenderPipeline.builder(
         WORLD_LINES_SNIPPET
      )
      .withVertexShader("core/position_color")
      .withFragmentShader("core/position_color")
      .withLocation("pipeline/world_lines_pipeline")
      .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR).withPrimitiveTopology(PrimitiveTopology.DEBUG_LINE_STRIP)
      .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withCull(false)
      .build();
   public static final RenderPipeline ENTITY_SHADER = RenderPipeline.builder(
         vanillaSnippet("ENTITY_SNIPPET")
      )
      .withVertexBinding(0, DefaultVertexFormat.POSITION).withPrimitiveTopology(PrimitiveTopology.QUADS)
      .withLocation("pipeline/entity_shader_pipeline")
      .withVertexShader("core/position")
      .withFragmentShader("core/position")
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
      .withCull(false)
      .build();
   public static final RenderPipeline BLIT_TRANSLUCENT = RenderPipeline.builder(

      )
      .withLocation("pipeline/oxygen_blit_translucent")
      .withVertexShader("core/screenquad")
      .withFragmentShader("core/blit_screen")
      .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
      .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
      .build();
   public static final RenderPipeline BLIT_LIGHTNING = RenderPipeline.builder(

      )
      .withLocation("pipeline/oxygen_blit_lightning")
      .withVertexShader("core/screenquad")
      .withFragmentShader("core/blit_screen")
      .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
      .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
      .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
      .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
      .build();
   public static final RenderPipeline BLIT_PREMULTIPLIED_ALPHA = RenderPipeline.builder(

      )
      .withLocation("pipeline/oxygen_blit_premultiplied_alpha")
      .withVertexShader("core/screenquad")
      .withFragmentShader("core/blit_screen")
      .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
      .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
      .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
      .build();
   public static final RenderPipeline BLIT_NO_BLEND = RenderPipeline.builder(

      )
      .withLocation("pipeline/oxygen_blit_no_blend")
      .withVertexShader("core/screenquad")
      .withFragmentShader("core/blit_screen")
      .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
      .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
      .withColorTargetState(ColorTargetState.DEFAULT)
      .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
      .build();
   public static final RenderPipeline AMBIENCE = RenderPipeline.builder(

      )
      .withLocation("pipeline/oxygen_ambience")
      .withVertexShader("core/screenquad")
      .withFragmentShader("core/oxygen_lightmap")
      .withVertexBinding(0, DefaultVertexFormat.POSITION).withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
      .build();
   public static final RenderPipeline OCCLUSION = RenderPipeline.builder(

      )
      .withLocation("pipeline/oxygen_occlusion")
      .withVertexShader("core/screenquad")
      .withFragmentShader("core/oxygen_occlusion")
      .withVertexBinding(0, DefaultVertexFormat.POSITION).withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
      .build();
   public static final RenderPipeline SHINE_GLINT = RenderPipeline.builder(
         vanillaSnippet("MATRICES_FOG_SNIPPET"),
         vanillaSnippet("GLOBALS_SNIPPET")
      )
      .withLocation("pipeline/oxygen_shine_glint")
      .withVertexShader("core/glint")
      .withFragmentShader("core/glint")
      .withCull(false)
      .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
      .withColorTargetState(new ColorTargetState(BlendFunction.GLINT))
      .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX).withPrimitiveTopology(PrimitiveTopology.QUADS)
      .build();
   public static final RenderPipeline NAMETAG_ITEM = RenderPipeline.builder(
         vanillaSnippet("MATRICES_FOG_LIGHT_DIR_SNIPPET")
      )
      .withLocation("pipeline/oxygen_nametag_item")
      .withVertexShader("core/rendertype_item_entity_translucent_cull")
      .withFragmentShader("core/rendertype_item_entity_translucent_cull")
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withCull(false)
      .withVertexBinding(0, DefaultVertexFormat.ENTITY).withPrimitiveTopology(PrimitiveTopology.QUADS)
      .build();
   public static final RenderPipeline NAMETAG_ITEM_ENTITY = RenderPipeline.builder(
         vanillaSnippet("ENTITY_SNIPPET")
      )
      .withLocation("pipeline/oxygen_nametag_item_entity")
      .withShaderDefine("ALPHA_CUTOUT", 0.1F)
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withCull(false)
      .build();
   public static final RenderPipeline NAMETAG_ITEM_GLINT = RenderPipeline.builder(
         vanillaSnippet("MATRICES_FOG_SNIPPET"),
         vanillaSnippet("GLOBALS_SNIPPET")
      )
      .withLocation("pipeline/oxygen_nametag_item_glint")
      .withVertexShader("core/glint")
      .withFragmentShader("core/glint")
      .withCull(false)
      .withDepthStencilState(new DepthStencilState(CompareOp.EQUAL, false))
      .withColorTargetState(new ColorTargetState(BlendFunction.GLINT))
      .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX).withPrimitiveTopology(PrimitiveTopology.QUADS)
      .build();

   public static boolean isGlint(RenderPipeline pipeline) {
      return pipeline == RenderPipelines.GLINT
         || pipeline == SHINE_GLINT
         || pipeline == NAMETAG_ITEM_GLINT;
   }

   public static RenderPipeline getNameTagItemPipeline(RenderPipeline pipeline) {
      if (pipeline == RenderPipelines.ENTITY_TRANSLUCENT_CULL) {
         return NAMETAG_ITEM;
      }
      if (pipeline == RenderPipelines.GLINT) {
         return NAMETAG_ITEM_GLINT;
      }
      if (pipeline == RenderPipelines.ENTITY_SOLID
         || pipeline == RenderPipelines.ENTITY_CUTOUT
         || pipeline == RenderPipelines.ENTITY_CUTOUT
         || pipeline == RenderPipelines.ENTITY_CUTOUT_Z_OFFSET
         || pipeline == RenderPipelines.ENTITY_CUTOUT
         || pipeline == RenderPipelines.ENTITY_TRANSLUCENT) {
         return NAMETAG_ITEM_ENTITY;
      }
      return null;
   }
}
