# Java Code Visualizer

Java 소스 코드를 분석하여 클래스 간의 관계를 시각적으로 보여주는 GUI 애플리케이션입니다.

## 프로젝트 소개

Java 프로젝트 폴더를 불러오면 `.java` 파일들을 파싱하여 클래스 다이어그램을 자동으로 생성합니다.  
`extends`, `implements`, `has-a`, `uses` 네 가지 관계를 색상으로 구분해 그래프로 표시하며,  
클래스 간 의존 관계를 한눈에 파악할 수 있습니다.

### 주요 기능

- **클래스 다이어그램 자동 생성** : 폴더 내 모든 `.java` 파일을 파싱해 관계 그래프를 그립니다.
- **관계 유형별 색상 구분**
  - 빨강 — `extends` (상속)
  - 초록 — `implements` (인터페이스 구현)
  - 노랑 — `has-a` (필드로 보유)
  - 하늘 — `uses` (메서드 내 사용)
- **필터** : 관계 유형별 체크박스로 원하는 관계만 표시
- **Impact Analysis** : 특정 클래스를 변경했을 때 영향받는 클래스를 빨간색으로 강조
- **탭 방식 멀티뷰** : 클래스를 더블클릭하면 해당 클래스만의 포커스 탭이 열림
- **소스 코드 뷰어** : 파일 탐색기에서 `.java` 파일을 더블클릭하면 소스 코드 확인 가능
- **줌 & 패닝** : 마우스 휠로 확대/축소, 드래그로 화면 이동
- **PNG 저장** : 현재 그래프를 이미지로 저장 (File → Save as PNG)

## 프로젝트 구조

```
CodeVisualizer/
└── visualizer/
    ├── CodeVisualizer.java      # 메인 프레임 (진입점)
    ├── model/
    │   ├── ClassNode.java       # 클래스 노드 데이터 모델
    │   └── RelationshipEdge.java # 관계 엣지 데이터 모델
    ├── parser/
    │   └── CodeParser.java      # .java 파일 파싱 및 관계 분석
    └── ui/
        ├── GraphPanel.java      # 그래프 렌더링 및 인터랙션 패널
        └── RepeatableMenuItem.java # 커스텀 메뉴 아이템

ex6_1/                           # USB 디바이스 계층 구조 실습 예제
└── device/
    ├── device/  (Device, S22, MP3, TV)
    ├── usb/     (USB, USBA, USBC)
    └── hub/     (USBhub, Main)
```

## 실행 방법

### 요구 사항

- Java 11 이상
- IntelliJ IDEA (권장) 또는 javac

### IntelliJ IDEA에서 실행

1. 이 레포지토리를 클론합니다.
   ```bash
   git clone git@github.com:ChoSubeom/java_project.git
   ```
2. IntelliJ IDEA에서 `CodeVisualizer` 폴더를 프로젝트로 엽니다.
3. `visualizer/CodeVisualizer.java`의 `main` 메서드를 실행합니다.

### 커맨드라인에서 실행

```bash
cd CodeVisualizer
javac -d out visualizer/**/*.java visualizer/*.java
java -cp out visualizer.CodeVisualizer
```

### 사용 방법

1. 프로그램 실행 후 메뉴에서 **File → Open Project...** 클릭
2. 분석할 Java 프로젝트 폴더 선택
3. 클래스 다이어그램이 자동으로 생성됩니다.
4. 왼쪽 패널의 체크박스로 관계 유형을 필터링할 수 있습니다.
5. 노드를 클릭하면 해당 클래스의 연결 관계를 강조 표시합니다.
6. 노드를 더블클릭하면 해당 클래스 중심의 포커스 뷰 탭이 열립니다.

## 개발 환경

- Language : Java
- UI Framework : Java Swing
- IDE : IntelliJ IDEA
- 학번 : 12223822
