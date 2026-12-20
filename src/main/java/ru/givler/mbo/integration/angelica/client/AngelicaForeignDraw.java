package ru.givler.mbo.integration.angelica.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Scope a mirror capture outside the Iris world framebuffer and Angelica's outer entity batch. */
public final class AngelicaForeignDraw implements AutoCloseable {
    private static final Access ACCESS = Access.find();
    private final Object pipeline;

    private AngelicaForeignDraw(Object pipeline) {
        this.pipeline = pipeline;
    }

    public static boolean available() { return ACCESS != null; }

    public static boolean isShadowPass() {
        return available() && Boolean.TRUE.equals(invoke(ACCESS.shadow, null));
    }

    public static AngelicaForeignDraw begin(boolean irisPass) {
        if (!available()) return null;
        Object pipeline = null;
        if (irisPass) {
            Object manager = invoke(ACCESS.pipelineManager, null);
            Object current = invoke(ACCESS.pipeline, manager);
            if (ACCESS.deferredPipeline.isInstance(current)
                    && Boolean.TRUE.equals(invoke(ACCESS.overridesShaders, current))) pipeline = current;
        }
        // Entity batching can remain enabled without a shader pack. Keep
        // reflected models out of the main camera's deferred batch in both cases.
        invoke(ACCESS.flush, null);
        if (pipeline != null) invoke(ACCESS.mainBound, pipeline, false);
        invoke(ACCESS.beginForeign, null);
        invoke(ACCESS.beginIsolated, null, ACCESS.denied, drawCalls());
        return new AngelicaForeignDraw(pipeline);
    }

    @Override
    public void close() {
        try {
            invoke(ACCESS.endIsolated, null, ACCESS.denied, drawCalls());
        } finally {
            try {
                invoke(ACCESS.endForeign, null);
            } finally {
                if (pipeline != null) {
                    invoke(ACCESS.mainBound, pipeline, true);
                    invoke(ACCESS.rebind, pipeline);
                }
            }
        }
    }

    private static long drawCalls() {
        try {
            return ACCESS.drawCalls.getLong(null);
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException("Cannot read Angelica draw count", failure);
        }
    }

    private static Object invoke(Method method, Object receiver, Object... args) {
        try {
            return method.invoke(receiver, args);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot change Angelica mirror capture state", failure);
        }
    }

    private static final class Access {
        final Class<?> deferredPipeline;
        final Method shadow, pipelineManager, pipeline, overridesShaders, mainBound, rebind;
        final Method flush, beginForeign, endForeign, beginIsolated, endIsolated;
        final Field drawCalls;
        final byte denied;

        private Access() throws ReflectiveOperationException {
            deferredPipeline = type("net.coderbot.iris.pipeline.DeferredWorldRenderingPipeline");
            pipelineManager = type("net.coderbot.iris.Iris").getMethod("getPipelineManager");
            pipeline = pipelineManager.getReturnType().getMethod("getPipelineNullable");
            overridesShaders = deferredPipeline.getMethod("shouldOverrideShaders");
            mainBound = deferredPipeline.getMethod("setIsMainBound", boolean.class);
            rebind = deferredPipeline.getMethod("rebindCurrentPass");
            shadow = type("net.coderbot.iris.shadows.ShadowRenderingState").getMethod("areShadowsCurrentlyBeingRendered");
            flush = type("com.gtnewhorizons.angelica.glsm.hooks.BatchStateGuard").getMethod("beforeChange");
            Class<?> state = type("com.gtnewhorizons.angelica.glsm.GLStateManager");
            beginForeign = state.getMethod("beginForeignDraw");
            endForeign = state.getMethod("endForeignDraw");
            Class<?> eligibility = type("com.gtnewhorizons.angelica.rendering.tesr.BatchEligibility");
            beginIsolated = eligibility.getMethod("beginIsolated", byte.class, long.class);
            endIsolated = eligibility.getMethod("endIsolated", byte.class, long.class);
            denied = eligibility.getField("DENIED").getByte(null);
            drawCalls = type("com.gtnewhorizons.angelica.glsm.GLSMDraws").getField("drawCalls");
        }

        static Access find() {
            try {
                return new Access();
            } catch (ReflectiveOperationException | LinkageError absent) {
                return null;
            }
        }

        private static Class<?> type(String name) throws ClassNotFoundException {
            return Class.forName(name, false, AngelicaForeignDraw.class.getClassLoader());
        }
    }
}
