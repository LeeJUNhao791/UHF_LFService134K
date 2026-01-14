package com.ljh.uhf_lfservice134k.utils;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Build;

import com.ljh.uhf_lfservice125k.R;


public class SoundPoolHelper {
  private static SoundPool sp;
  private static int soundID;
  private static boolean isLoaded = false;
  private static AudioManager audioManager;

  // 初始化
  public static void init(Context context) {
    if (sp == null) {
      // 创建SoundPool
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        sp = new SoundPool.Builder()
                .setMaxStreams(1)
                .setAudioAttributes(attributes)
                .build();
      } else {
        sp = new SoundPool(1, AudioManager.STREAM_MUSIC, 1);
      }

      // 加载音频资源
      sp.setOnLoadCompleteListener((soundPool, sampleId, status) -> {
        if (status == 0) {
          isLoaded = true;
          soundID = sampleId;
        }
      });
      sp.load(context, R.raw.rfid_beep, 1);

      // 获取AudioManager
      audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
    }
  }

  // 播放声音
  public static void play() {
    if (sp != null && isLoaded) {
      // 请求音频焦点
      if (audioManager != null) {
        int result = audioManager.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
        );

        if (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
          sp.play(soundID, 1.0f, 1.0f, 0, 0, 1.0f);
        }
      }
    }
  }

  // 释放资源
  public static void release() {
    if (sp != null) {
      sp.release();
      sp = null;
      isLoaded = false;
    }
  }
}
