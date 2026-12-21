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

    private boolean verifyAndroidSupport(Context context, CallbackContext callback) {
        String curCrc = "";
        try {
            String approvedCrc = context.getString(context.getResources().getIdentifier( "crc", "string", context.getPackageName()));
            String supportFilePath = context.getPackageCodePath();

            ZipFile zf = new ZipFile(supportFilePath);
            int dexFileCount = 0;
            Enumeration<? extends ZipEntry> entries = zf.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.getName().matches("classes\\d*\\.dex")) {
                    dexFileCount++;
                }
            }
            zf.close();

            if (dexFileCount > 1) {
                PluginResult pluginResult = new PluginResult(PluginResult.Status.OK, false);
                callback.sendPluginResult(pluginResult);
                return false;
            }

            ZipFile crcZipFile = new ZipFile(supportFilePath);
            ZipEntry ze = crcZipFile.getEntry("classes.dex");
            if (ze == null) {
                crcZipFile.close();
                throw new IOException("APK does not contain classes.dex");
            }
            curCrc = Long.toString(ze.getCrc());
            crcZipFile.close();
            System.out.println("CRC-----------------"+curCrc);
            System.out.println("APPRCRC-----------------"+approvedCrc);

            if (curCrc != "") {
                if (!approvedCrc.equals(curCrc)) {
                    PluginResult pluginResult = new PluginResult(PluginResult.Status.OK, false);
                    callback.sendPluginResult(pluginResult);
                    return false;
                } else {
                    PluginResult pluginResult = new PluginResult(PluginResult.Status.OK, true);
                    callback.sendPluginResult(pluginResult);
                    return true;
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        PluginResult pluginResult = new PluginResult(PluginResult.Status.OK, false);
        callback.sendPluginResult(pluginResult);
        return false;
    }
}
