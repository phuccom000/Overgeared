package net.stirdrem.overgeared.client;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.stirdrem.overgeared.OvergearedMod;

public final class HeatGlintRenderTypes {
    public static final Identifier HEATED_GLINT = OvergearedMod.loc("textures/misc/heated_glint.png");

    // Same setups as vanilla's item_cutout_glint and item_translucent_glint, with the heated texture as GlintSampler.
    private static final RenderType CUTOUT_ITEM = cutout(TextureAtlas.LOCATION_ITEMS, "heat_glint_cutout_item");
    private static final RenderType CUTOUT_BLOCK_ITEM = cutout(TextureAtlas.LOCATION_BLOCKS, "heat_glint_cutout_block_item");
    private static final RenderType TRANSLUCENT_ITEM = translucent(TextureAtlas.LOCATION_ITEMS, "heat_glint_translucent_item");
    private static final RenderType TRANSLUCENT_BLOCK_ITEM = translucent(TextureAtlas.LOCATION_BLOCKS, "heat_glint_translucent_block_item");

    // Render thread only: true while a heated item layer submits, so the submits it creates are tagged.
    public static boolean submittingHeated;

    private HeatGlintRenderTypes() {
    }

    /** The heat glint version of an item quad's render type, or the type unchanged if it has none. */
    public static RenderType forItem(RenderType itemType) {
        if (itemType == Sheets.cutoutItemSheet()) return CUTOUT_ITEM;
        if (itemType == Sheets.cutoutBlockItemSheet()) return CUTOUT_BLOCK_ITEM;
        if (itemType == Sheets.translucentItemSheet()) return TRANSLUCENT_ITEM;
        if (itemType == Sheets.translucentBlockItemSheet()) return TRANSLUCENT_BLOCK_ITEM;
        return itemType;
    }

    private static RenderType cutout(Identifier atlas, String name) {
        return RenderType.create(OvergearedMod.MOD_ID + "_" + name, glintSetup(RenderPipelines.ITEM_CUTOUT_GLINT, atlas).createRenderSetup());
    }

    private static RenderType translucent(Identifier atlas, String name) {
        RenderSetup setup = glintSetup(RenderPipelines.ITEM_TRANSLUCENT_GLINT, atlas)
                .setOitPipelines(RenderPipelines.OIT_ITEM_GLINT)
                .sortOnUpload()
                .createRenderSetup();
        return RenderType.create(OvergearedMod.MOD_ID + "_" + name, setup);
    }

    private static RenderSetup.RenderSetupBuilder glintSetup(RenderPipeline pipeline, Identifier atlas) {
        return RenderSetup.builder(pipeline)
                .withTexture("Sampler0", atlas)
                .withTexture("GlintSampler", HEATED_GLINT)
                .setTextureTransform(TextureTransform.GLINT_TEXTURING)
                .useLightmap()
                .useOverlay()
                .affectsCrumbling()
                .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE);
    }
}
