package com.weirdhorror.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.weirdhorror.WeirdHorror;
import com.weirdhorror.entity.KillerMushroom;
import com.weirdhorror.entity.WeirdMob;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public class MeshRenderer<T extends WeirdMob> extends EntityRenderer<T> {
    private final String name;
    private final ResourceLocation texture;

    public MeshRenderer(EntityRendererProvider.Context context, String name, float shadow) {
        super(context);
        this.name = name;
        this.texture = new ResourceLocation(WeirdHorror.ID, "textures/entity/" + name + ".png");
        this.shadowRadius = shadow;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) { return texture; }

    @Override
    public void render(T mob, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        Mesh mesh = Mesh.get(name);
        float now = mob.tickCount + partial;

        // pick the animation: death beats actions, actions beat idle / movement
        String clipName;
        float seconds;
        boolean loop = false;
        if (mob.deathTime > 0) {
            clipName = mob.deathClip();
            seconds = (mob.deathTime + partial) / 20F;
        } else if (!mob.clientClip.isEmpty()) {
            clipName = mob.clientClip;
            seconds = (now - mob.clientClipStart) / 20F;
        } else {
            clipName = mob.loopClip(mob.walkAnimation.speed(partial) > 0.08F);
            seconds = now / 20F;
            loop = true;
        }
        Mesh.Clip clip = mesh.clips.get(clipName);
        if (clip == null) return;

        float[] pos = new float[mesh.positions.length];
        mesh.skin(clip, seconds, loop, pos);
        float[] normals = normals(mesh, pos);

        stack.pushPose();
        if (mob instanceof KillerMushroom && "FungusMimic".equals(clipName)) {
            // rise out of the ground over the first two seconds
            stack.translate(0, -1.6F * Math.max(0, 1 - seconds / 2F), 0);
        }
        stack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, mob.yBodyRotO, mob.yBodyRot)));
        Matrix4f m = stack.last().pose();
        Matrix3f n = stack.last().normal();
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        int overlay = OverlayTexture.pack(0, mob.hurtTime > 0);
        for (int c = 0; c < mesh.corners.length; c += 3) {
            // entity buffers draw quads, so the last corner is repeated
            for (int i = 0; i < 4; i++) {
                int corner = c + Math.min(i, 2);
                int v = mesh.corners[corner] * 3;
                out.vertex(m, pos[v], pos[v + 1], pos[v + 2])
                        .color(255, 255, 255, 255)
                        .uv(mesh.uvs[corner * 2], mesh.uvs[corner * 2 + 1])
                        .overlayCoords(overlay)
                        .uv2(light)
                        .normal(n, normals[v], normals[v + 1], normals[v + 2])
                        .endVertex();
            }
        }
        stack.popPose();
        super.render(mob, yaw, partial, stack, buffers, light);
    }

    private static float[] normals(Mesh mesh, float[] p) {
        float[] n = new float[p.length];
        for (int c = 0; c < mesh.corners.length; c += 3) {
            int a = mesh.corners[c] * 3, b = mesh.corners[c + 1] * 3, d = mesh.corners[c + 2] * 3;
            float ux = p[b] - p[a], uy = p[b + 1] - p[a + 1], uz = p[b + 2] - p[a + 2];
            float vx = p[d] - p[a], vy = p[d + 1] - p[a + 1], vz = p[d + 2] - p[a + 2];
            float x = uy * vz - uz * vy, y = uz * vx - ux * vz, z = ux * vy - uy * vx;
            for (int i : new int[]{a, b, d}) {
                n[i] += x;
                n[i + 1] += y;
                n[i + 2] += z;
            }
        }
        for (int i = 0; i < n.length; i += 3) {
            float len = Mth.sqrt(n[i] * n[i] + n[i + 1] * n[i + 1] + n[i + 2] * n[i + 2]);
            if (len > 0) {
                n[i] /= len;
                n[i + 1] /= len;
                n[i + 2] /= len;
            }
        }
        return n;
    }
}
