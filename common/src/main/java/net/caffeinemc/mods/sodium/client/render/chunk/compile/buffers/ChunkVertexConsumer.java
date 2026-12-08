package net.caffeinemc.mods.sodium.client.render.chunk.compile.buffers;

import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.SectionBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.caffeinemc.mods.sodium.api.util.ColorABGR;
import net.caffeinemc.mods.sodium.api.util.ColorARGB;
import net.caffeinemc.mods.sodium.api.util.NormI8;
import net.caffeinemc.mods.sodium.client.model.quad.properties.ModelQuadFacing;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.DefaultMaterials;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.Material;
import net.caffeinemc.mods.sodium.client.render.chunk.translucent_sorting.TranslucentGeometryCollector;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkVertexEncoder;
import net.caffeinemc.mods.sodium.client.render.texture.SpriteFinderCache;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public class ChunkVertexConsumer extends SectionBufferBuilder implements FluidRenderer.Output {
    private final ChunkBuildBuffers buffers;
    private final ChunkVertexEncoder.Vertex[] vertices = ChunkVertexEncoder.Vertex.uninitializedQuad();

    private Material material;
    private TranslucentGeometryCollector collector;

    public ChunkVertexConsumer(ChunkBuildBuffers buffers) {
        super(null, null, null);
        this.buffers = buffers;
    }

    public void setData(Material material, TranslucentGeometryCollector collector) {
        this.material = material;
        this.collector = collector;
    }

    private int calculateNormal() {
        final float x0 = this.vertices[0].x;
        final float y0 = this.vertices[0].y;
        final float z0 = this.vertices[0].z;

        final float x1 = this.vertices[1].x;
        final float y1 = this.vertices[1].y;
        final float z1 = this.vertices[1].z;

        final float x2 = this.vertices[2].x;
        final float y2 = this.vertices[2].y;
        final float z2 = this.vertices[2].z;

        final float x3 = this.vertices[3].x;
        final float y3 = this.vertices[3].y;
        final float z3 = this.vertices[3].z;

        final float dx0 = x2 - x0;
        final float dy0 = y2 - y0;
        final float dz0 = z2 - z0;
        final float dx1 = x3 - x1;
        final float dy1 = y3 - y1;
        final float dz1 = z3 - z1;

        float normX = dy0 * dz1 - dz0 * dy1;
        float normY = dz0 * dx1 - dx0 * dz1;
        float normZ = dx0 * dy1 - dy0 * dx1;

        // normalize by length for the packed normal
        float length = (float) Math.sqrt(normX * normX + normY * normY + normZ * normZ);
        if (length != 0.0 && length != 1.0) {
            normX /= length;
            normY /= length;
            normZ /= length;
        }

        return NormI8.pack(normX, normY, normZ);
    }

    @Override
    public void put(ChunkSectionLayer layer, float x, float y, float z, BakedQuad quad, int tintColor, int brightnesses,
                    int lightCoords) {
        this.material = DefaultMaterials.forChunkLayer(layer); // Anything using this another way should be going through a path that resets this.

        for (int i = 0; i < 4; i++) {
            var pos = quad.position(i);
            var uv = quad.packedUV(i);
            float brightness = ((brightnesses) & 0xFF) / 255.0f;

            vertices[i].x = x + pos.x();
            vertices[i].y = y + pos.y();
            vertices[i].z = z + pos.z();

            vertices[i].u = UVPair.unpackU(uv);
            vertices[i].v = UVPair.unpackV(uv);
            vertices[i].light = lightCoords;
            vertices[i].ao = brightness;
            vertices[i].color = tintColor;
        }

        pushQuad();
    }

    private void pushQuad() {
        var modelBuilder = this.buffers.get(this.material);

        int normal = this.calculateNormal();

        ModelQuadFacing cullFace = ModelQuadFacing.fromPackedNormal(normal);

        // let the collector intercept the quad but discard it if it's deemed invalid (i.e. not visible)
        if (this.material.isTranslucent() && this.collector != null &&
                this.collector.appendQuad(this.vertices, cullFace, normal)) {
            return;
        }

        modelBuilder.getVertexBuffer(cullFace).push(this.vertices, this.material);

        float u = 0;
        float v = 0;

        for (ChunkVertexEncoder.Vertex vertex : this.vertices) {
            u += vertex.u;
            v += vertex.v;
        }

        TextureAtlasSprite sprite = SpriteFinderCache.forBlockAtlas().find(u * 0.25f, v * 0.25f);

        if (sprite != null) {
            modelBuilder.addSprite(sprite);
        }
    }

    @Override
    public @Nullable MeshData build() {
        return super.build();
    }

    @Override
    public void addQuad(float x, float y, float z, BakedQuad quad, QuadInstance instance) {
        for (int i = 0; i < 4; i++) {
            var pos = quad.position(i);
            var uv = quad.packedUV(i);
            float brightness = ((instance.getBrightness(i)) & 0xFF) / 255.0f;

            vertices[i].x = x + pos.x();
            vertices[i].y = y + pos.y();
            vertices[i].z = z + pos.z();

            vertices[i].u = UVPair.unpackU(uv);
            vertices[i].v = UVPair.unpackV(uv);
            vertices[i].light = instance.getLightCoordsWithEmission(i, quad.materialInfo().lightEmission());
            vertices[i].ao = brightness;
            vertices[i].color = instance.getColor();
        }

        pushQuad();
    }

    @Override
    public void addFluidQuad(float x, float y, float z, BakedQuad quad, int color, int brightnesses, int lightCoords) {
        for (int i = 0; i < 4; i++) {
            var pos = quad.position(i);
            var uv = quad.packedUV(i);
            float brightness = ((brightnesses) & 0xFF) / 255.0f;

            vertices[i].x = x + pos.x();
            vertices[i].y = y + pos.y();
            vertices[i].z = z + pos.z();

            vertices[i].u = UVPair.unpackU(uv);
            vertices[i].v = UVPair.unpackV(uv);
            vertices[i].light = lightCoords;
            vertices[i].ao = brightness;
            vertices[i].color = color;
        }

        pushQuad();
    }
}