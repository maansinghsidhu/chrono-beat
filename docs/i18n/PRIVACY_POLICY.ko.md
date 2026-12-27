# 개인정보 처리방침 — ChronoBeat

**발행일:** 2026년 12월 27일  
**개발자:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**주소:** 89 Queens Head Road, Birmingham, United Kingdom

## 1. 로컬 우선 음향 처리
ChronoBeat(`com.northfield.chronobeat`)는 온디바이스 48 kHz DSP 파이프라인(2~14 kHz 대역 통과 필터, 적응형 노이즈 게이트, BPH 자기 상관, 일차, 편심, 리프트 앵글 진동각 계산)을 사용하여 메모리 내에서 마이크 오디오를 배타적으로 처리합니다. 원시 오디오 버퍼가 디스크에 기록, 저장되거나 외부 서버로 전송되는 일은 **절대 없습니다**.

## 2. 로컬 저장소
시계 보관함 항목, 6방위 COSC 측정 세션, 캘리버 프리셋, 노이즈 게이트 임계값, 설정은 Android Room 및 DataStore를 사용하여 기기에 로컬로 저장됩니다. 안드로이드 시스템 파일 선택기를 사용하여 언제든지 JSON 백업 및 CSV/PDF 보고서를 내보내거나 가져올 수 있습니다.

## 3. 선택적 Google 로그인 및 클라우드 동기화
Google 로그인(Android Credential Manager + Firebase Auth 테넌트 `chrono-beat-q1slc`) 및 Firestore 벤치 동기화(이름이 지정된 데이터베이스 `chrono-beat`)는 엄격히 선택 사항입니다. 로그인 및 동기화를 선택하면 구조화된 시계 보관함 프로필과 측정 세션 요약만 테넌트가 격리된 사용자 레코드 아래에 저장됩니다.

## 4. 선택적 AI 캘리버 검색 (Gemini 2.5 Flash)
**캘리버 분석**을 명시적으로 실행하면 입력한 레퍼런스 쿼리와 Android Photo Picker를 통해 선택한 다이얼/백케이스 사진이 캘리버 사양 식별 및 조정 가이드를 위해 Firebase AI Logic(`gemini-2.5-flash`)으로 전송됩니다. 백그라운드에서 상시 캡처가 수행되지 않습니다.

## 5. Google Play 결제
인앱 구독 및 평생 업그레이드(`chronobeat_pro_monthly`, `chronobeat_pro_yearly`, `chronobeat_pro_lifetime`)는 Google Play Billing을 통해 안전하게 처리됩니다. Northfield Software LTD는 결제 카드 번호를 수집하거나 저장하지 않습니다.

## 6. 데이터 삭제 및 연락처
ChronoBeat 내에서 직접 시계나 측정 세션을 삭제하고, 안드로이드 설정에서 로컬 앱 데이터를 지울 수 있으며, 선택적 클라우드 데이터의 삭제 요청은 **maanindersinghsidhu@gmail.com**으로 이메일을 보내주시기 바랍니다.
