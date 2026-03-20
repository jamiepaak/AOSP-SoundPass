package com.example.soundpass;

import android.content.Context;
import android.media.AudioManager;
import android.util.Log;

/**
 * SoundPass 볼륨 제어 유틸리티
 *
 * AOSP에 STREAM_SOUNDPASS가 추가된 상태에서 사용하는 클라이언트 API.
 * AudioManager 래핑 + 편의 메서드 제공.
 */
public class SoundPassManager {

    private static final String TAG = "SoundPassManager";

    /**
     * STREAM_SOUNDPASS 상수
     * AOSP 수정 후에는 AudioManager.STREAM_SOUNDPASS 사용
     * 수정 전 테스트용으로 직접 값 지정
     */
    public static final int STREAM_SOUNDPASS = 11;

    private final AudioManager mAudioManager;
    private OnVolumeChangeListener mListener;

    public interface OnVolumeChangeListener {
        void onVolumeChanged(int volume, int maxVolume);
    }

    public SoundPassManager(Context context) {
        mAudioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
    }

    // ── 볼륨 조회 ──

    /** 현재 SoundPass 볼륨 (0 ~ maxVolume) */
    public int getVolume() {
        try {
            return mAudioManager.getStreamVolume(STREAM_SOUNDPASS);
        } catch (Exception e) {
            Log.w(TAG, "getVolume failed, stream not available: " + e.getMessage());
            return -1;
        }
    }

    /** SoundPass 최대 볼륨 */
    public int getMaxVolume() {
        try {
            return mAudioManager.getStreamMaxVolume(STREAM_SOUNDPASS);
        } catch (Exception e) {
            Log.w(TAG, "getMaxVolume failed: " + e.getMessage());
            return 15; // fallback default
        }
    }

    /** SoundPass 최소 볼륨 */
    public int getMinVolume() {
        try {
            return mAudioManager.getStreamMinVolume(STREAM_SOUNDPASS);
        } catch (Exception e) {
            return 0;
        }
    }

    /** 볼륨 백분율 (0.0 ~ 1.0) */
    public float getVolumePercent() {
        int max = getMaxVolume();
        if (max <= 0) return 0f;
        return (float) getVolume() / max;
    }

    /** 음소거 여부 */
    public boolean isMuted() {
        try {
            return mAudioManager.isStreamMute(STREAM_SOUNDPASS);
        } catch (Exception e) {
            return false;
        }
    }

    // ── 볼륨 설정 ──

    /** 볼륨 직접 설정 (flags: 0 = 무음, AudioManager.FLAG_SHOW_UI = OSD 표시) */
    public void setVolume(int volume, int flags) {
        int max = getMaxVolume();
        int min = getMinVolume();
        int clamped = Math.max(min, Math.min(max, volume));
        try {
            mAudioManager.setStreamVolume(STREAM_SOUNDPASS, clamped, flags);
            Log.d(TAG, "setVolume: " + clamped + "/" + max);
            notifyListener(clamped, max);
        } catch (Exception e) {
            Log.e(TAG, "setVolume failed: " + e.getMessage());
        }
    }

    /** 볼륨 설정 (OSD 없이) */
    public void setVolume(int volume) {
        setVolume(volume, 0);
    }

    /** 볼륨 백분율로 설정 (0.0 ~ 1.0) */
    public void setVolumePercent(float percent) {
        int max = getMaxVolume();
        int volume = Math.round(percent * max);
        setVolume(volume);
    }

    /** 볼륨 올리기 */
    public void volumeUp() {
        try {
            mAudioManager.adjustStreamVolume(
                STREAM_SOUNDPASS, AudioManager.ADJUST_RAISE, 0);
            notifyListener(getVolume(), getMaxVolume());
        } catch (Exception e) {
            Log.e(TAG, "volumeUp failed: " + e.getMessage());
        }
    }

    /** 볼륨 내리기 */
    public void volumeDown() {
        try {
            mAudioManager.adjustStreamVolume(
                STREAM_SOUNDPASS, AudioManager.ADJUST_LOWER, 0);
            notifyListener(getVolume(), getMaxVolume());
        } catch (Exception e) {
            Log.e(TAG, "volumeDown failed: " + e.getMessage());
        }
    }

    /** 음소거 토글 */
    public void toggleMute() {
        try {
            mAudioManager.adjustStreamVolume(
                STREAM_SOUNDPASS, AudioManager.ADJUST_TOGGLE_MUTE, 0);
        } catch (Exception e) {
            Log.e(TAG, "toggleMute failed: " + e.getMessage());
        }
    }

    /** 음소거 ON */
    public void mute() {
        try {
            mAudioManager.adjustStreamVolume(
                STREAM_SOUNDPASS, AudioManager.ADJUST_MUTE, 0);
        } catch (Exception e) {
            Log.e(TAG, "mute failed: " + e.getMessage());
        }
    }

    /** 음소거 OFF */
    public void unmute() {
        try {
            mAudioManager.adjustStreamVolume(
                STREAM_SOUNDPASS, AudioManager.ADJUST_UNMUTE, 0);
        } catch (Exception e) {
            Log.e(TAG, "unmute failed: " + e.getMessage());
        }
    }

    // ── 리스너 ──

    public void setOnVolumeChangeListener(OnVolumeChangeListener listener) {
        mListener = listener;
    }

    private void notifyListener(int volume, int maxVolume) {
        if (mListener != null) {
            mListener.onVolumeChanged(volume, maxVolume);
        }
    }

    // ── 디버그 ──

    /** 현재 상태 문자열 */
    public String getStatusString() {
        return String.format("SoundPass vol=%d/%d (%.0f%%) muted=%s",
            getVolume(), getMaxVolume(), getVolumePercent() * 100, isMuted());
    }
}
