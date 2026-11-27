# 🐱 출첵핸냐 (Check-cat)

> **수업 시작 10분 전부터 10분 후까지, 놓치기 쉬운 대학생 출석 체크를 똑똑하게 챙겨주는 안드로이드 앱**

---

## 📌 프로젝트 소개
**출첵핸냐**는 바쁜 대학 생활 속에서 강의 출석 인정 시간을 놓치지 않도록 도와주는 실시간 출석 알림 및 시간표 관리 애플리케이션입니다.  
간편한 시작부터 오늘의 시간표 조회, 출석 인정 구간(수업 시작 10분 전 ~ 시작 후 10분) 실시간 카운트다운, 푸시 알림 및 학교 출석 앱 연동까지 한 번에 제공합니다.

---

## ✨ 주요 기능

### 1. 간편 시작 (`SignupActivity`)
- 복잡한 아이디/비밀번호 절차 없이 **사용자 이름만 입력**하여 빠르고 간편하게 앱을 시작할 수 있습니다.

### 2. 실시간 출석 대시보드 (`MainActivity`)
- **오늘의 출석 타이머**: 현재 출석 가능한 수업의 남은 시간을 실시간 카운트다운(`MM:SS`)으로 보여줍니다.
- **출석 인정 구간 관리**: 수업 시작 **10분 전부터 시작 후 10분까지(총 20분)** 동안만 출석 버튼이 활성화되며, 시작 및 마감 시점에 맞춤 푸시 알림을 전송합니다.
- **원클릭 출석 앱 실행**: `출석 체크하기` 버튼을 누르면 교내 출석 체크 앱(`kr.ac.ulsan.campusrock`)으로 바로 연결됩니다.
- **오늘의 시간표 & 출석 현황**: 오늘 날짜와 요일에 해당하는 수업 목록과 출석/지각/결석 현황을 한눈에 확인할 수 있습니다.

### 3. 시간표 등록 (`TimeTableActivity`)
- 과목명, 요일, 교시(시간), 강의실을 입력해 임시 목록에서 미리 확인한 뒤 한 번에 저장할 수 있습니다.
- 추가된 수업 카드를 **길게 눌러(Long-press)** 간편하게 취소 및 삭제할 수 있습니다.

### 4. 등록된 시간표 목록 (`TimeTableListActivity`)
- 지금까지 기기에 저장해 둔 전체 수업 스케줄을 한눈에 모아보고 관리할 수 있습니다.

---

## 🛠️ 기술 스택
- **Language**: Java
- **Platform**: Android SDK (`androidx.appcompat`, `ConstraintLayout`, `CardView`)
- **Local Storage**: `SharedPreferences` 기반 시간표 데이터 영구 저장 (`TimetableManager`)
- **Notification**: `NotificationCompat` 및 `NotificationChannel`을 활용한 출석 시작/마감 알림 (`NotificationHelper`)

---

## 📂 주요 파일 구조
```text
com.example.termproject
├── SignupActivity.java          # 이름 입력 기반 간편 시작 화면
├── MainActivity.java            # 메인 대시보드, 실시간 20분 출석 타이머 및 오늘의 시간표
├── TimeTableActivity.java       # 시간표 입력, 미리보기 및 일괄 등록 화면
├── TimeTableListActivity.java   # 전체 등록된 시간표 목록 조회 화면
├── TimetableManager.java        # 시간표 데이터 모델 및 로컬 저장/조회 관리
└── NotificationHelper.java      # 출석 인정 시작/마감 푸시 알림 처리
