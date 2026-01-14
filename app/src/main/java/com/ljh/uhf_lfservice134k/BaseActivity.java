package com.ljh.uhf_lfservice134k;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;

import androidx.annotation.Nullable;

import java.io.InputStream;

import android_serialport_api.SerialPort;
import android_serialport_api.SerialPortTool;


public abstract class BaseActivity extends Activity {

    /*private static final String PATH = "/dev/ttyS3";
    private static final int BAUTRATE = 9600;
    private final static Object lockObj = new Object();
    protected SerialPortTool serialPortTool;
    protected SerialPort mSerialPort;
    private InputStream mInputStream;*/
    private boolean mIsOpen = false;//判断是否已经打开的标记值
    protected abstract void onDataReceived(final byte[] data);//低频回调

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

    void DisplayError(int resourceId){
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Error");
        builder.setMessage(resourceId);
        builder.setPositiveButton("Ok", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int i) {
                finish();
            }
        });
        builder.show();
    }
}
