package ru.givler.mbo.client.gui;

import net.minecraft.client.renderer.Tessellator;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.core.LoadingArt;

/** Sparse particles in the scene's own pixel grid, drawn in one batch behind the mist and UI. */
enum LoadingAtmosphere {
    SNOW(62, 0xe0f6ff, 0x93bbd8),
    PETALS(24, 0xffb7bb, 0xd97790),
    LEAVES(18, 0xffad4e, 0xcf5527),
    RAIN(92, 0xb8dded, 0x83b4cf),
    FIREFLIES(21, 0xffed88, 0xc6ed6b),
    POLLEN(14, 0xffedb5, 0xe9c47f),
    GLINTS(14, 0xfff7db, 0xcae5df),
    SURF(12, 0xf2f5ff, 0xbeebef),
    SEA_LIGHT(18, 0xffedd9, 0xf4b8bb),
    DUST(14, 0xffce89, 0xd39363),
    SPRAY(12, 0xfafaff, 0xb1dbf1),
    SPORES(22, 0x93fff6, 0x7ecfea),
    ARCANE(23, 0xcefaff, 0xb898ff),
    TAINT(20, 0xf88fdb, 0xbd46a1),
    ASH(31, 0xffca64, 0xef6d37),
    CRAB(17, 0xff4f94, 0x89e4dc),
    ARMOR(19, 0xffda79, 0xeb903c);

    private final int count, light, dark;

    LoadingAtmosphere(int count, int light, int dark) {
        this.count = count;
        this.light = light;
        this.dark = dark;
    }

    static LoadingAtmosphere forArt(LoadingArt art) {
        switch (art) {
            case DEEP_OCEAN: return SEA_LIGHT;
            case CANYON: return DUST;
            case COLD_BEACH: return SNOW;
            case SHRUBLAND: return POLLEN;
            case WETLAND: return FIREFLIES;
            case ALPS_FOREST: return SPRAY;
            case WINTER: case FROST_FOREST: case ALPS: case ARCTIC: case ICE_SPIKES: case FROZEN_RIVER: return SNOW;
            case SAKURA: return PETALS;
            case MAPLE: case SEASONAL: case CASTLE: return LEAVES;
            case TEMPERATE_RAINFOREST: return RAIN;
            case BAYOU: case SWAMP: case LUSH_SWAMP: case CAVE_LUSH: case ROOFED_FOREST: return FIREFLIES;
            case LAVENDER: case MEGA_TAIGA: case TAIGA: case SUNFLOWER_PLAINS: case FLOWER_FOREST: return POLLEN;
            case BEACH: return GLINTS;
            case STONE_BEACH: return SURF;
            case MUSHROOM: case FUNGI: case CAVE_MUSHROOM: return SPORES;
            case MAGICAL: case MYSTIC: case EERIE: case CAVE_MAGICAL: case CAVE_EERIE: return ARCANE;
            case TAINT: case CAVE_TAINT: return TAINT;
            case MAGMA: case VOLCANO: case CAVE_VOLCANIC: return ASH;
            case ELDRITCH_CRAB: return CRAB;
            case ELDRITCH_ARMOR: return ARMOR;
            default: return null;
        }
    }

    static void draw(LoadingArt art, double time, float opacity) {
        LoadingAtmosphere effect = forArt(art);
        if (effect == null) return;
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int i = 0; i < effect.count; i++) effect.particle(t, i, time, opacity);
        t.draw();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void particle(Tessellator t, int i, double time, float opacity) {
        double u = (i*.618034 + .13) % 1;
        double phase = (i*.347 + time*(.046 + i%5*.005)) % 1;
        double sway = Math.sin(i+time*.7);
        int x, y, width = 1, height = 1;
        int color = i%3 == 0 ? light : dark;
        switch (this) {
            case PETALS: case LEAVES: case SNOW:
                x = (int)(LoadingArt.WIDTH*((u+time*(this==SNOW ? .009 : .024))%1) + 4*sway);
                y = (int)(LoadingArt.HEIGHT*phase);
                if (this!=SNOW && Math.sin(i+time*2)>0) { width = 2; color = light; }
                break;
            case RAIN:
                x = (int)(LoadingArt.WIDTH*((u+time*.08)%1));
                y = (int)(LoadingArt.HEIGHT*((i*.347+time*(.69+i%4*.05))%1));
                height = 3 + i%4;
                opacity *= .48f;
                break;
            case DUST:
                x = (int)(LoadingArt.WIDTH*phase);
                y = (int)(64 + 68*u + 3*sway);
                opacity *= .55f * (float)Math.sin(phase*Math.PI);
                break;
            case SPRAY:
                // Mist rising at the two waterfall landings.
                x = (int)((i%2==0 ? 69 : 82) + (u-.5)*(10+22*phase) + 2*sway);
                y = (int)((i%2==0 ? 93 : 141) - 13*phase);
                opacity *= .8f * (float)Math.sin(phase*Math.PI);
                break;
            case SEA_LIGHT:
                x = (int)(12 + 296*u + 2*sway);
                y = (int)(32 + 5*((i*.347)%1));
                width = 1 + i%4;
                opacity *= .8f * (float)Math.max(0, Math.sin(i*3+time*2.3));
                break;
            case POLLEN:
                x = (int)(LoadingArt.WIDTH*((u+time*.012)%1) + 3*sway);
                y = (int)(123 - 60*phase + 3*Math.cos(i+time));
                opacity *= .65f * (float)Math.sin(phase*Math.PI);
                break;
            case GLINTS: case SURF:
                // The breakers are left of the lighthouse, the calm water right of the wreck.
                x = (int)((this==SURF ? 39 + 105*u : 169 + 146*u) + 2*sway);
                y = (int)(this==SURF ? 83 + 14*((i*.347)%1) : 89 + (7+14*u)*((i*.347)%1));
                width = 1 + i%3;
                opacity *= .8f * (float)Math.max(0, Math.sin(i*3+time*2.3));
                break;
            case FIREFLIES:
                x = (int)(LoadingArt.WIDTH*u + 7*sway);
                y = (int)(70 + 56*((i*.347)%1) + 6*Math.cos(i+time*.9));
                opacity *= .55f + .45f*(float)Math.sin(i*3+time*2);
                break;
            default:
                // Keep the sparks near the crystal and the spores in the open corridor.
                x = (int)(6*sway + (this==ARMOR ? 228+86*u : this==CRAB ? 12+127*u : LoadingArt.WIDTH*u));
                y = (int)((this==ARMOR ? 91 : 153) - (this==ARMOR ? 79 : 140)*phase);
                opacity *= (float)(Math.sin(phase*Math.PI)*(.67+.3*sway));
        }
        t.setColorRGBA_I(color, (int)(255*opacity));
        int skew = this==RAIN ? 1 : 0;
        t.addVertex(x,y,0); t.addVertex(x+skew,y+height,0);
        t.addVertex(x+skew+width,y+height,0); t.addVertex(x+width,y,0);
    }
}
