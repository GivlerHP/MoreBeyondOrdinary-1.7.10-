package ru.givler.mbo.integration.angelica.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import ru.givler.mbo.client.lighting.ColoredLightShaderBridge;

/** Registers an Iris-managed texture unit only for programs that opt into MBO RGB. */
public final class AngelicaRgbSampler {
  private static final String NAME="mboLightVolume";
  private AngelicaRgbSampler() {}

  public static void registerRgbSampler(Object builder) {
    try {
      if (!Boolean.TRUE.equals(builder.getClass().getMethod("hasSampler",String.class).invoke(builder,NAME))) return;
      Class<?> type=Class.forName("com.gtnewhorizons.angelica.glsm.texture.TextureType");
      Object texture3d=type.getField("TEXTURE_3D").get(null);
      builder.getClass().getMethod("addDynamicSampler",type,IntSupplier.class,Supplier.class,String[].class)
          .invoke(builder,texture3d,(IntSupplier) AngelicaRgbSampler::currentTexture,null,new String[]{NAME});
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("Cannot register MBO RGB sampler with Angelica",e);
    }
  }

  private static int currentTexture() {
    try {
      Object camera=Camera.POSITION.invoke(Camera.STATE);
      return ColoredLightShaderBridge.useManagedSampler(Camera.X.getDouble(camera),
          Camera.Y.getDouble(camera),Camera.Z.getDouble(camera));
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("Cannot read Angelica camera position",e);
    }
  }

  private static final class Camera {
    static final Object STATE;
    static final Method POSITION;
    static final Field X,Y,Z;
    static {
      try {
        Class<?> rendering=Class.forName("com.gtnewhorizons.angelica.rendering.RenderingState");
        STATE=rendering.getField("INSTANCE").get(null);
        POSITION=rendering.getMethod("getCameraPosition");
        Class<?> vector=POSITION.getReturnType();
        X=vector.getField("x");Y=vector.getField("y");Z=vector.getField("z");
      } catch (ReflectiveOperationException e) {
        throw new IllegalStateException("Cannot bind Angelica camera API",e);
      }
    }
  }
}
