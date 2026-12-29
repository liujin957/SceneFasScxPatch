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

public class Hook implements IXposedHookLoadPackage {
    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (!"com.omarea.vtools".equals(lpparam.packageName)) return;
        final ClassLoader cl = lpparam.classLoader;
        try {
            final Class<?> q1 = XposedHelpers.findClass("a.q1", cl);
            XposedHelpers.findAndHookMethod(q1, "b", q1, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    try {
                        Object result = param.getResult();
                        if (result == null) return;
                        Field f = XposedHelpers.findField(result.getClass(), "a");
                        Object value = f.get(result);
                        if (!(value instanceof List)) return;
                        @SuppressWarnings("unchecked")
                        List<Object> options = (List<Object>) value;
                        if (options.contains("scx")) return;
                        if (isScxAvailable(cl)) {
                            options.add("scx");
                            XposedBridge.log("SceneFasScx: added scx to FAS governor options");
                        }
                    } catch (Throwable t) {
                        XposedBridge.log(t);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log(t);
        }
    }

    private static boolean isScxAvailable(ClassLoader cl) {
        try {
            Class<?> jv = XposedHelpers.findClass("a.jv", cl);
            Object arr = XposedHelpers.callStaticMethod(jv, "d");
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
