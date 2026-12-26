package com.legkick;

import net.minecraft.world.entity.Entity;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Entity Model Features (паки вроде Fresh Animations): на время удара возвращаем обычную модель.
 *  Всё через reflection, чтобы мод работал и без EMF. */
public class EmfCompat {
    private static final String API = "traben.entity_model_features.EMFAnimationApi";

    public static void lock(Entity e) {
        if (!call("lockEntityToVanillaModel", e)) call("pauseAllCustomAnimationsForEntity", e);
    }

    public static void unlock(Entity e) {
        if (!call("unlockEntityToVanillaModel", e)) call("resumeAllCustomAnimationsForEntity", e);
    }

    private static boolean call(String name, Entity e) {
        try {
            for (Method m : Class.forName(API).getMethods()) {
                if (m.getName().equals(name) && Modifier.isStatic(m.getModifiers())
                        && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(e)) {
                    m.invoke(null, e);
                    return true;
                }
            }
        } catch (Throwable ignored) {
            // EMF не установлен или у него другая версия
        }
        return false;
    }
}
