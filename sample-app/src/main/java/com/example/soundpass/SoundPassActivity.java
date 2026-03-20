package com.example.soundpass;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.os.Bundle;
import android.view.KeyEvent;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * SoundPass 볼륨 제어 데모 액티비티
 *
 * - SeekBar로 볼륨 조절
 * - 버튼으로 음소거/해제
 * - 하드웨어 볼륨키 연동
 * - 시스템 볼륨 변경 감지 (ContentObserver / broadcast)
 */
public class SoundPassActivity extends Activity {

    private SoundPassManager mSoundPass;

    private SeekBar mVolumeBar;
    private TextView mVolumeText;
    private TextView mStatusText;
    private Button mMuteBtn;
    private Button mUpBtn;
    private Button mDownBtn;

    private boolean mUpdatingSeekBar = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_soundpass);

        mSoundPass = new SoundPassManager(this);

        mVolumeBar = findViewById(R.id.volume_seekbar);
        mVolumeText = findViewById(R.id.volume_text);
        mStatusText = findViewById(R.id.status_text);
        mMuteBtn = findViewById(R.id.btn_mute);
        mUpBtn = findViewById(R.id.btn_up);
        mDownBtn = findViewById(R.id.btn_down);

        setupSeekBar();
        setupButtons();
        registerVolumeReceiver();
        updateUI();
    }

    private void setupSeekBar() {
        mVolumeBar.setMax(mSoundPass.getMaxVolume());
        mVolumeBar.setMin(mSoundPass.getMinVolume());
        mVolumeBar.setProgress(mSoundPass.getVolume());

        mVolumeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    mSoundPass.setVolume(progress);
                    updateUI();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                mUpdatingSeekBar = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                mUpdatingSeekBar = false;
            }
        });
    }

    private void setupButtons() {
        mUpBtn.setOnClickListener(v -> {
            mSoundPass.volumeUp();
            updateUI();
        });

        mDownBtn.setOnClickListener(v -> {
            mSoundPass.volumeDown();
            updateUI();
        });

        mMuteBtn.setOnClickListener(v -> {
            mSoundPass.toggleMute();
            updateUI();
        });
    }

    // ── 하드웨어 볼륨 키 오버라이드 ──
    // 이 Activity가 포커스일 때 볼륨키 → SOUNDPASS 제어
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_VOLUME_UP:
                mSoundPass.volumeUp();
                updateUI();
                return true;
            case KeyEvent.KEYCODE_VOLUME_DOWN:
                mSoundPass.volumeDown();
                updateUI();
                return true;
            case KeyEvent.KEYCODE_VOLUME_MUTE:
                mSoundPass.toggleMute();
                updateUI();
                return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    // 또는 setVolumeControlStream으로 기본 스트림 변경
    // @Override
    // protected void onResume() {
    //     super.onResume();
    //     setVolumeControlStream(SoundPassManager.STREAM_SOUNDPASS);
    // }

    // ── 시스템 볼륨 변경 감지 ──
    private BroadcastReceiver mVolumeReceiver;

    private void registerVolumeReceiver() {
        mVolumeReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if ("android.media.VOLUME_CHANGED_ACTION".equals(intent.getAction())) {
                    int streamType = intent.getIntExtra(
                        "android.media.EXTRA_VOLUME_STREAM_TYPE", -1);
                    if (streamType == SoundPassManager.STREAM_SOUNDPASS) {
                        updateUI();
                    }
                }
            }
        };

        IntentFilter filter = new IntentFilter("android.media.VOLUME_CHANGED_ACTION");
        registerReceiver(mVolumeReceiver, filter);
    }

    private void updateUI() {
        int vol = mSoundPass.getVolume();
        int max = mSoundPass.getMaxVolume();
        boolean muted = mSoundPass.isMuted();

        mVolumeText.setText(String.format("Volume: %d / %d (%.0f%%)",
            vol, max, mSoundPass.getVolumePercent() * 100));
        mStatusText.setText(mSoundPass.getStatusString());
        mMuteBtn.setText(muted ? "Unmute" : "Mute");

        if (!mUpdatingSeekBar) {
            mVolumeBar.setProgress(vol);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mVolumeReceiver != null) {
            unregisterReceiver(mVolumeReceiver);
        }
    }
}
