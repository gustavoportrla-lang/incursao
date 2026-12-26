package br.com.incursions.client;

import br.com.incursions.IncursionsMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Desenha a segunda Terra como uma esfera distante que cresce no céu. */
public class SecondEarthRenderer extends EntityRenderer<SecondEarthEntity, EntityRenderState> {
    private static final ResourceLocation TEXTURE = IncursionsMod.id("textures/environment/second_earth.png");
    private static final int STACKS = 20, SLICES = 32;

    public SecondEarthRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override public EntityRenderState createRenderState() { return new EntityRenderState(); }

    @Override
    public boolean shouldRender(SecondEarthEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(EntityRenderState state, PoseStack pose, MultiBufferSource buffers, int light) {
        float p = ClientState.shownProgress;
        if (p <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
        double distance = Math.max(64, mc.options.getEffectiveRenderDistance() * 16 * 0.8);
        double yaw = Math.toRadians(ClientState.azimuth);
        double pitch = Math.toRadians(35 + 20 * p);
        float radius = (float) (distance * (0.03 + 0.55 * p * p));

        pose.pushPose();
        pose.translate(camera.x - state.x + Math.cos(pitch) * Math.cos(yaw) * distance,
                camera.y - state.y + Math.sin(pitch) * distance,
                camera.z - state.z + Math.cos(pitch) * Math.sin(yaw) * distance);
        pose.mulPose(Axis.ZP.rotationDegrees(23));
        pose.mulPose(Axis.YP.rotationDegrees(state.ageInTicks * 0.05F));
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        for (int i = 0; i < STACKS; i++) {
            for (int j = 0; j < SLICES; j++) {
                vertex(out, pose.last(), radius, i, j);
                vertex(out, pose.last(), radius, i + 1, j);
                vertex(out, pose.last(), radius, i + 1, j + 1);
                vertex(out, pose.last(), radius, i, j + 1);
            }
        }
        pose.popPose();
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float r, int i, int j) {
        float u = j / (float) SLICES, v = i / (float) STACKS;
        double theta = v * Math.PI, phi = u * Math.PI * 2;
        float x = (float) (Math.sin(theta) * Math.cos(phi));
        float y = (float) Math.cos(theta);
        float z = (float) (Math.sin(theta) * Math.sin(phi));
        out.addVertex(pose, x * r, y * r, z * r)
                .setColor(255, 255, 255, 235)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(0xF000F0)
                .setNormal(pose, x, y, z);
    }
}
