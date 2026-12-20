package ru.givler.mbo.cutscene;

import cpw.mods.fml.common.Loader;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import org.apache.logging.log4j.LogManager;

/** Read-only compatibility check. No optional mod classes in signatures or static initializers. */
public final class CameraCompat {
    private boolean checked;
    private Field path;

    public boolean busy() {
        return busy(!checked && Loader.isModLoaded("cmdcam"), CameraCompat.class.getClassLoader());
    }

    static Field resolve(boolean loaded, ClassLoader loader) throws ReflectiveOperationException {
        if (!loaded) return null;
        Field field = Class.forName("com.creativemd.cmdcam.CMDCam", false, loader).getField("currentPath");
        if (!Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive())
            throw new NoSuchFieldException("Expected static CMDCam.currentPath reference");
        return field;
    }

    boolean busy(boolean loaded, ClassLoader loader) {
        try {
            if (!checked) {
                checked = true;
                path = resolve(loaded, loader);
            }
            return path != null && path.get(null) != null;
        } catch (ReflectiveOperationException | LinkageError | SecurityException incompatible) {
            path = null;
            LogManager.getLogger("MBO-Cutscenes").warn("CMDCam path detection unavailable", incompatible);
            return false;
        }
    }
}
