package com.ljh.uhf_lfservice134k.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.ljh.uhf_lfservice134k.service.LFService;

public class ButtonReceiver extends BroadcastReceiver {

    public static final String TAG = "ButtonReceiver";

    public static final int BUTTON_UHF = 621;
    public static final int BUTTON_LF_LEFT = 622;
    public static final int BUTTON_LF_RIGHT = 623;
    @Override
    public void onReceive(Context context, Intent intent) {
        if ("com.pda.ACTION_BUTTON_PRESSED".equals(intent.getAction())){
            int button_id = intent.getIntExtra("button_id", -1);
            Intent serviceIntent = new Intent(context, LFService.class);
            Log.e(TAG, "收到按键事件: " + button_id );
            switch (button_id) {
                case BUTTON_UHF:
                    Intent intent1 = new Intent(LFService.actionStartUHFService);
                    intent1.setPackage(context.getPackageName());
                    context.startService(intent1);
                    break;
                case BUTTON_LF_LEFT:
                case BUTTON_LF_RIGHT:
                    Intent intent2 = new Intent(LFService.actionStartService);
                    intent2.setPackage(context.getPackageName());
                    context.startService(intent2);
                    break;
                default:
                    return;
            }
            context.startService(serviceIntent);
        }
    }
}
