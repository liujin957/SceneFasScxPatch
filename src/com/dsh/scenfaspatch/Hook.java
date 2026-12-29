package com.dsh.scenfaspatch;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

import java.io.BufferedReader;
import java.io.FileReader;
import java.lang.reflect.Field;
import java.util.List;

/**
 * Adds "scx" to Scene (com.omarea.vtools) FAS governor option lists.
 *
 * Target lookup is tolerant across Scene builds: the governor list builder is
 * found by scanning candidate class names and matching the exact method
 * signature that returns the option-list object, and the option list is read
 * through a field declared as java.util.List (the obfuscated field name has
 * changed between releases: qy0.a in 2026.12 Alpha3, j01.a in 2026.12 Alpha8).
 */
public class Hook implements IXposedHookLoadPackage {
    private static final String PKG = "com.omarea.vtools";

    private static final String[][] TARGETS = new String[][]{
        // {builder class, builder method, return type, governor helper class, governor helper method}
        {"a.q1", "b", "a.fz0", "a.jv", "d"},
        {"a.r1", "b", "a.z01", "a.dw", "d"}
    };

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (!PKG.equals(lpparam.packageName)) return;
        final ClassLoader cl = lpparam.classLoader;
        for (String[] t : TARGETS) {
            try {
                hookTarget(cl, t[0], t[1], t[2], t[3], t[4]);
            } catch (Throwable err) {
                XposedBridge.log(err);
            }
        }
    }

    private static void hookTarget(final ClassLoader cl, String clsName, String methodName,
                                   final String returnTypeName, final String helperCls, final String helperMethod) {
        final Class<?> cls;
        try {
            cls = XposedHelpers.findClass(clsName, cl);
        } catch (Throwable notFound) {
            return;
        }
        final Class<?> ret;
        try {
            ret = XposedHelpers.findClass(returnTypeName, cl);
        } catch (Throwable notFound) {
            return;
        }
        // Match the exact static method (cls) -> ret so we never hook an unrelated overload.
        try {
            cls.getDeclaredMethod(methodName, cls);
        } catch (Throwable sigMismatch) {
            return;
        }
        XposedHelpers.findAndHookMethod(cls, methodName, cls, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                try {
                    Object result = param.getResult();
                    if (result == null || !ret.isInstance(result)) return;
                    List<Object> options = findList(result);
                    if (options == null) return;
                    if (options.contains("scx")) return;
                    if (isScxAvailable(cl, helperCls, helperMethod)) {
                        options.add("scx");
                        XposedBridge.log("SceneFasScx: added scx to FAS governor options (" + clsName + "." + methodName + ")");
                    }
                } catch (Throwable t) {
                    XposedBridge.log(t);
                }
            }
        });
    }

    /** Walk the class hierarchy and return the first List-valued field (the option array). */
    private static List<Object> findList(Object obj) {
        for (Class<?> c = obj.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (!List.class.isAssignableFrom(f.getType())) continue;
                try {
                    f.setAccessible(true);
                    Object v = f.get(obj);
                    if (v instanceof List) {
                        @SuppressWarnings("unchecked")
                        List<Object> list = (List<Object>) v;
                        return list;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static boolean isScxAvailable(ClassLoader cl, String helperCls, String helperMethod) {
        try {
            Class<?> helper = XposedHelpers.findClass(helperCls, cl);
            Object arr = XposedHelpers.callStaticMethod(helper, helperMethod);
            if (arr instanceof String[]) {
                for (String g : (String[]) arr) {
                    if ("scx".equals(g)) return true;
                }
            }
        } catch (Throwable ignored) {
        }
        BufferedReader br = null;
        try {
            br = new BufferedReader(new FileReader("/sys/devices/system/cpu/cpu0/cpufreq/scaling_available_governors"));
            String line = br.readLine();
            return line != null && line.contains("scx");
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (br != null) {
                try { br.close(); } catch (Throwable ignored) { }
            }
        }
    }
}
