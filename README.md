# Mabinogi Farm Manager

**마비노기 탈틴 농장 납품 매니저**

탈틴 농장의 일일 납품과 주간 목표, 생산품 제작 및 작물 준비를 한눈에 관리하는 Windows 데스크톱 프로그램입니다.

[다운로드](#다운로드) · [주요 기능](#주요-기능) · [사용 방법](#사용-방법) · [문의 및 피드백](#문의-및-피드백)

## 다운로드

**[Windows 무설치 버전 v0.4.2 다운로드](https://github.com/hw1hwa33/Mabinogi-Farm-Manager/releases/tag/v0.4.2)**

1. Releases 페이지에서 `MabiFarmManager-v0.4.2-Windows-x64-portable.zip`을 다운로드합니다.
2. 원하는 폴더에 압축을 풉니다.
3. `MabiFarmManager.exe`를 실행합니다.

> Windows 64비트 지원 · 별도의 Java 설치나 로그인 불필요
>
> `app` 및 `runtime` 폴더는 실행 파일과 함께 보관해 주세요. Source code ZIP과 `.sha256` 파일은 일반 사용자에게 필수 파일이 아닙니다.

## 실행 화면

![오늘의 농장](docs/home.png)

<details>
<summary>제작 · 작물 준비 화면 보기</summary>

![제작 · 작물 준비](docs/preparation.png)

</details>

## 주요 기능

| 기능 | 설명 |
| --- | --- |
| 일일 납품 관리 | 32종 납품 의뢰 중 원하는 의뢰를 등록하고 반복 목표·완료 횟수 관리 |
| 납품품 확보 체크 | 남은 납품품과 실제 부족량 자동 합산, 제작 화면으로 이동 |
| 제작 · 작물 준비 | 생산품별 제작 레시피 및 여러 의뢰에 필요한 작물 수량 합산 |
| 제작 완료 연동 | 제작 완료 시 사용한 작물만 기록된 확보량에서 차감 |
| 주간 농부 목표 | 초보·숙련·고수 3종 목표 체크 및 주간 자동 초기화 |
| 일일 초기화 설정 | 일일 완료 횟수 자동 초기화, 기존 목표와 확보 기록 보존 |
| 선택 기능 | 씨앗·영양제 준비, 수요일 상점 할인 안내, 품질별 선수금 참고 및 골드 기록 |
| 프로그램 업데이트 | 새 정식 릴리즈를 자동으로 다운로드하고, 설정에서 적용 및 재시작 |

## 사용 방법

1. 오늘 진행할 납품 의뢰를 추가하고 목표 횟수를 설정합니다.
2. '오늘 납품할 물품'에서 이미 보유한 완제품을 확보 체크합니다.
3. 제작 · 작물 준비 화면에서 부족한 생산품의 재료를 확인하고, 직접 제작했다면 제작 완료를 체크합니다.
4. 게임에서 실제 납품을 마치면 해당 의뢰의 1회 완료 버튼을 누릅니다.

- 보상 입력과 상세 재고 입력은 필수가 아닙니다.
- 주간 농부 목표는 매주 목요일 오전 7시(KST)에 자동 초기화됩니다.
- 일일 자동 초기화 시각은 기본 오전 7시(KST)이며, 설정에서 변경하거나 끌 수 있습니다. 게임에서 실제 초기화되는 시각은 확인이 필요합니다.

## 업데이트 및 보안

- 새 정식 릴리즈 ZIP을 자동으로 내려받아 SHA-256을 검증합니다. 설정에서 사용자가 적용을 승인하면 재시작하며 기존 체크와 설정을 유지합니다.
- 계획과 체크는 사용자의 PC에 저장됩니다. 마비노기 계정 정보나 게임 프로세스에 접근하지 않으며 경매장 API를 사용하지 않습니다.
- Windows EXE는 코드 서명되지 않았으므로 SmartScreen 경고가 발생할 수 있습니다. 릴리즈에 공개된 SHA-256은 다운로드한 파일의 동일성을 확인하는 용도입니다.
- 본 프로그램은 넥슨의 공식 서비스와 무관한 개인 개발 비공식 도구입니다.
- 재료 요구량은 참고 데이터이며 실제 게임 의뢰·제한·보상·가격을 우선 확인해 주세요. 기본 수확량은 씨앗당 1개로 가정하며 수요일 할인 적용 여부는 게임에서 확인해 주세요.

데이터 출처: [공식 농장 개편](https://mabinogi.nexon.com/page/news/notice_view.asp?id=4893212) · [생활 시즌 개편](https://mabinogi.nexon.com/m/news/notice_view.asp?id=4893805) · [마비쿠마](https://mabi.spkuma.com/taltin-farm-calculator) · [쉼플레이스](https://mabinogi.shimplace.com/infocenter/npc/detail.php?n=95) · [라바뉴](https://labanyu.com/life/delivery-calc)

## 개발 및 변경 내역

- 개발 환경: Java 17 호환 · Swing (Windows 빌드: JDK 21)
- [빌드 스크립트](build-windows.ps1) · [버전별 변경 내역](https://github.com/hw1hwa33/Mabinogi-Farm-Manager/releases)

Windows PowerShell에서 다음 명령으로 빌드, 테스트 및 포터블 패키징을 진행합니다.

```powershell
.\build-windows.ps1
```

## 문의 및 피드백

사용 중 불편한 점이나 개선 아이디어는 [GitHub Issues](https://github.com/hw1hwa33/Mabinogi-Farm-Manager/issues)에 남겨 주세요.

**제작: LT 금휘화**
