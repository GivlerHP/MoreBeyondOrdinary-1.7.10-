package ru.givler.mbo.block.model;

public final class FlatModelSmoke {
    public static void check() {
        for (int facing=0;facing<4;facing++) {
            double[][] parts=ModelParts.rotate(new double[][]{{0,0,.25, 1,0,0, 0,1,0, 0,0,0}},facing,0);
            double[][] inverse=ModelParts.inverses(parts);
            float[] outline=ModelParts.outline(parts);
            if (outline.length!=24) throw new AssertionError("Expected exactly four edges");
            int axis=(facing&1)==0?2:0;
            double plane=parts[0][axis];
            for(int i=axis;i<outline.length;i+=3)
                if(outline[i]!=plane) throw new AssertionError("Thick outline");
            for(int sign:new int[]{-1,1}) {
                double x=axis==0?sign:0,z=axis==2?sign:0;
                double[] hit=ModelParts.rayTrace(parts,inverse,.5+x,.5,.5+z,.5-x,.5,.5-z);
                if(hit==null || hit[axis+1]!=plane || hit[4]!=(axis==0?4:2)+(sign>0?1:0))
                    throw new AssertionError("Incorrect flat hit from "+sign+" facing "+facing);
            }
            if (ModelParts.rayTrace(parts,inverse,parts[0][0],-1,parts[0][2],parts[0][0],2,parts[0][2])!=null)
                throw new AssertionError("Parallel ray hits invisible edge");
        }
        double[][] tilted={{0,0,0, .5,0,.5, 0,1,0, 0,0,0}};
        double[][] inv=ModelParts.inverses(tilted);
        double[] hit=ModelParts.rayTrace(tilted,inv,.25,.5,1,.25,.5,-1);
        if(hit==null || Math.abs(hit[3]-.25)>1e-9 ||
                ModelParts.rayTrace(tilted,inv,.25,.5,1,.25,.5,.251)!=null)
            throw new AssertionError("Tilted plane acquired thickness");
        for (String name:new String[]{"alchemical_flag","drawing","hay"}) {
            double[][] parts=ModelHitboxes.parts(name,name.equals("drawing")?"drawing1":name);
            if (parts==null || ModelParts.outline(parts).length==0) throw new AssertionError("Missing flat "+name);
        }
        for (String name:new String[]{"bow","rulers","basket_of_apples","horn"}) {
            boolean flat=false;
            for (double[] p:ModelHitboxes.parts(name))
                for (int i=3;i<12;i+=3) if (p[i]==0 && p[i+1]==0 && p[i+2]==0) flat=true;
            if (!flat) throw new AssertionError("Missing reverse-side texture on "+name);
        }
        System.out.println("Flat selection: front/back, rotations, oblique, parallel, outline and plane-only models OK");
    }
}
