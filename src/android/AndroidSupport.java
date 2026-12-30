package com.android.androidsupport;

import org.apache.cordova.CordovaPlugin;
import org.apache.cordova.CallbackContext;
import org.apache.cordova.PluginResult;
import org.json.JSONArray;
import org.json.JSONException;

import com.google.android.gms.common.api.Status;

import java.io.IOException;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import android.app.Activity;
import android.util.Base64;
import android.util.Log;
import android.content.Context;

import java.util.Map;
import java.util.HashMap;
import java.util.Enumeration;
import java.util.zip.ZipFile;
import java.util.zip.ZipEntry;
import java.io.IOException;

public class AndroidSupport extends CordovaPlugin {

    private CallbackContext callback = null;
    private CordovaPlugin plugin = null;

    @Override
    public boolean execute(String action, JSONArray args, CallbackContext callbackContext) throws JSONException {
        this.callback = callbackContext;
        this.plugin = this;
        if (action.equals("patch")) {
            return this.getPatchedAndroidSupport(callbackContext);
        }
        return false;
    }

    private boolean getPatchedAndroidSupport(CallbackContext callback) {
        return this.verifyAndroidSupport(AndroidSupport.this.cordova.getActivity(), callback);
    }

    private boolean verifyAndroidSupport(
        Context context,
        CallbackContext callback) {

        boolean isValid = false;

        try {

            // Load approved CRC values
            int resourceId = context.getResources().getIdentifier(
                    "dex_crc_values",
                    "array",
                    context.getPackageName()
            );

            if (resourceId == 0) {
                throw new IllegalStateException(
                        "DEX CRC configuration not found"
                );
            }

            String[] approvedValues = context.getResources()
                    .getStringArray(resourceId);

            Map<String, String> approvedCrcs = new HashMap<>();

            for (String value : approvedValues) {

                String[] parts = value.split("=", 2);

                if (parts.length != 2
                        || parts[0].trim().isEmpty()
                        || parts[1].trim().isEmpty()
                        || approvedCrcs.containsKey(parts[0].trim())) {

                    throw new IllegalArgumentException(
                            "Invalid DEX CRC configuration"
                    );
                }

                approvedCrcs.put(
                        parts[0].trim(),
                        parts[1].trim()
                );
            }

            if (approvedCrcs.isEmpty()) {
                throw new IllegalStateException(
                        "No approved DEX CRC values configured"
                );
            }

            String apkPath = context.getPackageCodePath();

            Map<String, String> currentCrcs = new HashMap<>();

            try (ZipFile zipFile = new ZipFile(apkPath)) {

                Enumeration<? extends ZipEntry> entries =
                        zipFile.entries();

                while (entries.hasMoreElements()) {

                    ZipEntry entry = entries.nextElement();

                    String entryName = entry.getName();

                    if (entryName.matches("classes\\d*\\.dex")) {

                        long crcValue = entry.getCrc();

                        if (crcValue < 0) {
                            throw new IOException(
                                    "Invalid CRC for " + entryName
                            );
                        }

                        String currentCrc = Long.toString(crcValue);

                        currentCrcs.put(entryName, currentCrc);

                        System.out.println(
                                "DEX: " + entryName
                                + " CRC: " + currentCrc
                        );
                    }
                }
            }

            // Validate DEX count
            if (currentCrcs.isEmpty()
                    || currentCrcs.size() != approvedCrcs.size()) {

                throw new SecurityException(
                        "DEX file count mismatch"
                );
            }

            // Validate every DEX CRCs
            for (Map.Entry<String, String> entry
                    : approvedCrcs.entrySet()) {

                String dexName = entry.getKey();

                String approvedCrc = entry.getValue();

                String currentCrc = currentCrcs.get(dexName);

                System.out.println(
                        "APPROVED CRC: " + dexName
                        + " = " + approvedCrc
                );

                System.out.println(
                        "CURRENT CRC: " + dexName
                        + " = " + currentCrc
                );

                if (currentCrc == null
                        || !approvedCrc.equals(currentCrc)) {

                    throw new SecurityException(
                            "DEX CRC validation failed: " + dexName
                    );
                }
            }

            isValid = true;

        } catch (Exception e) {

            e.printStackTrace();

            isValid = false;
        }

        callback.success(isValid);

        return isValid;
    }
}
