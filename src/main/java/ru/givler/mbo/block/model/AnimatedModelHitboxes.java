package ru.givler.mbo.block.model;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

/** Shared linear Gecko rotation tracks. Physics uses whole ticks, rendering interpolates. */
public final class AnimatedModelHitboxes {
    private static final float[][] EMPTY = new float[0][];
    private final String model, clip, texture;
    private final float offset;
    private final float[][] fixed;
    private final Consumer<JsonArray> prepare;
    private volatile Data data;

    public AnimatedModelHitboxes(String model,String clip,float offset,float[][] fixed,Consumer<JsonArray> prepare,String texture) {
        this.texture=texture;
        this.model=model;
        this.clip=clip;
        this.offset=offset;
        this.fixed=fixed;
        this.prepare=prepare;
    }

    private static JsonObject read(String path) {
        try (InputStream in=AnimatedModelHitboxes.class.getResourceAsStream("/assets/mbo/"+path)) {
            if (in==null) throw new IllegalStateException(path);
            return new JsonParser().parse(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException ex) {
            throw new IllegalStateException(path,ex);
        }
    }

    private static final class Track {
        final String name;
        final JsonObject bone;
        final TreeMap<Float,float[]> keys=new TreeMap<>();
        Track(JsonObject bone,JsonObject rotation) {
            this.bone=bone;
            name=bone.get("name").getAsString();
            for (Map.Entry<String,JsonElement> key:rotation.entrySet()) {
                JsonArray v=key.getValue().getAsJsonArray();
                keys.put(Float.parseFloat(key.getKey())*20,new float[]{
                    v.get(0).getAsFloat(),v.get(1).getAsFloat(),v.get(2).getAsFloat()});
            }
        }
        float angle(float tick,int axis) {
            Map.Entry<Float,float[]> a=keys.floorEntry(tick), b=keys.higherEntry(tick);
            if (a==null) return keys.firstEntry().getValue()[axis];
            float start=a.getValue()[axis];
            if (b==null) return start;
            return start+(b.getValue()[axis]-start)*(tick-a.getKey())/(b.getKey()-a.getKey());
        }
    }

    private final class Data {
        final JsonArray bones;
        final ModelHitboxes.Texture atlas;
        final List<Track> tracks=new ArrayList<>();
        final int ticks;
        final ModelHitboxes.Shape[] frames;
        final Pose[][] poses;
        Data() {
            JsonObject action=read("animations/"+model+".animation.json").getAsJsonObject("animations").getAsJsonObject(clip);
            ticks=Math.round(action.get("animation_length").getAsFloat()*20);
            frames=new ModelHitboxes.Shape[ticks+1];
            poses=new Pose[ticks+1][4];
            String local=ru.givler.mbo.client.model.decormodels.DecorResourcePaths.localName(model);
            JsonObject geo=read("geo/"+local+".geo.json").getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            bones=geo.getAsJsonArray("bones");
            // A null texture selects whole panels, including gaps painted into their UVs.
            atlas=texture==null ? null : ModelHitboxes.Texture.load(texture,geo.getAsJsonObject("description"));
            for (JsonElement element:bones) {
                JsonObject bone=element.getAsJsonObject();
                JsonObject track=action.getAsJsonObject("bones").getAsJsonObject(bone.get("name").getAsString());
                if (track!=null && track.has("rotation")) tracks.add(new Track(bone,track.getAsJsonObject("rotation")));
            }
            if (tracks.isEmpty()) throw new IllegalStateException("Missing rotation tracks for "+clip);
        }

        synchronized Pose pose(int tick,int facing) {
            if (frames[tick]==null) {
                for (Track track:tracks) {
                    JsonArray rotation=new JsonArray();
                    for (int i=0;i<3;i++) rotation.add(new JsonPrimitive(track.angle(tick,i)));
                    track.bone.add("rotation",rotation);
                }
                // Animation-specific collision proxies must never change the selectable mesh.
                ModelHitboxes.Shape visible=ModelHitboxes.shape(bones,0,atlas);
                if (prepare==null) frames[tick]=visible;
                else {
                    JsonArray physics=new JsonParser().parse(bones.toString()).getAsJsonArray();
                    prepare.accept(physics);
                    frames[tick]=new ModelHitboxes.Shape(ModelHitboxes.shape(physics,0,null).boxes,visible.parts);
                }
            }
            if (poses[tick][facing]==null) poses[tick][facing]=new Pose(frames[tick],facing,offset,fixed);
            return poses[tick][facing];
        }
    }

    private Data data() {
        Data result=data;
        if (result==null) synchronized(this) {
            if (data==null) data=new Data();
            result=data;
        }
        return result;
    }

    public int ticks() { return data().ticks; }
    public Pose pose(int tick,int facing) { return data().pose(Math.max(0,Math.min(tick,ticks())),facing&3); }

    // Keep visibility cached per tick. Move each visible edge with its own cube between ticks.
    public float[] outline(float time,int facing) {
        int tick=(int)time;
        Pose from=pose(tick,facing);
        float[] lines=from.outline();
        if (tick>=ticks() || time<=tick) return lines;
        Pose to=pose(tick+1,facing);
        if (from.parts.length!=to.parts.length) return lines;
        float[] result=lines.clone();
        for (int i=0;i<lines.length;i+=3) {
            int part=from.owners.get(i/6);
            double[] a=from.parts[part], b=to.parts[part], inv=from.inverse[part];
            double x=lines[i]-a[0], y=lines[i+1]-a[1], z=lines[i+2]-a[2];
            double u=inv[0]*x+inv[1]*y+inv[2]*z;
            double v=inv[3]*x+inv[4]*y+inv[5]*z;
            double w=inv[6]*x+inv[7]*y+inv[8]*z;
            for (int k=0;k<3;k++) {
                double end=b[k]+u*b[k+3]+v*b[k+6]+w*b[k+9];
                result[i+k]+=(end-lines[i+k])*(time-tick);
            }
        }
        return result;
    }

    public interface Rotation {
        void set(String name,float x,float y,float z);
    }

    public void sample(float tick,Rotation target) {
        for (Track track:data().tracks) target.set(track.name,
                (float)Math.toRadians(-track.angle(tick,0)),(float)Math.toRadians(-track.angle(tick,1)),
                (float)Math.toRadians(track.angle(tick,2)));
    }

    public static final class Pose {
        private final Map<String,float[][]> cells;
        private final double[][] parts,inverse;
        public final float[] bounds;
        private float[] outline;
        private final List<Integer> owners=new ArrayList<>();

        private Pose(ModelHitboxes.Shape shape,int facing,float offset,float[][] fixed) {
            float[][] boxes=new float[shape.boxes.length+fixed.length][];
            for (int i=0;i<fixed.length;i++) {
                float[] b=fixed[i];
                boxes[shape.boxes.length+i]=turn(b,facing,0);
            }
            for (int i=0;i<shape.boxes.length;i++) boxes[i]=turn(shape.boxes[i],facing,offset);
            parts=ModelParts.rotate(shape.parts,facing,offset);
            inverse=ModelParts.inverses(parts);
            cells=CollisionShapeParts.cells(boxes);
            bounds=CollisionShapeParts.envelope(boxes(0,0,0));
        }

        private static float[] turn(float[] b,int facing,float offset) {
            float[] r=b.clone();
            r[1]+=offset;
            r[4]+=offset;
            for (int i=0;i<facing;i++) r=new float[]{1-r[5],r[1],r[0],1-r[2],r[4],r[3]};
            return r;
        }

        public float[][] boxes(int dx,int dy,int dz) {
            return cells.getOrDefault(dx+","+dy+","+dz,EMPTY);
        }
        public synchronized float[] outline() {
            if (outline==null) outline=ModelParts.outline(parts,owners);
            return outline;
        }
        public MovingObjectPosition trace(int x,int y,int z,int cx,int cy,int cz,Vec3 start,Vec3 end,double lift) {
            double[] h=ModelParts.rayTrace(parts,inverse,start.xCoord-x,start.yCoord-y-lift,start.zCoord-z,
                    end.xCoord-x,end.yCoord-y-lift,end.zCoord-z);
            if (h==null) return null;
            double hx=x+h[1],hy=y+h[2]+lift,hz=z+h[3];
            if (hx<cx-.0001 || hx>cx+1.0001 || hy<cy-.0001 || hy>cy+1.0001+lift || hz<cz-.0001 || hz>cz+1.0001) return null;
            return new MovingObjectPosition(cx,cy,cz,(int)h[4],Vec3.createVectorHelper(hx,hy,hz));
        }
    }
}
