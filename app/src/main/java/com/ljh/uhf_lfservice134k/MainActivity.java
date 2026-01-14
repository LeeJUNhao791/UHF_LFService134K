package com.ljh.uhf_lfservice134k;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.media.AudioManager;
import android.media.SoundPool;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.ljh.uhf_lfservice125k.R;
import com.ljh.uhf_lfservice134k.service.LFService;
import com.ljh.uhf_lfservice134k.utils.LFUtil;
import com.ljh.uhf_lfservice134k.utils.OneTimeLowFrequencyListener;
import com.ljh.uhf_lfservice134k.utils.PowerUtil;
import com.ljh.uhf_lfservice134k.utils.SPUtils;
import com.ljh.uhf_lfservice134k.utils.SoundPoolHelper;
import com.magicrf.uhfreaderlib.reader.Tools;
import com.magicrf.uhfreaderlib.reader.UhfReader;

import java.io.IOException;
import java.math.BigInteger;
import java.util.List;

public class MainActivity extends BaseActivity {

    // 替换为 CheckBox
    private CheckBox cbLFService, cbUHFService;
    private boolean isLFEnabled = false;
    private boolean isUHFEnabled = false;
    private Button btn_powerOn, btn_powerOff, btn_open, btn_close, btn_linking_module, btn_inventory, btn_clear;
    private EditText editText; // 声明编辑框
    private TextView txtVersion;
    private static final String TAG = "LJH########";
    private int soundId;
//    private SoundPool soundPool = null;
//    private EditText mReception;

    private static final int KEYCODE_RFID_TRIGGER_1 = 622;
    private static final int KEYCODE_RFID_TRIGGER_2 = 623;
    private static final int KEYCODE_RFID_TRIGGER_3 = 621;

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

    // 添加状态保存键
    private static final String PREFS_NAME = "ServicePrefs";
    private static final String KEY_LF_ENABLED = "lf_enabled";
    private static final String KEY_UHF_ENABLED = "uhf_enabled";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 恢复服务状态
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        isLFEnabled = prefs.getBoolean(KEY_LF_ENABLED, false);
        isUHFEnabled = prefs.getBoolean(KEY_UHF_ENABLED, false);

        initView();
//        initService();
        initData();

//        Intent serviceIntent = new Intent(this, LFService.class);
//        // 使用前台服务启动方式（Android 8.0+兼容）
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//            startForegroundService(serviceIntent);
//        } else {
//            startService(serviceIntent);
//        }
        // 根据恢复的状态更新UI
        cbLFService.setChecked(isLFEnabled);
        cbUHFService.setChecked(isUHFEnabled);
    }

    private void initView() {
        // 设置标题栏
        TextView titleBar = findViewById(R.id.title_bar); // 假设布局中有一个TextView用于标题栏
        if (titleBar != null) {
            titleBar.setText("RFID Tools"); // 设置标题为“RFID”
            titleBar.setTextSize(18); // 可根据需要调整字体大小
            titleBar.setTextColor(Color.WHITE); // 设置文字颜色
        }

        // 初始化 CheckBox
        cbLFService = findViewById(R.id.cbLFService);
        cbUHFService = findViewById(R.id.cbUHFService);

        btn_powerOn = findViewById(R.id.btnPowerOn);
        btn_powerOff = findViewById(R.id.btnPowerOff);
        btn_open = findViewById(R.id.btnOpen);
        btn_close = findViewById(R.id.btnClose);
//        mReception = findViewById(R.id.editText);
        btn_linking_module = findViewById(R.id.btnLinkingModule);
        btn_clear = findViewById(R.id.btnClear);
        btn_inventory = findViewById(R.id.btnInventory);
        txtVersion = findViewById(R.id.txtVersion);
        editText = findViewById(R.id.editText); // 初始化编辑框


//        editText.requestFocus();
        editText.setFocusable(true);
        // 移除不再需要的按钮
        btn_powerOn.setVisibility(View.GONE);
        btn_powerOff.setVisibility(View.GONE);
        btn_open.setVisibility(View.GONE);
        btn_close.setVisibility(View.GONE);
        btn_linking_module.setVisibility(View.GONE);
        btn_inventory.setVisibility(View.GONE);


        cbLFService.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isLFEnabled = isChecked;
            if (isChecked) {
                enableLFService();
            } else {
                disableLFService();
            }
        });

        cbUHFService.setOnCheckedChangeListener((buttonView, isChecked) -> {
            isUHFEnabled = isChecked;
            if (isChecked) {
                enableUHFService();
            } else {
                disableUHFService();
            }
        });

        btn_open.setOnClickListener(v -> {
            /*try {
                clear();
                lfOpen();
            } catch (Exception e) {
                e.printStackTrace();
            }*/

        });
        btn_close.setOnClickListener(v -> {
            lfClose();
//            btn_close.setEnabled(false);
//            btn_open.setEnabled(true);
        });
        btn_linking_module.setOnClickListener(v -> {
            linkModule();
//            btn_linking_module.setEnabled(false);
//            btn_open.setEnabled(false);
//            btn_close.setEnabled(false);
//            btn_inventory.setEnabled(true);
        });
        btn_inventory.setOnClickListener(v -> {
            readLabel();
//            btn_inventory.setEnabled(true);
//            btn_linking_module.setEnabled(false);
        });
        btn_clear.setOnClickListener(v -> {
            clear();
            lastDisplayedText = "";
            editText.setText("");
            lastLowFrequencyText = "";//清除低频缓存数据
        });

//        soundPool = new SoundPool(1, AudioManager.STREAM_MUSIC, 100);
//        soundId = soundPool.load(this, R.raw.rfid_beep, 1);
        // 初始化SoundPoolHelper
        SoundPoolHelper.init(getApplicationContext());
        SoundPoolHelper.play();
    }

    private void clear() {
        editText.setText("");
    }

    private void saveServiceState() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit()
                .putBoolean(KEY_LF_ENABLED, isLFEnabled)
                .putBoolean(KEY_UHF_ENABLED, isUHFEnabled)
                .apply();
    }

    private void initData() { // 初始化调用,模块上电、连接串口
        powerOn();
        UhfReader.setPortPath(serialPortPath);
        reader = UhfReader.getInstance();
        lfUtil = new LFUtil(data -> runOnUiThread(() -> onDataReceived(data)));//1.初始化低频帮助类

        if (reader == null) {
            txtVersion.setText("serial port init fail");
        } else {
            txtVersion.setText("open module success ");
        }
//        SoundPoolHelper.getInstance(this);
//        SoundPoolHelper.play(1);
        registerDisplayStatusReceiver();
//        thread = new InventoryThread();
//        thread.start();

        if(reader!=null){
            reader.setOutputPower(26); // 输出功率
        }

    }

//    private void initService(){
//        SoundPoolHelper.getInstance(this);
//        SoundPoolHelper.play(1);
//        registerDisplayStatusReceiver();
//    }

    private void enableLFService() {
        try {
            Log.d(TAG, "低频服务已启用");
            saveServiceState(); // 保存状态
            // 启动LFService服务
            Intent serviceIntent = new Intent(this, LFService.class);
            serviceIntent.setAction("ENABLE_LF_SERVICE");//添加动作标识
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent);
            } else {
                startService(serviceIntent);
            }

            // 打开低频硬件
            /*if (lfUtil != null && !lfUtil.isOpened()) {
                lfUtil.open();
            }*/

            Toast.makeText(this, "Low Frequency service enabled", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "启用低频服务失败", e);
            Toast.makeText(this, "Failed to enable low-frequency service", Toast.LENGTH_SHORT).show();
            cbLFService.setChecked(false);
        }
    }

    private void disableLFService() {
        Log.d(TAG, "低频服务已禁用");
        saveServiceState(); // 保存状态
        try {
            // 关闭低频硬件
            if (lfUtil != null && lfUtil.isOpened()) {
                lfUtil.close();
            }

            // 停止LFService服务
            Intent serviceIntent = new Intent(this, LFService.class);
            serviceIntent.setAction("DISABLE_LF_SERVICE");//添加动作标识
            startService(serviceIntent);


        } catch (IOException e) {
            Log.e(TAG, "关闭低频服务失败", e);
        }
        Toast.makeText(this, "Low Frequency service disabled", Toast.LENGTH_SHORT).show();
    }

    private void enableUHFService() {
        Log.d(TAG, "超高频服务已启用");
        saveServiceState(); // 保存状态
        try {
            // 初始化超高频模块
            if (reader == null) {
                UhfReader.setPortPath(serialPortPath);
                reader = UhfReader.getInstance();
            }

            // 设置输出功率
            if (reader != null) {
                reader.setOutputPower(26);
            }

            // 启动扫描线程
            if (thread == null || !thread.isAlive()) {
                thread = new InventoryThread();
                thread.start();
            }

            //通知服务启用状态
            Intent serviceIntent = new Intent(this, LFService.class);
            serviceIntent.setAction("ENABLE_UHF_SERVICE");
            startService(serviceIntent);

            Toast.makeText(this, "UHF service enabled", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "启用超高频服务失败", e);
            Toast.makeText(this, "Failed to enable UHF service", Toast.LENGTH_SHORT).show();
            cbUHFService.setChecked(false);
        }
    }

    private void disableUHFService() {
        Log.d(TAG, "超高频服务已禁用");
        saveServiceState(); // 保存状态
        try {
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

            //通知服务禁用状态
            Intent serviceIntent = new Intent(this, LFService.class);
            serviceIntent.setAction("DISABLE_UHF_SERVICE");
            startService(serviceIntent);

            Toast.makeText(this, "UHF service disabled", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "关闭超高频服务失败", e);
        }
    }

    private void registerDisplayStatusReceiver() {
        new DisplayStatusReceiver();
    }

    private void linkModule() {
        byte[] versionBytes = reader.getFirmware();
        if (versionBytes != null) {
            String version = new String(versionBytes);
        }
        SoundPoolHelper.play();
        setButtonClickable(btn_linking_module, false);
//        btn_inventory.setEnabled(true);
//        btn_clear.setEnabled(true);
        txtVersion.setText("open module success ");
    }

    public void readLabel() {
        //添加服务状态检测
        if (!isUHFEnabled || reader==null) {
            Toast.makeText(this, "Please enable UHF service first", Toast.LENGTH_SHORT).show();
            return;
        }
        epcList = reader.inventoryRealTime();
        if (epcList != null && !epcList.isEmpty()) {
            SoundPoolHelper.play();
            StringBuilder allEpcStr = new StringBuilder(); // 用于拼接所有不同的 EPC 数据
            for (byte[] epc : epcList) {
                if (epc != null) {
                    String epcStr = Tools.Bytes2HexString(epc, epc.length);

                    // 如果数据不同，则将其添加到 allEpcStr 中
                    if (!epcStr.equals(lastDisplayedText)) {
                        allEpcStr.append(epcStr).append("\n"); // 每条数据换行显示
                    }
                } else {
                    Log.e(TAG, "readLabel: 没有扫到标签");
                }
            }

            // 更新编辑框内容为所有新扫描到的数据
            if (allEpcStr.length() > 0) {
                String result = allEpcStr.toString().trim(); // 去掉最后的换行符
                updateEditText(result);
                lastDisplayedText = result;
            }
        } else {
            Log.e(TAG, "readLabel: 没有扫到标签");
        }
    }

    private void updateEditText(final String text) {
//        if (editText != null) {
//            editText.append(text);
//            editText.setSelection(editText.getText().length());
//            editText.invalidate();
//        }
        runOnUiThread(() -> {
            if (editText != null) {
                editText.setText(text); // 更新编辑框显示扫描到的内容
            }
        });
    }

    private void setButtonClickable(Button button, boolean flag) {
        button.setClickable(flag);
        if (flag) {
            button.setTextColor(Color.BLACK);
        } else {
            button.setTextColor(Color.GRAY);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.e(TAG, "onResume()");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.e(TAG, "onPause()");
//        lfClose();
    }

    /**
     * 打开
     */
    private void lfOpen() {
        try {
            Log.e(TAG, "lfUtil.open()");
            if (lfUtil != null && !lfUtil.isOpened()){
                if (this.lfUtil.open()) {//3.打开模块
//                    btn_open.setEnabled(false);
//                    btn_close.setEnabled(true);
                } else {
                    DisplayError(R.string.error_unknown);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            DisplayError(R.string.error_unknown);
        }
    }

    /**
     * 关闭
     */
    private void lfClose() {
        Log.e(TAG, "lfUtil.close()");
        try {
            this.lfUtil.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
//        btn_open.setEnabled(true);
//        btn_close.setEnabled(false);
    }



    @Override
    protected void onDestroy() {
        super.onDestroy();
        SoundPoolHelper.release();
        powerOff();
    }

    private void powerOff() {
        PowerUtil.power_uhf("0");
    }

    private void powerOn() {
        PowerUtil.power_uhf("1");
    }

    class DisplayStatusReceiver extends BroadcastReceiver {

        String SCREEN_ON = "android.intent.action.SCREEN_ON";
        String SCREEN_OFF = "android.intent.action.SCREEN_OFF";

        @Override
        public void onReceive(Context context, Intent intent) {
            if (SCREEN_ON.equals(intent.getAction())) {
                isStartFlag = (boolean) SPUtils.get(context, "startFlag", true);
                startFlag = isStartFlag;
            } else if (SCREEN_OFF.equals(intent.getAction())) {
                SPUtils.remove(context, "startFlag");
                SPUtils.put(context, "startFlag", startFlag);
                startFlag = false;
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        return true;
    }

    @Override
    protected void onDataReceived(byte[] data) {
// TODO Auto-generated method stub
        try {
            byte[] id = new byte[64];
            System.arraycopy(data, 0, id, 0, data.length);
            if ((data.length >= 20) & (id[19] == 35)) {
                byte[] temp = new byte[15];
                System.arraycopy(id, 2, temp, 0, 15);
                String str = new String(temp, "ascii");
                editText.append(str + "\n");
                // 改为显示在editText中
//                runOnUiThread(() -> editText.setText(str));
                Log.e(TAG, "onDataReceived: str" + str);
                updateEditText(str);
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
                // 改为显示在editText中
//                runOnUiThread(() -> editText.setText(combineStr));
//                editText.append(countCodeStr + idStr + "\n");
                editText.append(combineStr + "\n");
                lastLowFrequencyText = combineStr;

                Log.e(TAG, "onDataReceived: combineStr" + combineStr );

                // 统一使用updateEditText方法显示数据
                if (combineStr != null && !combineStr.isEmpty()) {
                    // 使用追加模式显示数据
                    runOnUiThread(() -> updateEditText(combineStr + "\n"));
                }
                if (oneTimeListener != null){
                    Log.e(TAG, "onDataReceived: " + "执行一次性回调" );
                    oneTimeListener.onLowFrequencyData(combineStr);

                    oneTimeListener = null;
//                    isReading = false;
//                    lfClose();
                }
            }

            SoundPoolHelper.play();

        } catch (Exception e) {
            Log.e(TAG, "Exception: " + e.getMessage());
        }
    }

    private static String rev(String ox) {
        byte[] b = ox.getBytes();
        int j = 0;
        byte[] result = new byte[b.length];
        int i = b.length - 1;
        while (i >= 0) {
            result[j] = b[i];
            i--;
            j++;
        }
        return new String(result);
    }

    private static String paddingLeft(String rawString, int len, String fillChar) {
        StringBuilder stringBuilder = new StringBuilder();
        int fillLen = len - rawString.length();
        if (fillLen <= 0)
            return rawString;
        while (fillLen-- > 0) {
            stringBuilder.append(fillChar);
        }
        stringBuilder.append(rawString);
        return stringBuilder.toString();
    }

//    private boolean isReading = false; // 标志位，用于记录当前是否正在读取数据

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastTriggerTime < TRIGGER_INTERVAL) {
            return true; // 间隔太短，忽略此次请求
        }
        lastTriggerTime = currentTime;

        if (keyCode == KEYCODE_RFID_TRIGGER_1 || keyCode == KEYCODE_RFID_TRIGGER_2) {
            Log.e(TAG, "onKeyDown: LF " );
            // 低频触发键
            if (isLFEnabled) {
                Log.e(TAG, "低频扫描触发");
//                clear();
                startLFScan();
            } else {
                Toast.makeText(this, "Please enable low frequency service first", Toast.LENGTH_SHORT).show();
            }
            return true;
        } else if (keyCode == KEYCODE_RFID_TRIGGER_3) {
            Log.e(TAG, "onKeyDown: UHF " );
            // 超高频触发键
            if (isUHFEnabled) {
                Log.e(TAG, "超高频扫描触发");
                readLabel();
            } else {
                Toast.makeText(this, "Please enable UHF service first", Toast.LENGTH_SHORT).show();
            }
            return true;
        }

        return super.onKeyDown(keyCode, event);
    }

    private void startLFScan() {
        // 触发低频扫描
        try {
            if (isLFEnabled && lfUtil != null && !lfUtil.isOpened()) {
                Log.e(TAG, "startLFScan: " );
                // 清空编辑框内容
                runOnUiThread(() -> {
                    editText.setText("");
                    lastLowFrequencyText = "";
                });
                // 调用LFUtil的扫描方法
                lfUtil.open();
            }
        } catch (Exception e) {
            Log.e(TAG, "低频扫描失败", e);
        }
    }

    /*public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KEYCODE_RFID_TRIGGER_1 || keyCode == KEYCODE_RFID_TRIGGER_2) {
            long currentTime = System.currentTimeMillis();
            // 检查两次触发的时间间隔是否过短
            if (currentTime - lastTriggerTime < TRIGGER_INTERVAL) {
                return true; // 间隔太短，忽略此次请求
            }
            lastTriggerTime = currentTime;

            if (!isReading) {
                clear();

                lfOpen();

                isReading = true; // 开始读取后更新状态为正在读取

            } else {
                // 当前已在读取数据，调用 close 方法停止读取
                lfClose();
                isReading = false; // 停止读取后更新状态为非读取状态
                oneTimeListener = null;
            }
            return true;
        } else if (keyCode == KEYCODE_RFID_TRIGGER_3) { // 使用 KEYCODE_RFID_TRIGGER_3 激活UHF读取并自动粘贴EPC
            // 开始读取标签
            readLabel(); // 调用单次盘存方法

            // 获取编辑框中的EPC数据
            String epcData = editText.getText().toString().trim();//超高频操作

            return true;
        }

        return super.onKeyDown(keyCode, event);
    }*/

    private void simulatePasteLfToBrowser(String firstLfStr) {
        Log.e(TAG, "simulatePasteLfToBrowser: " + "enter browser" );
        if (firstLfStr == null || firstLfStr.isEmpty() || isFinishing() || isDestroyed()) {
            Log.e(TAG, "无法执行粘贴操作");
            return;
        }

        android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            android.content.ClipData clip = android.content.ClipData.newPlainText("LFID Data", firstLfStr);
            clipboard.setPrimaryClip(clip);
            Log.e(TAG, "LFID 数据已复制到剪贴板: " + firstLfStr);

            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"));
            browserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (!isFinishing() && !isDestroyed()) {
                startActivity(browserIntent);
            }

        } else {
            Log.e(TAG, "当前没有可复制的LFID数据");
        }
    }

    private void simulatePasteEpcToBrowser(String epcData) {
        Log.e(TAG, "simulatePasteEpcToBrowser: "+ "enter this!!!" );
        if (epcList != null && !epcList.isEmpty()) {
            // 取第一条EPC数据
            byte[] firstEpc = epcList.get(0);
            String firstEpcStr = Tools.Bytes2HexString(firstEpc, firstEpc.length);

            // 使用Intent模拟粘贴板功能，将EPC数据复制到剪贴板
            android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                android.content.ClipData clip = android.content.ClipData.newPlainText("EPC Data", firstEpcStr);
                clipboard.setPrimaryClip(clip);

                // 输出日志确认操作成功
                Log.d(TAG, "EPC 数据已复制到剪贴板: " + firstEpcStr);

                // 创建意图打开浏览器（默认网址可根据需求修改）
                Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"));
                browserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); // 确保在新任务中启动浏览器

                // 启动浏览器
                startActivity(browserIntent);

                // 可选：提示用户数据已复制
//                Toast.makeText(this, "EPC 已复制: " + firstEpcStr, Toast.LENGTH_SHORT).show();
            } else {
                Log.e(TAG, "无法访问剪贴板服务");
            }
        } else {
            Log.e(TAG, "当前没有可复制的EPC数据");
        }
    }

    private class InventoryThread extends Thread {
        @Override
        public void run() {
            super.run();
            Log.e(TAG, "radio_Tag : " + radio_tag);
            while (runTag && isUHFEnabled) {
                if (startFlag) {
                    readLabel();
                    try {
                        Thread.sleep(80);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }
}