package com.ljh.uhf_lfservice134k.service;

import static com.ljh.uhf_lfservice134k.utils.BytesUtils.paddingLeft;
import static com.ljh.uhf_lfservice134k.utils.BytesUtils.rev;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.ljh.uhf_lfservice125k.R;
import com.ljh.uhf_lfservice134k.utils.LFUtil;
import com.ljh.uhf_lfservice134k.utils.OneTimeLowFrequencyListener;
import com.ljh.uhf_lfservice134k.utils.SoundPoolHelper;
import com.magicrf.uhfreaderlib.reader.Tools;
import com.magicrf.uhfreaderlib.reader.UhfReader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.util.List;

import android_serialport_api.SerialPort;
import android_serialport_api.SerialPortTool;


/**
 * LFService 是一个Android服务，用于管理UHF设备的串口通信和RFID读取功能。
 * 主要功能包括：
 * - 通过串口与UHF设备通信（使用SerialPort和SerialPortTool）
 * - 启动和关闭UHF设备
 * - 持续监听并处理来自UHF设备的数据流
 * - 解析RFID数据，并发送广播通知其他组件
 * - 提供声音反馈以提示用户扫描成功
 * - 提供绑定接口供Activity直接交互
 */
public class LFService extends Service {

    // 添加前台服务常量
    private static final String CHANNEL_ID = "LFServiceChannel";
    private static final int NOTIFICATION_ID = 1;

    private long lastTriggerTime = 0;
    private static final long TRIGGER_INTERVAL = 500; // 毫秒

    private UhfReader reader = null;
    private List<byte[]> epcList;
    private String serialPortPath = "/dev/ttyS2";
    private boolean isStartFlag = false;
    private boolean startFlag = false;
    private Thread thread;
    private boolean runTag = false;
    protected static LFUtil lfUtil = null;
    private int radio_tag = 1;

    // 用于存储已显示的数据，避免重复显示
    private String lastDisplayedText = "";

    private String lastLowFrequencyText = ""; // 用于保存最新的低频数据

    private OneTimeLowFrequencyListener oneTimeListener;

    public static final String TAG = LFService.class.getName();
    public static final String ACTION_RFID_SCAN = "scan.rcv.enter";

    // 定义常量：串口路径、波特率、广播Action等
    public static final String PATH = "/dev/ttyS2";
    public static final int BAUTRATE = 9600;
    public static final String actionUp = "android.intent.action.HSCAN.up";
    public static final String actionDown = "android.intent.action.HSCAN.down";
    public static final String actionStartService = "android.intent.action.start.service";
    public static final String actionStopService = "android.intent.action.stop.service";
    public static final String actionStartUHFService = "android.intent.action.start.uhf.service";
    public static final String actionStopUHFService = "android.intent.action.stop.uhf.service";

    // UHF设备相关的输入输出流和串口对象
    private InputStream mUHFInputStream;
    private OutputStream mUHFOutputStream;
    private SerialPort mUHFSerialPort;

    // 控制标志位
//    private boolean ReaderRfid = false; // 控制读 RFID ID
//    private boolean ThreadRun = true;   // 控制线程运行
//    private boolean isPower = true;    // 电源控制
    private SerialPortTool serialPortTool;

    /**
     * 服务绑定返回的Binder类
     */
    public class LocalBinder extends Binder {
        LFService getService() {
            return LFService.this;
        }
    }

    private final IBinder binder = new LocalBinder();

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @SuppressLint("ServiceCast")
    @Override
    public void onCreate() {
        super.onCreate();
        
        // 创建通知渠道（Android 8.0+要求）
        createNotificationChannel();
        
        initData();
        serialPortTool = new SerialPortTool();
//        ThreadRun = true;

        // 注册 UHF 扫描广播接收器
        IntentFilter uhfFilter = new IntentFilter("scan.uhf.message");
        registerReceiver(uhfScanReceiver, uhfFilter);

        // 注册 LF 扫描广播接收器
        IntentFilter lfFilter = new IntentFilter("scan.lf.message");
        registerReceiver(lfScanReceiver, lfFilter);

        //设置为前台服务
        startForegroundService();
    }

    private void initData(){
        // 使用 Handler 将数据回调切换回主线程处理
        Handler handler = new Handler(Looper.getMainLooper());
        lfUtil = new LFUtil(data -> {
            handler.post(() -> onDataReceived(data));
        });
        reader = UhfReader.getInstance();
        if (reader != null){
            reader.setOutputPower(26);//输出功率
            thread = new InventoryThread();
            thread.start();
        }
    }

    private void onDataReceived(byte[] data) {
        try {
            byte[] id = new byte[64];
            System.arraycopy(data, 0, id, 0, data.length);
            if ((data.length >= 20) & (id[19] == 35)) {
                byte[] temp = new byte[15];
                System.arraycopy(id, 2, temp, 0, 15);
                String str = new String(temp, "ascii");
                sendRFIDBroadcast(str);//发送键盘广播
            } else {
                if (data.length < 30) {
                    return;
                }
                int start = -1, end = -1;
                for (int i = 0; i < data.length; i++) {
                    if (data[i] == 0x02) {
                        start = i;
                    } else if (data[i] == 0x03) {//FDX
                        end = i;
                        break;
                    } else if (data[i] == 0x07) {//HDX
                        end = i;
                        break;
                    }
                }
                if (start == -1 || end == -1) {
                    return;
                }
                byte[] tempBuffer = new byte[14];
                System.arraycopy(data, start + 1, tempBuffer, 0, tempBuffer.length);

                String rawString = new String(tempBuffer, "ascii");
                String idStr = new BigInteger(rev(rawString.substring(0, 10)), 16).toString(10);
                idStr = paddingLeft(idStr, 12, "0");
                String countCodeStr = new BigInteger(rev(rawString.substring(10, 13)), 16).toString(10);

                String combineStr = countCodeStr + idStr;
                lastLowFrequencyText = combineStr;
                sendRFIDBroadcast(lastDisplayedText);//发送键盘广播
                /*if (oneTimeListener != null){
                    Log.e(TAG, "onDataReceived: " + "执行一次性回调" );
                    oneTimeListener.onLowFrequencyData(combineStr);

                    oneTimeListener = null;
                }*/
            }

            SoundPoolHelper.play();

        } catch (Exception e) {
            Log.e(TAG, "Exception: " + e.getMessage());
        }
    }

    private boolean isUHFServiceEnabled = false;

    /**
     * 键盘广播接收(超高频)
     */
    private BroadcastReceiver uhfScanReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if ("scan.uhf.message".equals(intent.getAction()) && isUHFServiceEnabled) {
                //只有服务启用时才处理扫描
                String uhfCode = intent.getStringExtra("uhfcode");
                Log.d(TAG, "接收到广播: " + uhfCode);
                startUHFScan(); // 触发超高频扫描
            } else if (!isUHFServiceEnabled){
                Log.e(TAG, "收到超高频扫描广播，但服务已禁用" );
            }
        }
    };

    private boolean isLFServiceEnabled = false;

    /**
     * 按键广播接收(低频)
     */
    private BroadcastReceiver lfScanReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if ("scan.lf.message".equals(intent.getAction()) && isLFServiceEnabled) {
                byte[] lfcodes = intent.getByteArrayExtra("lfcode");
                Log.e(TAG, "接收到低频扫描广播: " + lfcodes);
                startLFScan(); // 触发开始低频扫描
            } else if(!isLFServiceEnabled){
                Log.e(TAG, "收到低频扫描广播，但服务已禁用" );
            }
        }
    };

    private void startForegroundService() {
        // 创建通知渠道(Android 8.0+要求)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "rfid_channel",
                    "RFID服务",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            manager.createNotificationChannel(channel);
        }

        // 创建符合要求的通知
        Notification notification = new NotificationCompat.Builder(this, "rfid_channel")
                .setContentTitle("RFID 服务运行中")
                .setContentText("正在后台运行RFID扫描服务")
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT) // 设置优先级
                .build();
                
        startForeground(1, notification);
    }

    private void startLFScan() {
        try {
            if (lfUtil != null){
                lfUtil.open();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void stopLFScan(){
        try {
            if (lfUtil != null){
                lfUtil.close();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    private void startUHFScan() {
        epcList = reader.inventoryRealTime();
        if (epcList != null && !epcList.isEmpty()) {
            SoundPoolHelper.play();
            
            // 只处理第一条数据
            byte[] firstEpc = epcList.get(0);
            if (firstEpc != null) {
                String epcStr = Tools.Bytes2HexString(firstEpc, firstEpc.length);
                
                // 总是发送第一条数据，不管是否与上次显示相同
                sendRFIDBroadcast(epcStr);
                Log.e(TAG, "startUHFScan: 发送第一条数据 -->" + epcStr);
                lastDisplayedText = epcStr; // 更新最后显示的数据
                
            } else {
                Log.e(TAG, "readLabel: 第一条数据为空");
            }
        } else {
            Log.e(TAG, "readLabel: 没有扫到标签");
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
//        ThreadRun = false;
        Log.e(TAG, "LFService onDestroy");

        // 关闭所有硬件连接
        try {
            // 关闭低频模块
            if (lfUtil != null && lfUtil.isOpened()) {
                lfUtil.close();
            }

            // 停止扫描线程
            if (thread != null) {
                thread.interrupt();
                thread = null;
            }

            // 关闭超高频模块
            if (reader != null) {
                reader.close();
                reader = null;
            }

        } catch (Exception e) {
            Log.e(TAG, "关闭硬件模块失败", e);
        }

        try {
            // 注销广播接收器
            unregisterReceiver(uhfScanReceiver);
            unregisterReceiver(lfScanReceiver); // 新增：注销 LF 扫描广播接收器
        } catch (Exception e) {
            Log.e(TAG, "注销广播接收器失败", e);
        }
    }

    private class InventoryThread extends Thread {
        @Override
        public void run() {
            super.run();
            Log.e(TAG, "radio_Tag : " + radio_tag);
            while (runTag) {
                if (startFlag) {
                    startUHFScan();
                    try {
                        Thread.sleep(80);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    // 发送系统广播携带 RFID 数据
    private void sendRFIDBroadcast(String rfidData) {
        Intent intent = new Intent(ACTION_RFID_SCAN);
        intent.putExtra("codestr", rfidData);
        intent.putExtra("keymode", 1);
        intent.putExtra("codemode", 0);
        sendBroadcast(intent);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null){
            String action = intent.getAction();
            // 启动前台服务
            startForeground(NOTIFICATION_ID, createNotification());
            if ("ENABLE_UHF_SERVICE".equals(action)){
                isUHFServiceEnabled = true;
                Log.e(TAG, "onStartCommand: 超高频服务已启用！" );
            } else if ("DISABLE_UHF_SERVICE".equals(action)){
                isUHFServiceEnabled = false;
                Log.e(TAG, "onStartCommand: 超高频服务已禁用！" );
            }else if ("ENABLE_LF_SERVICE".equals(action)){
                isLFServiceEnabled = true;
                Log.e(TAG, "onStartCommand: 低频服务已启用！" );
            } else if ("DISABLE_LF_SERVICE".equals(action)){
                isLFServiceEnabled = false;
                Log.e(TAG, "onStartCommand: 低频服务已禁用！" );
            }
        }
        return super.onStartCommand(intent, flags, startId);
    }

    // 创建通知渠道
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "LF服务通道",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(serviceChannel);
        }
    }

    // 创建前台服务通知
    private Notification createNotification() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("LF服务运行中")
            .setContentText("正在后台处理RFID数据")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .build();
    }
}