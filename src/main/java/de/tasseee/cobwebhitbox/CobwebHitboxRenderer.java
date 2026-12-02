package de.tasseee.cobwebhitbox;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public final class CobwebHitboxRenderer {
    private static final double SCAN_RANGE = 32.0;
    private static final double SCAN_RANGE_SQUARED = SCAN_RANGE * SCAN_RANGE;
    private static final int SHIELD_INDICATOR_COLOR = 0x53E5F5;
    private static final ByteBufferBuilder ALLOCATOR = new ByteBufferBuilder(RenderType.SMALL_BUFFER_SIZE);
    private static final RenderPipeline THROUGH_WALLS = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath(CobwebHitboxMod.MOD_ID, "pipeline/filled_through_walls"))
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .build()
    );

    private static final Vector4f COLOR_MODULATOR = new Vector4f(1f, 1f, 1f, 1f);
    private static final Vector3f MODEL_OFFSET = new Vector3f();
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
    private static MappableRingBuffer vertexBuffer;

    // Entity discovery and cobweb clipping are throttled; the cached geometry is interpolated at render time.
    private static final long RESCAN_INTERVAL_TICKS = 3L;
    private static List<OverlayBox> cachedOverlayBoxes = List.of();

    private CobwebHitboxRenderer() {}

    private record OverlayBox(AABB bounds, boolean shieldIndicator, boolean cobwebPart, LivingEntity owner, Vec3 anchorPosition) {}

    private static net.minecraft.world.level.Level cachedLevel;
    private static List<LivingEntity> cachedTargets = List.of();
    private static List<OverlayBox> cachedHitboxBoxes = List.of();
    private static long lastScannedGameTime = Long.MIN_VALUE;
    private static int lastScanRange = -1;
    private static int lastMarkPercent = -1;
    private static boolean lastPlayers;
    private static boolean lastMobs;
    private static int lastCobwebMode = -1;
    private static int lastScanInterval = -1;
    private static boolean lastAdaptiveScanning;

    public static void update(Minecraft client) {
        ModConfig config = ModConfig.INSTANCE;
        if (client.level == null || client.player == null) {
            cachedLevel = null;
            cachedTargets = List.of();
            cachedHitboxBoxes = List.of();
            cachedOverlayBoxes = List.of();
            lastScannedGameTime = Long.MIN_VALUE;
            return;
        }

        if ((!config.players && !config.mobs)
                || (config.markPercent <= 0 && !config.showShieldIndicator)) {
            cachedLevel = client.level;
            cachedTargets = List.of();
            cachedHitboxBoxes = List.of();
            cachedOverlayBoxes = List.of();
            lastScannedGameTime = client.level.getGameTime();
            lastScanRange = config.scanRange;
            lastMarkPercent = config.markPercent;
            lastPlayers = config.players;
            lastMobs = config.mobs;
            return;
        }

        long gameTime = client.level.getGameTime();
        boolean settingsChanged = cachedLevel != client.level
                || lastScannedGameTime == Long.MIN_VALUE
                || lastScanRange != config.scanRange
                || lastMarkPercent != config.markPercent
                || lastPlayers != config.players
                || lastMobs != config.mobs
                || lastCobwebMode != config.cobwebMode
                || lastScanInterval != config.scanIntervalTicks
                || lastAdaptiveScanning != config.adaptiveScanning;
        // Entity discovery and cobweb clipping are deliberately throttled to reduce client-side work.
        // Rendering interpolates the cached boxes every frame, so movement remains fluid.
        long scanInterval = Math.max(1, config.scanIntervalTicks);
        if (config.adaptiveScanning) {
            if (cachedTargets.size() >= 24) scanInterval = Math.min(10, scanInterval + 3);
            else if (cachedTargets.size() >= 12) scanInterval = Math.min(8, scanInterval + 1);
        }
        boolean rescan = settingsChanged || gameTime - lastScannedGameTime >= scanInterval;

        if (rescan) {
            cachedLevel = client.level;
            double scanRange = Math.max(16, Math.min(64, config.scanRange));
            double scanRangeSquared = scanRange * scanRange;
            Vec3 playerPos = client.player.position();
            AABB searchArea = new AABB(
                    playerPos.x - scanRange, playerPos.y - scanRange, playerPos.z - scanRange,
                    playerPos.x + scanRange, playerPos.y + scanRange, playerPos.z + scanRange
            );

            List<LivingEntity> targets = new ArrayList<>();
            List<OverlayBox> hitboxBoxes = new ArrayList<>();
            for (LivingEntity entity : client.level.getEntitiesOfClass(
                    LivingEntity.class, searchArea, LivingEntity::isAlive)) {
                if (entity == client.player || entity.isSpectator()) continue;
                if (entity instanceof Player && !config.players) continue;
                if (!(entity instanceof Player) && !config.mobs) continue;
                if (entity.distanceToSqr(client.player) > scanRangeSquared) continue;

                targets.add(entity);
                if (config.markPercent > 0) {
                    Vec3 anchorPosition = entity.position();
                    List<AABB> visibleParts = switch (config.cobwebMode) {
                        case 1 -> findOutsideParts(client, entity.getBoundingBox());
                        case 2 -> findInsideParts(client, entity.getBoundingBox());
                        default -> List.of(entity.getBoundingBox());
                    };
                    boolean cobwebPart = config.cobwebMode == 2;
                    for (AABB visiblePart : visibleParts) {
                        hitboxBoxes.add(new OverlayBox(visiblePart, false, cobwebPart, entity, anchorPosition));
                    }
                }
            }

            cachedTargets = targets.isEmpty() ? List.of() : List.copyOf(targets);
            cachedHitboxBoxes = hitboxBoxes.isEmpty() ? List.of() : List.copyOf(hitboxBoxes);
            lastScannedGameTime = gameTime;
            lastScanRange = config.scanRange;
            lastMarkPercent = config.markPercent;
            lastPlayers = config.players;
            lastMobs = config.mobs;
            lastCobwebMode = config.cobwebMode;
            lastScanInterval = config.scanIntervalTicks;
            lastAdaptiveScanning = config.adaptiveScanning;
        }

        // Shield markers are refreshed every tick. Avoid allocating a combined list when none are active.
        List<OverlayBox> updatedBoxes = null;
        if (config.showShieldIndicator) {
            double scanRangeSquared = (double) config.scanRange * config.scanRange;
            for (LivingEntity entity : cachedTargets) {
                if (!entity.isAlive() || entity.isSpectator()
                        || entity.distanceToSqr(client.player) > scanRangeSquared
                        || !entity.isBlocking()) {
                    continue;
                }

                AABB entityBox = entity.getBoundingBox();
                double centerX = (entityBox.minX + entityBox.maxX) * 0.5;
                double centerZ = (entityBox.minZ + entityBox.maxZ) * 0.5;
                double markerY = entityBox.maxY + 0.08;
                AABB marker = new AABB(
                        centerX - 0.13, markerY, centerZ - 0.13,
                        centerX + 0.13, markerY + 0.24, centerZ + 0.13
                );
                if (updatedBoxes == null) {
                    updatedBoxes = new ArrayList<>(cachedHitboxBoxes.size() + 4);
                    updatedBoxes.addAll(cachedHitboxBoxes);
                }
                updatedBoxes.add(new OverlayBox(marker, true, false, entity, entity.position()));
            }
        }

        cachedOverlayBoxes = updatedBoxes == null
                ? cachedHitboxBoxes
                : List.copyOf(updatedBoxes);
    }

    public static void render(WorldRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        ModConfig config = ModConfig.INSTANCE;
        List<OverlayBox> boxes = cachedOverlayBoxes;
        if (client.level == null || client.player == null || boxes.isEmpty()) return;

        Vec3 camera = context.worldState().cameraRenderState.pos;
        PoseStack matrices = context.matrices();
        matrices.pushPose();
        matrices.translate(-camera.x, -camera.y, -camera.z);
        Matrix4fc positionMatrix = matrices.last().pose();

        RenderPipeline pipeline = config.throughWalls ? THROUGH_WALLS : RenderPipelines.DEBUG_FILLED_BOX;
        BufferBuilder buffer = new BufferBuilder(ALLOCATOR, pipeline.getVertexFormatMode(), pipeline.getVertexFormat());

        float hitboxRed = ((config.color >> 16) & 0xFF) / 255.0f;
        float hitboxGreen = ((config.color >> 8) & 0xFF) / 255.0f;
        float hitboxBlue = (config.color & 0xFF) / 255.0f;
        float hitboxAlpha = config.alpha / 100.0f;
        double fillPart = config.markPercent / 100.0;
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float glowPhase = (float) Math.sin((client.level.getGameTime() + partialTick) * 0.08 * config.glowSpeed / 45.0);
        float glowPulse = config.animatedGlow ? 0.65f + 0.35f * glowPhase : 1.0f;

        boolean hasGeometry = false;
        for (OverlayBox overlay : boxes) {
            LivingEntity owner = overlay.owner();
            if (owner.isRemoved()) continue;

            Vec3 anchor = overlay.anchorPosition();
            double offsetX = (config.smoothInterpolation
                    ? owner.xo + (owner.getX() - owner.xo) * partialTick : owner.getX()) - anchor.x;
            double offsetY = (config.smoothInterpolation
                    ? owner.yo + (owner.getY() - owner.yo) * partialTick : owner.getY()) - anchor.y;
            double offsetZ = (config.smoothInterpolation
                    ? owner.zo + (owner.getZ() - owner.zo) * partialTick : owner.getZ()) - anchor.z;

            AABB part = overlay.bounds();
            double minX = part.minX + offsetX;
            double minY = part.minY + offsetY;
            double minZ = part.minZ + offsetZ;
            double maxX = part.maxX + offsetX;
            double maxY = part.maxY + offsetY;
            double maxZ = part.maxZ + offsetZ;
            if (config.distanceCulling && distanceToBoxSquared(camera, minX, minY, minZ, maxX, maxY, maxZ)
                    > (double) config.cullingRange * config.cullingRange) continue;

            float red;
            float green;
            float blue;
            float alpha;
            double markedMaxY;

            if (overlay.shieldIndicator()) {
                red = ((SHIELD_INDICATOR_COLOR >> 16) & 0xFF) / 255.0f;
                green = ((SHIELD_INDICATOR_COLOR >> 8) & 0xFF) / 255.0f;
                blue = (SHIELD_INDICATOR_COLOR & 0xFF) / 255.0f;
                alpha = 1.0f;
                markedMaxY = maxY;
            } else if (overlay.cobwebPart()) {
                red = ((config.cobwebColor >> 16) & 0xFF) / 255.0f;
                green = ((config.cobwebColor >> 8) & 0xFF) / 255.0f;
                blue = (config.cobwebColor & 0xFF) / 255.0f;
                alpha = hitboxAlpha;
                markedMaxY = minY + (maxY - minY) * fillPart;
            } else {
                red = hitboxRed;
                green = hitboxGreen;
                blue = hitboxBlue;
                alpha = hitboxAlpha;
                markedMaxY = minY + (maxY - minY) * fillPart;
            }

            if (markedMaxY - minY <= 0.0001) continue;
            renderStyledBox(positionMatrix, buffer,
                    (float) minX, (float) minY, (float) minZ,
                    (float) maxX, (float) markedMaxY, (float) maxZ,
                    red, green, blue, alpha, config.hitboxStyle, glowPulse,
                    config.glowIntensity / 100.0f);
            hasGeometry = true;
        }

        matrices.popPose();
        if (!hasGeometry) return;
        draw(client, pipeline, buffer);
    }

    private static double distanceToBoxSquared(Vec3 point, double minX, double minY, double minZ,
                                               double maxX, double maxY, double maxZ) {
        double dx = Math.max(Math.max(minX - point.x, 0.0), point.x - maxX);
        double dy = Math.max(Math.max(minY - point.y, 0.0), point.y - maxY);
        double dz = Math.max(Math.max(minZ - point.z, 0.0), point.z - maxZ);
        return dx * dx + dy * dy + dz * dz;
    }

    private static List<AABB> findInsideParts(Minecraft client, AABB entityBox) {
        int minX = Mth.floor(entityBox.minX);
        int minY = Mth.floor(entityBox.minY);
        int minZ = Mth.floor(entityBox.minZ);
        int maxX = Mth.floor(Math.nextDown(entityBox.maxX));
        int maxY = Mth.floor(Math.nextDown(entityBox.maxY));
        int maxZ = Mth.floor(Math.nextDown(entityBox.maxZ));
        List<AABB> inside = new ArrayList<>(2);
        BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    position.set(x, y, z);
                    if (!client.level.getBlockState(position).is(Blocks.COBWEB)) continue;
                    AABB cut = intersection(entityBox, new AABB(x, y, z, x + 1.0, y + 1.0, z + 1.0));
                    if (cut != null) inside.add(cut);
                }
            }
        }
        return inside.isEmpty() ? List.of() : inside;
    }

    private static List<AABB> findOutsideParts(Minecraft client, AABB entityBox) {
        int minX = Mth.floor(entityBox.minX);
        int minY = Mth.floor(entityBox.minY);
        int minZ = Mth.floor(entityBox.minZ);
        int maxX = Mth.floor(Math.nextDown(entityBox.maxX));
        int maxY = Mth.floor(Math.nextDown(entityBox.maxY));
        int maxZ = Mth.floor(Math.nextDown(entityBox.maxZ));

        // Fast path: most entities are not inside cobwebs, so avoid all box-splitting allocations.
        List<AABB> cobwebCuts = new ArrayList<>(2);
        BlockPos.MutableBlockPos position = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    position.set(x, y, z);
                    if (!client.level.getBlockState(position).is(Blocks.COBWEB)) continue;

                    AABB cut = intersection(entityBox, new AABB(x, y, z, x + 1.0, y + 1.0, z + 1.0));
                    if (cut != null) cobwebCuts.add(cut);
                }
            }
        }

        if (cobwebCuts.isEmpty()) return List.of(entityBox);

        List<AABB> outside = new ArrayList<>(6);
        outside.add(entityBox);
        for (AABB cut : cobwebCuts) {
            List<AABB> remaining = new ArrayList<>(outside.size() * 3);
            for (AABB piece : outside) remaining.addAll(subtract(piece, cut));
            outside = remaining;
            if (outside.isEmpty()) return List.of();
        }
        return outside;
    }

    private static AABB intersection(AABB a, AABB b) {
        double minX = Math.max(a.minX, b.minX);
        double minY = Math.max(a.minY, b.minY);
        double minZ = Math.max(a.minZ, b.minZ);
        double maxX = Math.min(a.maxX, b.maxX);
        double maxY = Math.min(a.maxY, b.maxY);
        double maxZ = Math.min(a.maxZ, b.maxZ);
        if (maxX <= minX || maxY <= minY || maxZ <= minZ) return null;
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static List<AABB> subtract(AABB source, AABB cut) {
        AABB overlap = intersection(source, cut);
        if (overlap == null) return List.of(source);

        List<AABB> result = new ArrayList<>(6);
        addBox(result, source.minX, source.minY, source.minZ, overlap.minX, source.maxY, source.maxZ);
        addBox(result, overlap.maxX, source.minY, source.minZ, source.maxX, source.maxY, source.maxZ);
        addBox(result, overlap.minX, source.minY, source.minZ, overlap.maxX, overlap.minY, source.maxZ);
        addBox(result, overlap.minX, overlap.maxY, source.minZ, overlap.maxX, source.maxY, source.maxZ);
        addBox(result, overlap.minX, overlap.minY, source.minZ, overlap.maxX, overlap.maxY, overlap.minZ);
        addBox(result, overlap.minX, overlap.minY, overlap.maxZ, overlap.maxX, overlap.maxY, source.maxZ);
        return result;
    }

    private static void addBox(List<AABB> boxes, double minX, double minY, double minZ,
                               double maxX, double maxY, double maxZ) {
        if (maxX - minX > 0.0001 && maxY - minY > 0.0001 && maxZ - minZ > 0.0001) {
            boxes.add(new AABB(minX, minY, minZ, maxX, maxY, maxZ));
        }
    }

    private static void renderStyledBox(Matrix4fc matrix, BufferBuilder buffer,
                                        float minX, float minY, float minZ,
                                        float maxX, float maxY, float maxZ,
                                        float red, float green, float blue, float alpha,
                                        int style, float pulse, float glowIntensity) {
        switch (style) {
            case 1 -> {
                renderFilledBox(matrix, buffer, minX, minY, minZ, maxX, maxY, maxZ,
                        red, green, blue, alpha * 0.14f);
                renderEdgeBars(matrix, buffer, minX, minY, minZ, maxX, maxY, maxZ,
                        red, green, blue, alpha, 0.012f);
            }
            case 2 -> renderEdgeBars(matrix, buffer, minX, minY, minZ, maxX, maxY, maxZ,
                    red, green, blue, alpha, 0.009f);
            case 3 -> {
                renderFilledBox(matrix, buffer, minX, minY, minZ, maxX, maxY, maxZ,
                        red, green, blue, alpha * 0.22f);
                if (glowIntensity > 0.001f) {
                    renderEdgeBars(matrix, buffer, minX, minY, minZ, maxX, maxY, maxZ,
                            red, green, blue, alpha * glowIntensity * pulse * 0.22f, 0.045f);
                    renderEdgeBars(matrix, buffer, minX, minY, minZ, maxX, maxY, maxZ,
                            red, green, blue, alpha * glowIntensity, 0.012f);
                }
            }
            default -> renderFilledBox(matrix, buffer, minX, minY, minZ, maxX, maxY, maxZ,
                    red, green, blue, alpha);
        }
    }

    private static void renderEdgeBars(Matrix4fc matrix, BufferBuilder buffer,
                                       float minX, float minY, float minZ,
                                       float maxX, float maxY, float maxZ,
                                       float red, float green, float blue, float alpha, float thickness) {
        float t = thickness * 0.5f;
        // Four vertical edges.
        renderFilledBox(matrix, buffer, minX - t, minY, minZ - t, minX + t, maxY, minZ + t, red, green, blue, alpha);
        renderFilledBox(matrix, buffer, maxX - t, minY, minZ - t, maxX + t, maxY, minZ + t, red, green, blue, alpha);
        renderFilledBox(matrix, buffer, minX - t, minY, maxZ - t, minX + t, maxY, maxZ + t, red, green, blue, alpha);
        renderFilledBox(matrix, buffer, maxX - t, minY, maxZ - t, maxX + t, maxY, maxZ + t, red, green, blue, alpha);
        // Four edges parallel to X.
        renderFilledBox(matrix, buffer, minX, minY - t, minZ - t, maxX, minY + t, minZ + t, red, green, blue, alpha);
        renderFilledBox(matrix, buffer, minX, maxY - t, minZ - t, maxX, maxY + t, minZ + t, red, green, blue, alpha);
        renderFilledBox(matrix, buffer, minX, minY - t, maxZ - t, maxX, minY + t, maxZ + t, red, green, blue, alpha);
        renderFilledBox(matrix, buffer, minX, maxY - t, maxZ - t, maxX, maxY + t, maxZ + t, red, green, blue, alpha);
        // Four edges parallel to Z.
        renderFilledBox(matrix, buffer, minX - t, minY - t, minZ, minX + t, minY + t, maxZ, red, green, blue, alpha);
        renderFilledBox(matrix, buffer, minX - t, maxY - t, minZ, minX + t, maxY + t, maxZ, red, green, blue, alpha);
        renderFilledBox(matrix, buffer, maxX - t, minY - t, minZ, maxX + t, minY + t, maxZ, red, green, blue, alpha);
        renderFilledBox(matrix, buffer, maxX - t, maxY - t, minZ, maxX + t, maxY + t, maxZ, red, green, blue, alpha);
    }

    private static void renderFilledBox(Matrix4fc matrix, BufferBuilder buffer,
                                        float minX, float minY, float minZ,
                                        float maxX, float maxY, float maxZ,
                                        float red, float green, float blue, float alpha) {
        vertex(buffer, matrix, minX, minY, maxZ, red, green, blue, alpha);
        vertex(buffer, matrix, maxX, minY, maxZ, red, green, blue, alpha);
        vertex(buffer, matrix, maxX, maxY, maxZ, red, green, blue, alpha);
        vertex(buffer, matrix, minX, maxY, maxZ, red, green, blue, alpha);
        vertex(buffer, matrix, maxX, minY, minZ, red, green, blue, alpha);
        vertex(buffer, matrix, minX, minY, minZ, red, green, blue, alpha);
        vertex(buffer, matrix, minX, maxY, minZ, red, green, blue, alpha);
        vertex(buffer, matrix, maxX, maxY, minZ, red, green, blue, alpha);
        vertex(buffer, matrix, minX, minY, minZ, red, green, blue, alpha);
        vertex(buffer, matrix, minX, minY, maxZ, red, green, blue, alpha);
        vertex(buffer, matrix, minX, maxY, maxZ, red, green, blue, alpha);
        vertex(buffer, matrix, minX, maxY, minZ, red, green, blue, alpha);
        vertex(buffer, matrix, maxX, minY, maxZ, red, green, blue, alpha);
        vertex(buffer, matrix, maxX, minY, minZ, red, green, blue, alpha);
        vertex(buffer, matrix, maxX, maxY, minZ, red, green, blue, alpha);
        vertex(buffer, matrix, maxX, maxY, maxZ, red, green, blue, alpha);
        vertex(buffer, matrix, minX, maxY, maxZ, red, green, blue, alpha);
        vertex(buffer, matrix, maxX, maxY, maxZ, red, green, blue, alpha);
        vertex(buffer, matrix, maxX, maxY, minZ, red, green, blue, alpha);
        vertex(buffer, matrix, minX, maxY, minZ, red, green, blue, alpha);
        vertex(buffer, matrix, minX, minY, minZ, red, green, blue, alpha);
        vertex(buffer, matrix, maxX, minY, minZ, red, green, blue, alpha);
        vertex(buffer, matrix, maxX, minY, maxZ, red, green, blue, alpha);
        vertex(buffer, matrix, minX, minY, maxZ, red, green, blue, alpha);
    }

    private static void vertex(BufferBuilder buffer, Matrix4fc matrix,
                               float x, float y, float z,
                               float red, float green, float blue, float alpha) {
        buffer.addVertex(matrix, x, y, z).setColor(red, green, blue, alpha);
    }

    private static void draw(Minecraft client, RenderPipeline pipeline, BufferBuilder builder) {
        MeshData builtBuffer = builder.buildOrThrow();
        MeshData.DrawState drawParameters = builtBuffer.drawState();
        VertexFormat format = drawParameters.format();
        GpuBuffer vertices = upload(drawParameters, format, builtBuffer);
        drawToScreen(client, pipeline, builtBuffer, drawParameters, vertices, format);
        vertexBuffer.rotate();
    }

    private static GpuBuffer upload(MeshData.DrawState drawParameters, VertexFormat format, MeshData builtBuffer) {
        int vertexBufferSize = drawParameters.vertexCount() * format.getVertexSize();

        if (vertexBuffer == null || vertexBuffer.size() < vertexBufferSize) {
            if (vertexBuffer != null) vertexBuffer.close();
            vertexBuffer = new MappableRingBuffer(
                    () -> CobwebHitboxMod.MOD_ID + " hitbox vertex buffer",
                    GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_MAP_WRITE,
                    vertexBufferSize
            );
        }

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        try (GpuBuffer.MappedView mapped = encoder.mapBuffer(
                vertexBuffer.currentBuffer().slice(0, builtBuffer.vertexBuffer().remaining()), false, true)) {
            MemoryUtil.memCopy(builtBuffer.vertexBuffer(), mapped.data());
        }
        return vertexBuffer.currentBuffer();
    }

    private static void drawToScreen(Minecraft client, RenderPipeline pipeline, MeshData builtBuffer,
                                     MeshData.DrawState drawParameters, GpuBuffer vertices, VertexFormat format) {
        GpuBuffer indices;
        VertexFormat.IndexType indexType;

        if (pipeline.getVertexFormatMode() == VertexFormat.Mode.QUADS) {
            builtBuffer.sortQuads(ALLOCATOR, RenderSystem.getProjectionType().vertexSorting());
            indices = pipeline.getVertexFormat().uploadImmediateIndexBuffer(builtBuffer.indexBuffer());
            indexType = builtBuffer.drawState().indexType();
        } else {
            RenderSystem.AutoStorageIndexBuffer shapeBuffer = RenderSystem.getSequentialBuffer(pipeline.getVertexFormatMode());
            indices = shapeBuffer.getBuffer(drawParameters.indexCount());
            indexType = shapeBuffer.type();
        }

        var transforms = RenderSystem.getDynamicUniforms()
                .writeTransform(RenderSystem.getModelViewMatrix(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);

        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> CobwebHitboxMod.MOD_ID + " hitbox overlay",
                client.getMainRenderTarget().getColorTextureView(),
                OptionalInt.empty(),
                client.getMainRenderTarget().getDepthTextureView(),
                OptionalDouble.empty()
        )) {
            pass.setPipeline(pipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.setVertexBuffer(0, vertices);
            pass.setIndexBuffer(indices, indexType);
            pass.drawIndexed(0, 0, drawParameters.indexCount(), 1);
        }

        builtBuffer.close();
    }
}
