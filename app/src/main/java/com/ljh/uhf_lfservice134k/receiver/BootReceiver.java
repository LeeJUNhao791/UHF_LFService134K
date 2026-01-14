package com.ljh.uhf_lfservice134k.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.ljh.uhf_lfservice134k.service.LFService;

public class BootReceiver extends BroadcastReceiver {

    private static final String TAG = "BootReceiver";
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())){
            Log.e(TAG, "设备启动完成,启动扫描服务");

            Intent serviceIntent = new Intent(context, LFService.class);
            context.startService(serviceIntent);
        }
    }
}
