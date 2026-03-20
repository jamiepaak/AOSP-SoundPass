# AOSP-SoundPass

Android 오디오 프레임워크에 커스텀 오디오 스트림을 추가하는 레퍼런스 구현.

기존 벨소리(RING)/미디어(MUSIC)/알람(ALARM) 등과 **독립된 볼륨 채널**을 만들어,
외부 DAC, 보조 스피커, 커스텀 오디오 경로 등에 활용할 수 있다.

## 구조

```
AOSP-SoundPass/
├── README.md
├── framework/
│   ├── audio-base/          # Native C 헤더 (스트림 상수)
│   ├── audio-system/        # AudioSystem.java (Java 상수)
│   ├── audio-manager/       # AudioManager.java (Public API)
│   ├── audio-service/       # AudioService.java (볼륨 정책)
│   ├── audio-policy/        # 볼륨 커브 XML
│   └── systemui-volume/     # SystemUI 볼륨 다이얼로그
├── native/
│   └── Engine.cpp.patch     # 오디오 라우팅 전략
├── sample-app/              # 데모 앱 (볼륨 제어 + 커스텀 OSD)
│   └── src/main/java/com/example/soundpass/
│       ├── SoundPassManager.java       # 클라이언트 API 래퍼
│       ├── SoundPassActivity.java      # 볼륨 제어 UI
│       └── SoundPassVolumePanel.java   # 커스텀 OSD 오버레이
└── system-integration/
    ├── integration-guide.md            # 전체 적용 가이드
    └── settings_provider.patch         # Settings DB 볼륨 저장
```

## 수정 대상 (8개 파일)

| 레이어 | 파일 | 내용 |
|--------|------|------|
| Native | `audio-base.h` | `AUDIO_STREAM_SOUNDPASS = 11` |
| Java | `AudioSystem.java` | `STREAM_SOUNDPASS`, `NUM_STREAMS++` |
| Java | `AudioManager.java` | Public API, 기본값 |
| Java | `AudioService.java` | MAX/MIN 볼륨, alias, persist |
| Java | `Settings.java` | `volume_soundpass` 키 |
| Java | `DatabaseHelper.java` | 초기값 DB 등록 |
| XML | `audio_policy_volumes.xml` | 볼륨 커브 (스피커/헤드폰/BT) |
| C++ | `Engine.cpp` | 라우팅 전략 (STRATEGY_MEDIA) |

## 핵심 개념

- **독립 볼륨**: 다른 스트림(벨소리, 미디어)과 연동 없이 자체 볼륨 조절
- **Settings DB persist**: 재부팅 후에도 볼륨 유지
- **볼륨 커브**: 디바이스 타입별 dB 감쇄 커브 지원
- **SystemUI OSD**: 볼륨 키 눌렀을 때 슬라이더 표시 (선택)

## Quick Start

```java
// 앱에서 SoundPass 볼륨 제어
AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
am.setStreamVolume(11 /* STREAM_SOUNDPASS */, 10, 0);

// 또는 래퍼 사용
SoundPassManager sp = new SoundPassManager(context);
sp.setVolume(10);
sp.volumeUp();
sp.toggleMute();
```

## 적용 방법

[integration-guide.md](system-integration/integration-guide.md) 참고.

## 호환성

- AOSP 10+ (API 29+)
- Android 12+에서 AIDL HAL 사용 시 추가 수정 필요
