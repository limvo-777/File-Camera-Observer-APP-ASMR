# ASMR · Access Search Mobile Radar

Android에서 사용자가 선택한 파일과 폴더의 변경 내역을 확인하고, 접근 가능한 시스템 로그에서 카메라 사용 징후를 찾아 알림을 보내는 모바일 보안 프로토타입입니다.

## 프로젝트 배경과 역할

앱에 권한을 부여한 뒤 사용자가 민감한 파일이나 카메라의 사용 시점을 어떻게 알아차릴 수 있는지 살펴본 팀 프로젝트입니다. 팀장으로서 앱 개발, 모의침투 시나리오에 따른 기능 시연과 발표를 담당했습니다.

| 기능 | 동작과 범위 |
| --- | --- |
| 파일 감시 | 파일 또는 폴더를 선택하고 감시를 시작합니다. 시작 시점의 하위 폴더를 순회해 감시 대상을 등록합니다. |
| 이벤트 확인 | 접근, 생성, 수정, 이동, 삭제 등의 이벤트를 분류합니다. 0.5초 동안 발생한 알림을 모아 표시하고 화면에서 로그를 갱신하거나 지울 수 있습니다. |
| 최근 앱 정보 | 최근 10초간 포그라운드로 전환된 앱 정보를 참고용으로 표시합니다. 파일에 접근한 프로세스를 확정할 수는 없습니다. |
| 카메라 감시 | 읽을 수 있는 시스템 로그에서 특정 카메라 열기 기록을 찾아 사용자에게 알립니다. |

## 실행 환경

- Java, JDK 8, Gradle 4.4, Android Gradle Plugin 3.1.2
- Android SDK Platform 27 및 Build Tools 27.0.3
- 컴파일 및 대상 SDK는 Android 8.1(API 27), 최소 설치 설정은 API 17입니다. 최신 Android와 모든 하위 버전에서의 동작을 보장하지 않습니다.

Android SDK 경로를 설정한 뒤 저장소 루트에서 아래 명령을 실행합니다. Windows에서는 `./gradlew` 대신 `gradlew.bat`를 사용합니다.

```sh
./gradlew testDebugUnitTest assembleDebug assembleDebugAndroidTest
```

기기를 연결한 경우 `./gradlew connectedDebugAndroidTest`로 시작 화면과 두 서비스의 등록 상태를 검사할 수 있습니다.

### 동작 조건

- 저장소 접근 권한과 사용 정보 접근 허용이 필요합니다. 최근 앱 정보가 비었거나 ASMR이 포함된 경우 파일 이벤트를 표시하지 않으므로 일부 이벤트가 누락될 수 있습니다. 감시 중 생성된 하위 폴더의 내부까지 감시하려면 다시 시작합니다.
- 카메라 감시는 실험 기기의 로그 접근 권한과 로그 형식에 의존합니다. 일반 앱 설치만으로는 시스템 로그 읽기 권한이 부여되지 않습니다.
- 앱 ID는 `com.limvo.fileobserver`입니다. 이전 ID로 설치한 앱과 별도로 설치됩니다.

## 초기 프로젝트 시연

아래 자료는 초기 팀 프로젝트의 동작을 보여줍니다. 현재 코드의 기기 테스트 결과와는 구분됩니다.

[파일 생성 시연](https://youtu.be/4JNEtwXX8mM?t=0s) · [카메라 접근 시연](https://youtu.be/Tupw4Mod8yI?t=0s)

<details>
<summary>초기 앱 흐름도</summary>

![초기 ASMR 파일 및 카메라 감시 흐름](https://github.com/user-attachments/assets/41e805ac-1859-41f5-b1cf-a67385f64550)

</details>

## 개발 이력과 출처

초기 ASMR은 [sadikuls/FileObserver](https://github.com/sadikuls/FileObserver/tree/0c544948e6aa16d0297d25e0d5a717b690c2f429)에서 소스와 화면 리소스를 가져와 수정했습니다. 팀은 감시 경로 선택, 하위 폴더 감시, 이벤트 알림, 최근 앱 정보 표시, 카메라 로그 분석을 추가했습니다.

현재 버전에서는 시작 화면과 권한 처리, 파일 감시 화면과 서비스, 감시 경로 및 이벤트 처리, 기본 런처 아이콘과 테마를 새로 구현했습니다. 화면 전환에는 Android 기본 효과를 사용합니다. 원본 저장소에서 별도의 라이선스는 확인되지 않았습니다. 출처 표시는 과거 버전의 코드를 재배포할 권한을 부여하지 않습니다.

- [Android 라이브러리 및 라이선스](app/src/main/assets/THIRD_PARTY_NOTICES.txt)에는 APK에 사용한 라이브러리의 고지를 수록했습니다.
- Gradle Wrapper는 Gradle 4.4 공식 배포본에서 생성했습니다. [Gradle 라이선스](gradle/wrapper/legal/LICENSE)와 [고지](gradle/wrapper/legal/NOTICE)는 해당 도구에 적용됩니다.
