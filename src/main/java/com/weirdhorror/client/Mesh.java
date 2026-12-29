package com.weirdhorror.client;

import com.weirdhorror.WeirdHorror;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Skinned model converted from the FBX files: vertices, triangles and per-frame bone matrices. */
public class Mesh {
    public static final class Clip {
        public float fps;
        public int frames;
        public float[] matrices;   // frames * bones * 12 (3x4, row major)
    }

    private static final Map<String, Mesh> CACHE = new HashMap<>();

    float[] positions;   // x,y,z
    int[] boneIds;       // 4 per vertex
    float[] weights;     // 4 per vertex
    int[] corners;       // vertex index of each triangle corner
    float[] uvs;         // u,v of each triangle corner
    int bones;
    final Map<String, Clip> clips = new HashMap<>();

    public static Mesh get(String name) {
        return CACHE.computeIfAbsent(name, Mesh::load);
    }

    private static Mesh load(String name) {
        ResourceLocation id = new ResourceLocation(WeirdHorror.ID, "meshes/" + name + ".bin");
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(
                new GZIPInputStream(Minecraft.getInstance().getResourceManager().open(id))))) {
            if (in.readInt() != 0x57484D31) throw new IOException("bad mesh header");
            Mesh m = new Mesh();
            int verts = in.readInt(), count = in.readInt();
            m.bones = in.readInt();
            int clipCount = in.readInt();
            m.positions = new float[verts * 3];
            m.boneIds = new int[verts * 4];
            m.weights = new float[verts * 4];
            for (int v = 0; v < verts; v++) {
                for (int i = 0; i < 3; i++) m.positions[v * 3 + i] = in.readFloat();
                for (int i = 0; i < 4; i++) m.boneIds[v * 4 + i] = in.readUnsignedByte();
                for (int i = 0; i < 4; i++) m.weights[v * 4 + i] = in.readFloat();
            }
            m.corners = new int[count];
            m.uvs = new float[count * 2];
            for (int c = 0; c < count; c++) {
                m.corners[c] = in.readInt();
                m.uvs[c * 2] = in.readFloat();
                m.uvs[c * 2 + 1] = in.readFloat();
            }
            for (int k = 0; k < clipCount; k++) {
                String clipName = in.readUTF();
                Clip clip = new Clip();
                clip.fps = in.readFloat();
                clip.frames = in.readInt();
                clip.matrices = new float[clip.frames * m.bones * 12];
                for (int i = 0; i < clip.matrices.length; i++) clip.matrices[i] = in.readFloat();
                m.clips.put(clipName, clip);
            }
            return m;
        } catch (IOException e) {
            throw new IllegalStateException("Could not load " + id, e);
        }
    }

    /** Writes the posed vertex positions for this time into out. */
    void skin(Clip clip, float seconds, boolean loop, float[] out) {
        float f = Math.max(0, seconds * clip.fps);
        f = loop ? f % clip.frames : Math.min(f, clip.frames - 1);
        int a = (int) f;
        int b = loop ? (a + 1) % clip.frames : Math.min(a + 1, clip.frames - 1);
        float t = f - a;
        float[] pose = new float[bones * 12];
        for (int i = 0; i < pose.length; i++) {
            float va = clip.matrices[a * bones * 12 + i];
            pose[i] = va + (clip.matrices[b * bones * 12 + i] - va) * t;
        }
        for (int v = 0; v < positions.length / 3; v++) {
            float x = positions[v * 3], y = positions[v * 3 + 1], z = positions[v * 3 + 2];
            float ox = 0, oy = 0, oz = 0;
            for (int k = 0; k < 4; k++) {
                float w = weights[v * 4 + k];
                if (w == 0) continue;
                int o = boneIds[v * 4 + k] * 12;
                ox += w * (pose[o] * x + pose[o + 1] * y + pose[o + 2] * z + pose[o + 3]);
                oy += w * (pose[o + 4] * x + pose[o + 5] * y + pose[o + 6] * z + pose[o + 7]);
                oz += w * (pose[o + 8] * x + pose[o + 9] * y + pose[o + 10] * z + pose[o + 11]);
            }
            out[v * 3] = ox;
            out[v * 3 + 1] = oy;
            out[v * 3 + 2] = oz;
        }
    }
}
