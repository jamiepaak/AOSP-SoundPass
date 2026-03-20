package com.example.soundpass;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * SoundPass 커스텀 볼륨 OSD 패널
 *
 * AOSP SystemUI VolumeDialogImpl 수정이 어려운 경우,
 * 앱 레벨에서 자체 OSD를 띄우는 방식.
 *
 * TYPE_APPLICATION_OVERLAY 권한 필요 (Settings.canDrawOverlays)
 */
public class SoundPassVolumePanel {

    private static final String TAG = "SoundPassVolumePanel";
    private static final long AUTO_DISMISS_MS = 3000;

    private final Context mContext;
    private final WindowManager mWindowManager;
    private final SoundPassManager mSoundPass;
    private final Handler mHandler;

    private View mPanelView;
    private SeekBar mSeekBar;
    private TextView mLabel;
    private boolean mShowing = false;

    private final Runnable mDismissRunnable = this::dismiss;

    public SoundPassVolumePanel(Context context) {
        mContext = context;
        mWindowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        mSoundPass = new SoundPassManager(context);
        mHandler = new Handler(Looper.getMainLooper());
    }

    /** OSD 패널 표시 (이미 보이면 갱신 + 타이머 리셋) */
    public void show() {
        mHandler.removeCallbacks(mDismissRunnable);

        if (!mShowing) {
            createPanel();
        }

        updatePanel();
        mHandler.postDelayed(mDismissRunnable, AUTO_DISMISS_MS);
    }

    /** 패널 숨기기 */
    public void dismiss() {
        if (mShowing && mPanelView != null) {
            try {
                mWindowManager.removeView(mPanelView);
            } catch (Exception e) {
                Log.w(TAG, "dismiss failed: " + e.getMessage());
            }
            mPanelView = null;
            mShowing = false;
        }
        mHandler.removeCallbacks(mDismissRunnable);
    }

    private void createPanel() {
        mPanelView = LayoutInflater.from(mContext)
            .inflate(R.layout.soundpass_volume_panel, null);
        mSeekBar = mPanelView.findViewById(R.id.panel_seekbar);
        mLabel = mPanelView.findViewById(R.id.panel_label);

        mSeekBar.setMax(mSoundPass.getMaxVolume());
        mSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    mSoundPass.setVolume(progress);
                    updateLabel();
                    // 터치 중 dismiss 타이머 리셋
                    mHandler.removeCallbacks(mDismissRunnable);
                    mHandler.postDelayed(mDismissRunnable, AUTO_DISMISS_MS);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        params.y = 100; // 상단에서 100px 아래

        try {
            mWindowManager.addView(mPanelView, params);
            mShowing = true;
        } catch (Exception e) {
            Log.e(TAG, "addView failed (overlay permission?): " + e.getMessage());
        }
    }

    private void updatePanel() {
        if (mSeekBar != null) {
            mSeekBar.setProgress(mSoundPass.getVolume());
        }
        updateLabel();
    }

    private void updateLabel() {
        if (mLabel != null) {
            int vol = mSoundPass.getVolume();
            int max = mSoundPass.getMaxVolume();
            mLabel.setText(String.format("SoundPass %d/%d", vol, max));
        }
    }

    public boolean isShowing() {
        return mShowing;
    }
}
