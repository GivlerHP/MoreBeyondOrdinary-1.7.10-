package ru.givler.mbo.client.sound;

public final class UnderwaterAudioSmoke {
    public static void check() {
        int ticks=0;
        for(int i=0;i<40;i++) ticks=UnderwaterAmbience.fade(ticks,true);
        if(ticks!=40 || UnderwaterAmbience.fade(ticks,true)!=40) throw new AssertionError("Fade in");
        for(int i=0;i<20;i++) ticks=UnderwaterAmbience.fade(ticks,false);
        if(ticks!=0) throw new AssertionError("Fade out");
        int normal=0, rare=0, ultra=0;
        for(int i=0;i<10000;i++) {
            String event=UnderwaterAmbience.addition((i+.5F)/10000);
            if ("loop.additions".equals(event)) normal++;
            if ("loop.additions.rare".equals(event)) rare++;
            if ("loop.additions.ultra_rare".equals(event)) ultra++;
        }
        if(normal!=90 || rare!=9 || ultra!=1) throw new AssertionError("Underwater sound probabilities");
    }
}
