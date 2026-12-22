package com.vayris.assistant;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.telephony.TelephonyManager;
import android.speech.tts.TextToSpeech;
import android.os.Handler;
import android.os.Looper;
import java.util.Locale;

public class IncomingCallReceiver extends BroadcastReceiver {
    private static boolean announced = false;
    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null || !TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(intent.getAction())) return;
        String state = intent.getStringExtra(TelephonyManager.EXTRA_STATE);
        if (TelephonyManager.EXTRA_STATE_IDLE.equals(state) || TelephonyManager.EXTRA_STATE_OFFHOOK.equals(state)) { announced = false; return; }
        if (!TelephonyManager.EXTRA_STATE_RINGING.equals(state) || announced) return;
        if (!context.getSharedPreferences("vayris_chat", Context.MODE_PRIVATE).getBoolean("announce_calls", false)) return;
        announced = true;
        String number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);
        String caller = lookupName(context, number);
        String message = caller != null ? "مكالمة واردة من " + caller : (number != null && !number.trim().isEmpty() ? "مكالمة واردة من الرقم " + number : "في مكالمة واردة");
        final PendingResult pending = goAsync();
        final TextToSpeech[] holder = new TextToSpeech[1];
        holder[0] = new TextToSpeech(context.getApplicationContext(), result -> {
            if (result == TextToSpeech.SUCCESS) {
                holder[0].setLanguage(new Locale("ar","EG"));
                holder[0].speak(message, TextToSpeech.QUEUE_FLUSH, null, "vayris_incoming_call");
                new Handler(Looper.getMainLooper()).postDelayed(() -> { if (holder[0] != null) holder[0].shutdown(); pending.finish(); }, 6500);
            } else pending.finish();
        });
    }
    private static String lookupName(Context context, String number) {
        if (number == null || number.trim().isEmpty() || context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return null;
        Cursor cursor = null;
        try {
            Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number));
            cursor = context.getContentResolver().query(uri, new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME}, null, null, null);
            if (cursor != null && cursor.moveToFirst()) return cursor.getString(0);
        } catch (Exception ignored) {} finally { if (cursor != null) cursor.close(); }
        return null;
    }
}
