package com.nexus.virtualcameradiagnostic;

import android.app.Activity;
import android.os.Bundle;
import android.content.pm.PackageManager;
import android.hardware.camera2.CameraManager;
import android.content.Context;
import android.widget.TextView;
import android.widget.ScrollView;
import java.lang.reflect.Method;
import java.util.Arrays;

public class MainActivity extends Activity {
    private final StringBuilder report = new StringBuilder();
    private void line(String s) { report.append(s).append("\n"); }

    private void inspectClass(String name) {
        try {
            Class<?> c = Class.forName(name);
            line("PRESENT: " + name);
            for (Method m : c.getDeclaredMethods()) {
                String n = m.getName().toLowerCase();
                if (n.contains("camera") || n.contains("virtual") || n.contains("create")) {
                    line("  " + m.toGenericString());
                }
            }
        } catch (Throwable t) {
            line("ABSENT/BLOCKED: " + name + " (" + t.getClass().getSimpleName() + ")");
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        line("NEXUS VIRTUAL CAMERA DIAGNOSTIC");
        line("Device: " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL);
        line("Android: " + android.os.Build.VERSION.RELEASE + " (SDK " + android.os.Build.VERSION.SDK_INT + ")");
        line("");
        PackageManager pm = getPackageManager();
        line("SYSTEM FEATURES");
        String[] features = {"android.software.virtualization_framework","android.hardware.camera","android.hardware.camera.any"};
        for (String f : features) line(f + ": " + pm.hasSystemFeature(f));
        line("");
        line("VIRTUAL CAMERA API CLASSES");
        inspectClass("android.companion.virtual.VirtualDeviceManager");
        inspectClass("android.companion.virtual.VirtualDeviceManager$VirtualDevice");
        inspectClass("android.companion.virtual.camera.VirtualCameraConfig");
        inspectClass("android.companion.virtual.camera.VirtualCameraConfig$Builder");
        inspectClass("android.companion.virtual.camera.VirtualCameraCallback");
        line("");
        line("APP PERMISSION STATUS");
        String[] permissions = {"android.permission.CREATE_VIRTUAL_DEVICE","android.permission.CAMERA"};
        for (String p : permissions) {
            int result = checkSelfPermission(p);
            line(p + ": " + (result == PackageManager.PERMISSION_GRANTED ? "GRANTED" : "NOT GRANTED"));
        }
        line("");
        line("VIRTUAL DEVICE SERVICE");
        try {
            Object svc = getSystemService("virtualdevice");
            line(svc == null ? "Not exposed to this app" : svc.getClass().getName());
        } catch (Throwable t) { line("Lookup failed: " + t.getClass().getSimpleName()); }
        line("");
        line("CAMERA IDS VISIBLE TO THIS APP");
        try {
            CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            String[] ids = cm.getCameraIdList();
            line(Arrays.toString(ids));
            for (String id : ids) {
                try {
                    line(id + " facing=" + cm.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.LENS_FACING));
                } catch (Throwable t) { line(id + " characteristics unavailable"); }
            }
        } catch (Throwable t) { line("Camera enumeration failed: " + t.getClass().getSimpleName()); }
        TextView tv = new TextView(this);
        tv.setText(report.toString());
        tv.setTextSize(13);
        tv.setTextIsSelectable(true);
        tv.setPadding(24,24,24,24);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(tv);
        setContentView(scroll);
    }
}
