package com.nexus.virtualcameradiagnostic;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.PermissionInfo;
import android.hardware.camera2.CameraManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

public class MainActivity extends Activity {
    private static final int CAMERA_REQUEST = 41;
    private TextView output;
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

    private void inspectPermission(String permission) {
        int result = checkSelfPermission(permission);
        line(permission + ": " +
                (result == PackageManager.PERMISSION_GRANTED ? "GRANTED" : "NOT GRANTED"));
        try {
            PermissionInfo info = getPackageManager().getPermissionInfo(permission, 0);
            line("  protectionLevel: " + PermissionInfo.protectionToString(info.protectionLevel));
        } catch (PackageManager.NameNotFoundException e) {
            line("  permission metadata: NOT EXPOSED");
        } catch (Throwable t) {
            line("  permission metadata error: " + t.getClass().getSimpleName());
        }
    }

    private void runDiagnostic() {
        report.setLength(0);
        line("NEXUS VIRTUAL CAMERA DIAGNOSTIC v1.1");
        line("Device: " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL);
        line("Android: " + android.os.Build.VERSION.RELEASE +
                " (SDK " + android.os.Build.VERSION.SDK_INT + ")");
        line("");

        PackageManager pm = getPackageManager();
        line("SYSTEM FEATURES");
        String[] features = {
                "android.software.virtualization_framework",
                "android.hardware.camera",
                "android.hardware.camera.any",
                "android.software.activities_on_secondary_displays"
        };
        for (String f : features) line(f + ": " + pm.hasSystemFeature(f));
        line("");

        line("VIRTUAL CAMERA API CLASSES");
        inspectClass("android.companion.virtual.VirtualDeviceManager");
        inspectClass("android.companion.virtual.VirtualDeviceManager$VirtualDevice");
        inspectClass("android.companion.virtual.camera.VirtualCameraConfig");
        inspectClass("android.companion.virtual.camera.VirtualCameraConfig$Builder");
        inspectClass("android.companion.virtual.camera.VirtualCameraCallback");
        line("");

        line("APP PERMISSIONS");
        inspectPermission("android.permission.CREATE_VIRTUAL_DEVICE");
        inspectPermission(Manifest.permission.CAMERA);
        line("");

        line("VIRTUAL CAMERA SUPPORT CHECK");
        try {
            Class<?> managerClass = Class.forName(
                    "android.companion.virtual.VirtualDeviceManager");
            try {
                Object manager = getSystemService("virtualdevice");
                if (manager == null) {
                    line("VirtualDeviceManager service unavailable to this app");
                } else {
                    Method support = managerClass.getMethod("isVirtualCameraSupported");
                    Object value = support.invoke(manager);
                    line("isVirtualCameraSupported(): " + value);
                }
            } catch (NoSuchMethodException e) {
                line("isVirtualCameraSupported(): METHOD NOT AVAILABLE on this Android build");
            }
        } catch (Throwable t) {
            line("Support check unavailable: " + t.getClass().getSimpleName());
        }
        line("");

        line("VIRTUAL DEVICE SERVICE");
        try {
            Object svc = getSystemService("virtualdevice");
            if (svc == null) {
                line("Not exposed to this app");
            } else {
                line("Service: " + svc.getClass().getName());
                try {
                    Method listMethod = svc.getClass().getMethod("getVirtualDevices");
                    Object devices = listMethod.invoke(svc);
                    int count = devices instanceof List ? ((List<?>) devices).size() : -1;
                    line("Existing virtual devices visible to app: " + count);
                } catch (Throwable t) {
                    line("Existing-device query unavailable: " +
                            t.getClass().getSimpleName());
                }
            }
        } catch (Throwable t) {
            line("Lookup failed: " + t.getClass().getSimpleName());
        }
        line("");

        line("CAMERA IDS VISIBLE TO THIS APP");
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            line("SKIPPED: CAMERA runtime permission not granted.");
        } else {
            try {
                CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
                String[] ids = cm.getCameraIdList();
                line(Arrays.toString(ids));
                for (String id : ids) {
                    try {
                        line(id + " facing=" + cm.getCameraCharacteristics(id)
                                .get(android.hardware.camera2.CameraCharacteristics.LENS_FACING));
                    } catch (Throwable t) {
                        line(id + " characteristics unavailable: " +
                                t.getClass().getSimpleName());
                    }
                }
            } catch (Throwable t) {
                line("Camera enumeration failed: " + t.getClass().getSimpleName());
            }
        }

        line("");
        line("SAFETY NOTE");
        line("This diagnostic does not create or register a virtual device/camera.");
        line("CREATE_VIRTUAL_DEVICE is not requested as a runtime permission.");
        output.setText(report.toString());
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(24, 24, 24, 24);

        Button permissionButton = new Button(this);
        permissionButton.setText("Grant CAMERA permission");
        permissionButton.setOnClickListener(v -> {
            if (checkSelfPermission(Manifest.permission.CAMERA)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.CAMERA}, CAMERA_REQUEST);
            } else {
                runDiagnostic();
            }
        });
        layout.addView(permissionButton);

        Button refreshButton = new Button(this);
        refreshButton.setText("Run diagnostic again");
        refreshButton.setOnClickListener(v -> runDiagnostic());
        layout.addView(refreshButton);

        output = new TextView(this);
        output.setTextSize(13);
        output.setTextIsSelectable(true);
        layout.addView(output, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(layout);
        setContentView(scroll);
        runDiagnostic();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_REQUEST) runDiagnostic();
    }
}
