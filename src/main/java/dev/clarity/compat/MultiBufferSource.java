package dev.clarity.compat;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.CompactVectorArray;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.ByteBufferBuilder.Result;
import com.mojang.blaze3d.vertex.MeshData.DrawState;
import com.mojang.blaze3d.vertex.MeshData.SortState;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.buffers.TransientMemory;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.PreparedRenderType.Texture;

public interface MultiBufferSource {
    VertexConsumer getBuffer(RenderType renderType);

    static MultiBufferSource.BufferSource shared() {
        return MultiBufferSource.BufferSource.SHARED;
    }

    final class BufferSource implements MultiBufferSource {
        private static final MultiBufferSource.BufferSource SHARED =
                new MultiBufferSource.BufferSource();
        private ByteBufferBuilder buffer;
        private RenderType type;
        private BufferBuilder builder;

        private BufferSource() {}

        @Override
        public VertexConsumer getBuffer(RenderType renderType) {
            if (this.builder != null) {
                if (this.type == renderType && renderType.canConsolidateConsecutiveGeometry()) {
                    return this.builder;
                }

                this.endBatch();
            }

            if (this.buffer == null) {
                this.buffer = new ByteBufferBuilder(786432);
            }

            this.builder =
                    new BufferBuilder(
                            this.buffer, renderType.primitiveTopology(), renderType.format());
            this.type = renderType;
            return this.builder;
        }

        public void drop() {
            this.builder = null;
            this.type = null;
            if (this.buffer != null) {
                this.buffer.discard();
            }
        }

        public void endBatch(RenderType renderType) {
            if (this.type == renderType) {
                this.endBatch();
            }
        }

        public void endBatch() {
            BufferBuilder bufferBuilder = this.builder;
            RenderType renderType = this.type;
            this.builder = null;
            this.type = null;
            if (bufferBuilder != null) {
                MeshData meshData = bufferBuilder.build();
                if (meshData != null) {
                    draw(
                            renderType,
                            meshData,
                            renderType.sortOnUpload() ? this.sorted(renderType, meshData) : null);
                }
            }
        }

        private Result sorted(RenderType renderType, MeshData meshData) {
            DrawState drawState = meshData.drawState();
            if (drawState.primitiveTopology() != PrimitiveTopology.QUADS) {
                return null;
            }

            CompactVectorArray compactVectorArray =
                    new CompactVectorArray(drawState.vertexCount() / 4);
            MeshData.decodeQuadCentroids(
                    meshData.vertexBuffer(),
                    drawState.vertexCount(),
                    renderType.format(),
                    compactVectorArray,
                    0);
            return new SortState(compactVectorArray, drawState.indexType())
                    .buildSortedIndexBuffer(
                            this.buffer, RenderSystem.getProjectionType().vertexSorting());
        }

        private static void draw(RenderType renderType, MeshData meshData, Result result) {
            MeshData meshData1 = meshData;

            label113:
            {
                try {
                    Result result1 = result;

                    label115:
                    {
                        try {
                            CompiledRenderPipeline compiledRenderPipeline =
                                    RenderAccess.compiled(RenderAccess.pipeline(renderType));
                            if (compiledRenderPipeline != null) {
                                PreparedRenderType preparedRenderType = renderType.prepare();
                                CommandEncoder commandEncoder =
                                        RenderSystem.getDevice().createCommandEncoder();
                                TransientMemory transientMemory = commandEncoder.transientMemory();
                                DrawState drawState = meshData.drawState();
                                GpuBufferSlice gpuBufferSlice =
                                        transientMemory.uploadGpu(meshData.vertexBuffer(), 4L, 32);
                                int i = 0;
                                GpuBuffer gpuBuffer;
                                IndexType indexType;
                                if (result == null) {
                                    AutoStorageIndexBuffer autoStorageIndexBuffer =
                                            RenderSystem.getSequentialBuffer(
                                                    drawState.primitiveTopology());
                                    gpuBuffer =
                                            autoStorageIndexBuffer.getBuffer(
                                                    drawState.indexCount());
                                    indexType = autoStorageIndexBuffer.type();
                                } else {
                                    GpuBufferSlice gpuBufferSlice1 =
                                            transientMemory.uploadGpu(result.byteBuffer(), 4L, 64);
                                    gpuBuffer = gpuBufferSlice1.buffer();
                                    indexType = drawState.indexType();
                                    i = (int) (gpuBufferSlice1.offset() / indexType.bytes);
                                }

                                RenderTarget renderTarget =
                                        Minecraft.getInstance().gameRenderer.mainRenderTarget();
                                GpuTextureView gpuTextureView =
                                        DrawTarget.color != null
                                                ? DrawTarget.color
                                                : renderTarget.getColorTextureView();
                                GpuTextureView gpuTextureView1 =
                                        DrawTarget.depth != null
                                                ? DrawTarget.depth
                                                : renderTarget.getDepthTextureView();
                                RenderPass renderPass =
                                        commandEncoder.createRenderPass(
                                                () -> "Clarity draw",
                                                RenderPassLayouts.COLOR_DEPTH,
                                                gpuTextureView,
                                                Optional.empty(),
                                                gpuTextureView1,
                                                OptionalDouble.empty());

                                try {
                                    renderPass.setPipeline(compiledRenderPipeline);
                                    RenderSystem.bindDefaultUniforms(renderPass);
                                    renderPass.setUniform(
                                            "DynamicTransforms", preparedRenderType.dynamicTransforms());
                                    renderPass.setVertexBuffer(0, gpuBufferSlice);

                                    for (Texture texture : preparedRenderType.textures()) {
                                        renderPass.setUniform(
                                                texture.name(),
                                                texture.textureView(),
                                                texture.sampler());
                                    }

                                    renderPass.setIndexBuffer(gpuBuffer, indexType);
                                    renderPass.drawIndexed(drawState.indexCount(), 1, i, 0, 0);
                                } catch (Throwable throwable3) {
                                    if (renderPass != null) {
                                        try {
                                            renderPass.close();
                                        } catch (Throwable throwable2) {
                                            throwable3.addSuppressed(throwable2);
                                        }
                                    }

                                    throw throwable3;
                                }

                                if (renderPass != null) {
                                    renderPass.close();
                                }
                                break label115;
                            }
                        } catch (Throwable throwable4) {
                            if (result1 != null) {
                                try {
                                    result1.close();
                                } catch (Throwable throwable1) {
                                    throwable4.addSuppressed(throwable1);
                                }
                            }

                            throw throwable4;
                        }

                        if (result1 != null) {
                            result1.close();
                        }
                        break label113;
                    }

                    if (result1 != null) {
                        result1.close();
                    }
                } catch (Throwable throwable5) {
                    if (meshData1 != null) {
                        try {
                            meshData1.close();
                        } catch (Throwable throwable) {
                            throwable5.addSuppressed(throwable);
                        }
                    }

                    throw throwable5;
                }

                if (meshData1 != null) {
                    meshData1.close();
                }

                return;
            }

            if (meshData1 != null) {
                meshData1.close();
            }
        }

    }
}
