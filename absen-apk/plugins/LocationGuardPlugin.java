package id.my.queenerp.absen;

import android.content.Context;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.provider.Settings;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.io.File;

@CapacitorPlugin(name = "LocationGuard")
public class LocationGuardPlugin extends Plugin {

    @PluginMethod
    public void checkSecurity(PluginCall call) {
        Context ctx = getContext();
        boolean isMock = false;
        String reason = "";

        try {
            LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
            if (lm != null) {
                String[] providers = { LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.FUSED_PROVIDER };
                for (String p : providers) {
                    try {
                        Location loc = lm.getLastKnownLocation(p);
                        if (loc != null) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                if (loc.isMock()) {
                                    isMock = true;
                                    reason = "isMock:" + p;
                                    break;
                                }
                            } else {
                                @SuppressWarnings("deprecation")
                                boolean legacyMock = loc.isFromMockProvider();
                                if (legacyMock) {
                                    isMock = true;
                                    reason = "isFromMockProvider:" + p;
                                    break;
                                }
                            }
                        }
                    } catch (SecurityException ignored) {}
                }
            }
        } catch (Exception ignored) {}

        boolean mockAppSet = false;
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
                @SuppressWarnings("deprecation")
                String mockPkg = Settings.Secure.getString(ctx.getContentResolver(), Settings.Secure.ALLOW_MOCK_LOCATION);
                mockAppSet = "1".equals(mockPkg);
            }
        } catch (Exception ignored) {}

        boolean isRooted = checkRooted();

        JSObject ret = new JSObject();
        ret.put("isMock", isMock || mockAppSet);
        ret.put("isRooted", isRooted);
        ret.put("mockReason", reason);
        call.resolve(ret);
    }

    private boolean checkRooted() {
        String[] paths = {
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su",
            "/su/bin/su"
        };
        for (String path : paths) {
            if (new File(path).exists()) {
                return true;
            }
        }
        return false;
    }
}
