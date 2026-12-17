package ru.givler.mbo.client.gui;

import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.PlayState;
import software.bernie.geckolib3.core.controller.AnimationController;
import software.bernie.geckolib3.core.manager.AnimationData;
import software.bernie.geckolib3.core.manager.AnimationFactory;

/** Exercise GeckoLib's first controller allocation without a world, event bus or live NPC. */
final class AnimationWarmup implements IAnimatable {
    private static boolean prepared;
    private final AnimationFactory factory = new AnimationFactory(this);

    static void prepare() {
        if (prepared) return;
        prepared = true;
        new AnimationWarmup().factory.getOrCreateAnimationData(0);
    }

    public AnimationFactory getFactory() { return factory; }

    public void registerControllers(AnimationData data) {
        data.addAnimationController(new AnimationController<AnimationWarmup>(
                this, "movement", 10, event -> PlayState.STOP));
    }
}
