package ru.givler.mbo.integration.angelica.client;

import java.lang.reflect.Method;
import ru.givler.mbo.client.render.ShaderPackState;

/**
 * Runs immediate Tessellator geometry inside Iris' block-entity phase.
 * Drawn from inside Angelica's terrain pass, such geometry would otherwise use the
 * gbuffers_terrain program, which expects Celeritas chunk vertices (renders white).
 */
public final class AngelicaBlockEntityPhase {
  private static final Method BEGIN, END;
  static {
    Method begin = null, end = null;
    try {
      Class<?> programs = Class.forName("net.coderbot.iris.layer.GbufferPrograms", false, AngelicaBlockEntityPhase.class.getClassLoader());
      begin = programs.getMethod("beginBlockEntities");
      end = programs.getMethod("endBlockEntities");
    } catch (ReflectiveOperationException | LinkageError absent) {
      begin = end = null;
    }
    BEGIN = begin; END = end;
  }
  private AngelicaBlockEntityPhase() {}

  /** @return true if the phase was entered and {@link #end()} must be called. */
  public static boolean begin() {
    if (BEGIN == null || !ShaderPackState.isActive()) return false;
    try {
      BEGIN.invoke(null);
      return true;
    } catch (ReflectiveOperationException failure) {
      throw new IllegalStateException("Cannot enter Iris block-entity phase", failure);
    }
  }

  public static void end() {
    try {
      END.invoke(null);
    } catch (ReflectiveOperationException failure) {
      throw new IllegalStateException("Cannot leave Iris block-entity phase", failure);
    }
  }
}
