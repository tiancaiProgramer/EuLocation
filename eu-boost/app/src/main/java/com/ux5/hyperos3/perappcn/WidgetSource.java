package com.ux5.hyperos3.perappcn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicBoolean;
import io.github.libxposed.api.XposedInterface;

/** Loaded only after the PersonalAssistant path, SDK and digest checks. */
final class WidgetSource {
    private static final String TAG = "EUBoostWidgets";
    private static final String FILE = "eu_boost_widget_source";
    private static final String KEY = "eu_boost_cn_widgets";
    private final AtomicBoolean reported = new AtomicBoolean();
    private volatile SharedPreferences prefs;
    private volatile boolean ready;

    void install(Main owner, ClassLoader loader) {
        try {
            Class<?> app = Class.forName("com.miui.personalassistant.PAApplication", false, loader);
            Class<?> request = Class.forName("okhttp3.v", false, loader);
            Class<?> url = Class.forName("okhttp3.q", false, loader);
            Field address = HookSupport.field(request, "b");
            if (address.getType() != url) throw new NoSuchFieldException("url");
            Class<?> manager = Class.forName("eu.xiaomi.personalassistant.InterceptManager", false, loader);
            Method map = manager.getDeclaredMethod("a", request);
            if (map.getReturnType() != request) throw new NoSuchMethodException("map");
            Class<?> fragment = Class.forName("com.miui.personalassistant.settings.PASettingFragment", false, loader);
            Method menu = fragment.getDeclaredMethod("onViewCreated", View.class, Bundle.class);
            Method create = app.getDeclaredMethod("onCreate");
            owner.deoptimize(map);
            owner.hook(map).setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE).intercept(chain -> {
                Object original = chain.getArg(0);
                Object mapped = chain.proceed();
                try {
                    if (ready && original != null && mapped != null && mapped != original && useChina()
                            && WidgetRoutes.matches(String.valueOf(address.get(original)), String.valueOf(address.get(mapped)))) {
                        if (reported.compareAndSet(false, true)) Log.i(TAG, "Native widget route active");
                        return original;
                    }
                } catch (Throwable ignored) { /* retain the EU request */ }
                return mapped;
            });
            owner.hook(menu).setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE).intercept(chain -> {
                Object result = chain.proceed();
                try {
                    if (ready && prefs != null) addMenu(chain.getThisObject(), loader);
                } catch (Throwable e) { warn(e); }
                return result;
            });
            owner.hook(create).setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE).intercept(chain -> {
                try {
                    Context appContext = (Context) chain.getThisObject();
                    if (ready && "com.miui.personalassistant".equals(android.app.Application.getProcessName())) {
                        prefs = appContext.getSharedPreferences(FILE, Context.MODE_PRIVATE);
                        Log.i(TAG, useChina() ? "Source CN" : "Source EU");
                    }
                } catch (Throwable e) { warn(e); }
                return chain.proceed();
            });
            ready = true;
        } catch (Throwable e) { warn(e); }
    }

    private boolean useChina() {
        SharedPreferences p = prefs;
        return p != null && p.getBoolean(KEY, false);
    }

    private void addMenu(Object fragment, ClassLoader loader) throws Exception {
        Activity activity = (Activity) HookSupport.method(fragment.getClass(), "getActivity").invoke(fragment);
        if (activity == null || activity.isFinishing()) return;
        Method find = HookSupport.method(fragment.getClass(), "d", CharSequence.class);
        Object group = find.invoke(fragment, "pref_key_pa_settings");
        if (group == null || find.invoke(fragment, KEY) != null) return;
        Class<?> pref = Class.forName("androidx.preference.Preference", false, loader);
        Class<?> text = Class.forName("miuix.preference.TextPreference", false, loader);
        Object row = text.getConstructor(Context.class).newInstance(activity);
        HookSupport.method(pref, "F", String.class).invoke(row, KEY);
        HookSupport.method(pref, "I", String.class).invoke(row, "小部件服务源");
        Method summary = HookSupport.method(pref, "G", CharSequence.class);
        update(row, summary);
        Field click = HookSupport.field(pref, "f");
        Class<?> listener = Class.forName("androidx.preference.Preference$OnPreferenceClickListener", false, loader);
        if (click.getType() != listener) throw new NoSuchFieldException("listener");
        click.set(row, Proxy.newProxyInstance(loader, new Class<?>[]{listener}, (proxy, method, args) -> {
            switch (method.getName()) {
                case "equals": return proxy == args[0];
                case "hashCode": return System.identityHashCode(proxy);
                case "toString": return "EUBoostWidgetChoice";
                case "g":
                    try {
                        if (!activity.isFinishing() && !activity.isDestroyed()) {
                            new AlertDialog.Builder(activity)
                                .setTitle("小部件服务源")
                                .setMessage("选择国行后，小部件目录请求将直接发送给小米国行服务，包含智能助理原有的设备和账号参数。返回桌面重新打开「添加小部件」生效。")
                                .setPositiveButton("国行", (d, w) -> select(row, summary, true))
                                .setNegativeButton("Xiaomi.eu", (d, w) -> select(row, summary, false))
                                .setNeutralButton("取消", null).show();
                        }
                    } catch (Throwable e) { warn(e); }
                    return true;
                default: return null;
            }
        }));
        HookSupport.method(group.getClass(), "N", pref).invoke(group, row);
    }

    private void select(Object row, Method summary, boolean china) {
        try {
            prefs.edit().putBoolean(KEY, china).apply();
            reported.set(false);
            update(row, summary);
            Log.i(TAG, china ? "Selected CN" : "Selected EU");
        } catch (Throwable e) { warn(e); }
    }

    private void update(Object row, Method summary) throws Exception {
        summary.invoke(row, useChina() ? "国行 · 小米原生服务" : "Xiaomi.eu · 默认");
    }

    private static void warn(Throwable error) {
        Log.w(TAG, "Widget option unavailable: " + error.getClass().getSimpleName());
    }
}
