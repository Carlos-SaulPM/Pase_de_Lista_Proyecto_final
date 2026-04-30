package unam.fes.mobile.pasedelista.utils;

import android.content.Context;
import android.provider.Settings;

public class AndroidIdUtil {

    public static String getAndroidId(Context context) {
        return Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ANDROID_ID);
    }
}