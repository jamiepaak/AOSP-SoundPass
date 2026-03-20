# AOSP-SoundPass Integration Guide

## 개요

Android 오디오 프레임워크에 커스텀 오디오 스트림 `STREAM_SOUNDPASS`를 추가하는 방법.
벨소리/미디어/알람과 독립된 볼륨 제어가 가능한 새 오디오 채널을 만든다.

## 수정 순서

### Step 1: Native 헤더 (C)
```
system/media/audio/include/system/audio-base.h
```
- `AUDIO_STREAM_SOUNDPASS = 11` 추가
- `AUDIO_STREAM_PUBLIC_CNT`, `AUDIO_STREAM_CNT` 증가

### Step 2: Java 상수 (Framework)
```
frameworks/base/media/java/android/media/AudioSystem.java
```
- `STREAM_SOUNDPASS = 11`
- `NUM_STREAMS`, `NUM_STREAM_TYPES` 증가
- `STREAM_NAMES[]` 배열에 추가

### Step 3: Public API
```
frameworks/base/media/java/android/media/AudioManager.java
```
- `STREAM_SOUNDPASS` 상수 공개
- `DEFAULT_STREAM_VOLUME[]` 배열에 기본값 추가

### Step 4: 볼륨 정책 (AudioService)
```
frameworks/base/services/core/java/com/android/server/audio/AudioService.java
```
- `MAX_STREAM_VOLUME[]` — 최대 볼륨 (15)
- `MIN_STREAM_VOLUME[]` — 최소 볼륨 (0)
- `STREAM_VOLUME_ALIAS_DEFAULT[]` — 독립 볼륨 (자기 자신)
- `STREAM_VOLUME_SETTINGS[]` — Settings DB 키 매핑

### Step 5: Settings Provider
```
frameworks/base/core/java/android/provider/Settings.java
frameworks/base/packages/SettingsProvider/.../DatabaseHelper.java
```
- `VOLUME_SOUNDPASS = "volume_soundpass"` 키 등록
- 초기값 설정 (DB 마이그레이션)

### Step 6: 볼륨 커브 (Audio Policy)
```
frameworks/av/services/audiopolicy/config/audio_policy_volumes.xml
  또는 device/<vendor>/<device>/audio/audio_policy_volumes.xml
```
- 스피커/헤드폰/블루투스/외부출력별 볼륨 커브 정의

### Step 7: 라우팅 전략 (Audio Policy Engine)
```
frameworks/av/services/audiopolicy/enginedefault/src/Engine.cpp
  또는 audio_policy_engine_product_strategies.xml (Android 10+)
```
- SOUNDPASS → STRATEGY_MEDIA 매핑 (또는 독립 전략)
- 출력 디바이스 선택 규칙

### Step 8: SystemUI 볼륨 다이얼로그 (선택)
```
frameworks/base/packages/SystemUI/src/com/android/systemui/volume/VolumeDialogImpl.java
```
- STREAMS 배열에 추가
- 아이콘/이름 매핑
- 확장 패널에서 표시

## 파일 수정 체크리스트

| # | 파일 | 수정 내용 | 필수 |
|---|------|----------|------|
| 1 | `audio-base.h` | 스트림 상수, CNT 증가 | O |
| 2 | `AudioSystem.java` | 스트림 상수, NUM_STREAMS | O |
| 3 | `AudioManager.java` | Public 상수, DEFAULT_VOLUME | O |
| 4 | `AudioService.java` | MAX/MIN, alias, settings key | O |
| 5 | `Settings.java` | VOLUME_SOUNDPASS 키 | O |
| 6 | `DatabaseHelper.java` | 초기값 persist | O |
| 7 | `audio_policy_volumes.xml` | 볼륨 커브 | O |
| 8 | `Engine.cpp` 또는 `product_strategies.xml` | 라우팅 | O |
| 9 | `VolumeDialogImpl.java` | OSD 슬라이더 | 선택 |
| 10 | 커스텀 아이콘 | `ic_volume_soundpass` | 선택 |

## 주의사항

### 1. 스트림 번호 충돌
AOSP 버전마다 기존 스트림 개수가 다름. `audio-base.h`에서 현재 마지막 번호를 확인하고 +1.

### 2. 배열 크기 일치
Java/native 양쪽의 모든 스트림 관련 배열 크기를 맞춰야 함.
하나라도 빠지면 `ArrayIndexOutOfBoundsException` 또는 native crash.

**확인해야 할 배열들:**
- `AudioSystem.STREAM_NAMES[]`
- `AudioManager.DEFAULT_STREAM_VOLUME[]`
- `AudioService.MAX_STREAM_VOLUME[]`
- `AudioService.MIN_STREAM_VOLUME[]`
- `AudioService.STREAM_VOLUME_ALIAS_*[]`
- `AudioService.STREAM_VOLUME_SETTINGS[]`

### 3. SELinux
커스텀 스트림 자체에 SELinux 정책 추가는 불필요.
기존 `audioserver` 도메인에서 처리됨.

### 4. CTS 호환성
- `STREAM_SOUNDPASS`를 public API로 공개하면 CTS 테스트 추가 필요
- `@hide`로 internal 전용 시 CTS 영향 없음

### 5. HIDL/AIDL HAL (Android 12+)
Android 12+에서 오디오 HAL이 AIDL로 전환된 경우:
```
hardware/interfaces/audio/aidl/android/hardware/audio/common/AudioStreamType.aidl
```
여기에도 `SOUNDPASS` 추가 필요.

## 빌드 & 테스트

```bash
# 1. Framework 빌드
source build/envsetup.sh
lunch <target>
make framework -j$(nproc)

# 2. 변경사항 적용 (전체 빌드 없이)
adb push out/target/product/<device>/system/framework/framework.jar /system/framework/
adb push out/target/product/<device>/system/framework/services.jar /system/framework/
adb reboot

# 3. 테스트
adb shell dumpsys audio | grep -i soundpass
adb shell settings get system volume_soundpass
adb shell media volume --set 8 --stream 11  # STREAM_SOUNDPASS=11
```

## 앱에서 사용

```java
AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);

// 볼륨 제어
am.setStreamVolume(AudioManager.STREAM_SOUNDPASS, 10, 0);
int vol = am.getStreamVolume(AudioManager.STREAM_SOUNDPASS);

// 볼륨 키 연동
setVolumeControlStream(AudioManager.STREAM_SOUNDPASS);

// 또는 SoundPassManager 유틸리티 사용
SoundPassManager sp = new SoundPassManager(this);
sp.setVolume(10);
sp.volumeUp();
sp.toggleMute();
```
