# ChronoBeat (`com.northfield.chronobeat`)

전문 음향식 타임그래퍼 및 기계식 시계 일차·오차 분석 안드로이드 앱으로, Kotlin, Jetpack Compose, Material 3 및 고성능 48 kHz DSP 오디오 엔진으로 구축되었습니다.

## 개요
ChronoBeat은 고가의 벤치탑 전자식 타임그래퍼와 모바일의 편리함을 연결합니다. 2~14 kHz 가변 대역 통과 필터와 적응형 노이즈 게이트를 통해 라이브 이스케이프먼트 틱 소리를 처리하여 6가지의 서로 다른 시계 자세에서 순간 오차(초/일), 편심(밀리세컨드), 리프트 앵글 보정 진동각을 계산합니다.

## 주요 아키텍처 & 특징
- **황동 및 사파이어 콘솔**: 라이브 오실로스코프와 감열지 방식의 롤링 도트 매트릭스 트레이스 캔버스의 분할 뷰.
- **48 kHz DSP 오디오 파이프라인**: 제로 레이턴시 FFT 검사와 자기 상관  BPH 자동 감지(18000~36000 BPH)가 포함된 링 버퍼 캡처.
- **네이티브 안드로이드 슈퍼파워**:
  - 6방위 COSC 워크플로 빠른 설정 타일.
  - 활성 기계식 시계 일차 요약을 위한 Glance 위젯.
  - 압전 / USB-C 게인 프로필 전환.
- **2단계 수익화 모델**:
  - *무료 버전*: 100% 오프라인 무제한 음향 타임그래퍼 트레이스, 일반적인 캘리버 프리셋, 단일 세션 CSV 내보내기.
  - *Pro 버전*: Firebase AI Logic(`gemini-2.5-flash`) 사진 캘리버 검색, Firebase Auth 및 Firestore를 통한 클라우드 동기화, 브랜드 지정 PDF 6방위 측정 인증서.

## 빌드 및 검증 명령어
```powershell
# FOSS 디버그 변형 빌드
.\gradlew :app:assembleFossDebug

# 전체 QA 검증 실행
.\scripts\verify-app.ps1 -AppSlug chrono-beat
```

## 라이선스
Apache License 2.0 - Copyright 2026 Northfield Software LTD.
