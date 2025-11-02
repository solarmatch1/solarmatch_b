# AWS SNS SMS 설정 가이드

이 문서는 SolarMatch 프로젝트에서 AWS SNS를 사용하여 SMS 인증 기능을 설정하는 방법을 설명합니다.

## 📋 목차

1. [AWS SNS 설정](#1-aws-sns-설정)
2. [환경 변수 설정](#2-환경-변수-설정)
3. [데이터베이스 테이블 생성](#3-데이터베이스-테이블-생성)
4. [Maven 의존성 설치](#4-maven-의존성-설치)
5. [API 테스트](#5-api-테스트)
6. [주의사항](#6-주의사항)

---

## 1. AWS SNS 설정

### 1.1 AWS 계정 및 IAM 사용자 생성

1. **AWS Console 로그인**

   - https://console.aws.amazon.com/ 접속

2. **IAM 사용자 생성**

   - IAM 콘솔로 이동 (https://console.aws.amazon.com/iam/)
   - 왼쪽 메뉴에서 "사용자" 클릭
   - "사용자 추가" 버튼 클릭
   - 사용자 이름 입력 (예: `solarmatch-sns-user`)
   - "액세스 키 - 프로그래밍 방식 액세스" 선택
   - "다음" 클릭

3. **권한 설정**

   - "기존 정책 직접 연결" 선택
   - 검색창에 "SNS" 입력
   - `AmazonSNSFullAccess` 정책 선택 (또는 커스텀 정책 생성)
   - "다음" 클릭하여 사용자 생성 완료

4. **액세스 키 저장**
   - 생성된 `액세스 키 ID`와 `비밀 액세스 키`를 안전한 곳에 저장
   - ⚠️ **중요**: 비밀 액세스 키는 이 시점에만 확인 가능합니다!

### 1.2 SNS SMS 샌드박스 해제 (중요!)

AWS SNS는 기본적으로 **샌드박스 모드**로 시작됩니다. 샌드박스 모드에서는 인증된 전화번호로만 SMS를 보낼 수 있습니다.

1. **SNS 콘솔 접속**

   - https://console.aws.amazon.com/sns/
   - 리전을 `ap-northeast-2 (서울)`로 변경

2. **SMS 설정으로 이동**

   - 왼쪽 메뉴에서 **"Text messaging (SMS)"** 클릭
   - 또는 **"Mobile"** > **"Text messaging (SMS)"** 클릭
   - "SMS sandbox" 또는 "Sandbox destination phone numbers" 섹션 확인

3. **프로덕션 액세스 요청**

   **메뉴 찾기:**

   - "Text messaging (SMS)" 페이지 상단의 **"Request production access"** 버튼
   - 또는 샌드박스 알림 배너의 링크 클릭
   - 또는 좌측 메뉴 **"Account"** > **"Text messaging preferences"** 에서 요청

   **양식 작성:**

   - **사용 사례**: Transactional (거래 메시지)
   - **메시지 유형**: One-time password (일회용 비밀번호)
   - **월간 예상 SMS 발송량**: 예상치 입력
   - **대상 국가**: 대한민국 선택
   - **상세 설명**: "사용자 회원가입 및 로그인 시 본인 인증을 위한 SMS 인증 코드 발송"
   - 제출 후 AWS 검토 대기 (보통 24시간 이내 승인)

### 1.3 테스트용 전화번호 추가 (샌드박스 모드인 경우)

샌드박스 모드에서 테스트하려면:

1. SNS 콘솔 > "문자 메시징(SMS)" > "샌드박스"
2. "전화번호 추가" 버튼 클릭
3. 테스트할 전화번호 입력 (국제 형식: +821012345678)
4. 인증 코드 받아서 확인
5. 해당 번호로 SMS 테스트 가능

### 1.4 SMS 지출 한도 설정 (선택사항)

1. SNS 콘솔 > "문자 메시징(SMS)" > "설정"
2. "계정 지출 한도" 섹션에서 월간 한도 설정
3. 예산 초과 방지를 위해 적절한 한도 설정 권장

---

## 2. 환경 변수 설정

### 2.1 .env 파일 생성 (권장)

프로젝트 루트 디렉토리에 `.env` 파일을 생성하고 다음 내용을 추가합니다:

```properties
# AWS SNS Configuration
AWS_SNS_ACCESS_KEY=your-access-key-here
AWS_SNS_SECRET_KEY=your-secret-key-here
AWS_SNS_REGION=ap-northeast-2
AWS_SNS_SENDER_ID=SolarMatch
```

**각 항목 설명:**

- `AWS_SNS_ACCESS_KEY`: IAM 사용자의 액세스 키 ID
- `AWS_SNS_SECRET_KEY`: IAM 사용자의 비밀 액세스 키
- `AWS_SNS_REGION`: AWS 리전 (서울: ap-northeast-2)
- `AWS_SNS_SENDER_ID`: SMS 발신자 표시 이름 (일부 국가에서만 지원, 한국은 미지원)

### 2.2 application.properties 확인

`src/main/resources/application.properties` 파일에 이미 다음 설정이 추가되어 있습니다:

```properties
# AWS SNS Configuration for SMS
aws.sns.access-key=${AWS_SNS_ACCESS_KEY:your-access-key}
aws.sns.secret-key=${AWS_SNS_SECRET_KEY:your-secret-key}
aws.sns.region=${AWS_SNS_REGION:ap-northeast-2}
aws.sns.sender-id=${AWS_SNS_SENDER_ID:SolarMatch}
```

### 2.3 시스템 환경 변수 설정 (대안)

Windows PowerShell:

```powershell
$env:AWS_SNS_ACCESS_KEY="your-access-key-here"
$env:AWS_SNS_SECRET_KEY="your-secret-key-here"
$env:AWS_SNS_REGION="ap-northeast-2"
```

Linux/Mac:

```bash
export AWS_SNS_ACCESS_KEY="your-access-key-here"
export AWS_SNS_SECRET_KEY="your-secret-key-here"
export AWS_SNS_REGION="ap-northeast-2"
```

---

## 3. 데이터베이스 테이블 생성

### 3.1 SQL 스크립트 실행

`sql/create_sms_verification_table.sql` 파일을 데이터베이스에 실행합니다:

```sql
CREATE TABLE IF NOT EXISTS sms_verification (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    phone_number VARCHAR(20) NOT NULL COMMENT '전화번호 (국제 형식)',
    code VARCHAR(6) NOT NULL COMMENT '인증 코드 (6자리)',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '생성 시간',
    expires_at TIMESTAMP NOT NULL COMMENT '만료 시간',
    is_verified BOOLEAN NOT NULL DEFAULT FALSE COMMENT '인증 완료 여부',
    INDEX idx_phone_number (phone_number),
    INDEX idx_expires_at (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 3.2 MySQL 실행 방법

```bash
mysql -h your-database-host -u your-username -p your-database-name < sql/create_sms_verification_table.sql
```

또는 MySQL Workbench, DBeaver 등의 툴을 사용하여 실행할 수 있습니다.

---

## 4. Maven 의존성 설치

프로젝트에 AWS SNS SDK가 이미 추가되어 있습니다. Maven 의존성을 업데이트하려면:

```bash
mvn clean install
```

또는 IntelliJ IDEA의 경우:

- Maven 탭 > Reload All Maven Projects 클릭

---

## 5. API 테스트

### 5.1 애플리케이션 실행

```bash
mvn spring-boot:run
```

### 5.2 Swagger UI 접속

브라우저에서 Swagger UI에 접속합니다:

```
http://localhost:8080/swagger-ui.html
```

### 5.3 API 엔드포인트

#### 📤 SMS 인증 코드 전송

```
POST /api/sms/send-verification
```

**Request Body:**

```json
{
  "phoneNumber": "+821012345678"
}
```

**Response:**

```json
{
  "success": true,
  "message": "SMS 인증 코드가 전송되었습니다.",
  "data": "SMS 인증 코드가 전송되었습니다."
}
```

#### ✅ SMS 인증 코드 검증

```
POST /api/sms/verify
```

**Request Body:**

```json
{
  "phoneNumber": "+821012345678",
  "code": "123456"
}
```

**Response:**

```json
{
  "success": true,
  "message": "인증이 완료되었습니다.",
  "data": "인증이 완료되었습니다."
}
```

#### 🔍 인증 여부 확인

```
GET /api/sms/check-verified?phoneNumber=+821012345678
```

**Response:**

```json
{
  "success": true,
  "message": "Success",
  "data": true
}
```

#### 🔧 개발용: 인증 코드 조회

```
GET /api/sms/debug/get-code?phoneNumber=+821012345678
```

**Response:**

```json
{
  "success": true,
  "message": "Success",
  "data": "123456"
}
```

### 5.4 cURL 테스트 예제

**SMS 전송:**

```bash
curl -X POST http://localhost:8080/api/sms/send-verification \
  -H "Content-Type: application/json" \
  -d '{"phoneNumber": "+821012345678"}'
```

**인증 검증:**

```bash
curl -X POST http://localhost:8080/api/sms/verify \
  -H "Content-Type: application/json" \
  -d '{"phoneNumber": "+821012345678", "code": "123456"}'
```

---

## 6. 주의사항

### 6.1 전화번호 형식

- **반드시 국제 형식으로 입력해야 합니다**
- 한국 번호의 경우: `+82`로 시작
- 예시:
  - ✅ 올바른 형식: `+821012345678`
  - ❌ 잘못된 형식: `010-1234-5678`, `01012345678`, `821012345678`

### 6.2 SMS 요금

- AWS SNS SMS는 **유료 서비스**입니다
- 한국 SMS 요금: 약 $0.06 USD per message (변동 가능)
- 요금 확인: https://aws.amazon.com/sns/sms-pricing/
- 예산 설정 및 모니터링 권장

### 6.3 발송 제한

- AWS SNS는 기본적으로 발송 속도 제한이 있습니다
- 샌드박스 모드: 제한적인 발송만 가능
- 프로덕션 모드: 더 높은 한도 (필요시 AWS에 증량 요청 가능)

### 6.4 보안

- **절대 AWS 키를 Git에 커밋하지 마세요!**
- `.env` 파일은 `.gitignore`에 추가되어 있는지 확인
- 프로덕션 환경에서는 AWS Secrets Manager 또는 Parameter Store 사용 권장

### 6.5 로깅

- 전화번호는 로그에 마스킹 처리됩니다 (예: `+8210****5678`)
- 민감한 정보가 로그에 노출되지 않도록 주의

### 6.6 인증 코드 유효시간

- 인증 코드는 생성 후 **3분간 유효**합니다
- 만료된 코드는 자동으로 거부됩니다
- 정기적으로 `/api/sms/cleanup` 엔드포인트를 호출하여 만료된 코드 정리 권장

### 6.7 한국에서의 제약사항

- **Sender ID 미지원**: 한국은 발신자 ID(SenderID) 기능을 지원하지 않습니다
- SMS는 무작위 번호로 발송됩니다
- 메시지에 서비스명을 포함하는 것을 권장 (예: `[SolarMatch] 인증번호: 123456`)

---

## 📞 문제 해결

### 문제: SMS가 전송되지 않음

1. AWS 자격 증명이 올바른지 확인
2. IAM 사용자에게 SNS 권한이 있는지 확인
3. SNS 샌드박스 모드인 경우 전화번호가 인증되었는지 확인
4. 로그를 확인하여 오류 메시지 확인

### 문제: "InvalidParameter" 오류

- 전화번호가 국제 형식인지 확인 (+821012345678)
- 지원되는 국가인지 확인

### 문제: "Throttling" 오류

- 발송 속도 제한 초과
- 잠시 대기 후 재시도
- AWS에 한도 증량 요청 고려

---

## 🔗 참고 자료

- [AWS SNS 공식 문서](https://docs.aws.amazon.com/sns/)
- [AWS SNS SMS 가이드](https://docs.aws.amazon.com/sns/latest/dg/sns-mobile-phone-number-as-subscriber.html)
- [AWS SDK for Java v2](https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/home.html)
- [AWS SNS SMS 요금](https://aws.amazon.com/sns/sms-pricing/)

---

## ✅ 체크리스트

설정 완료 체크리스트:

- [ ] AWS IAM 사용자 생성 및 SNS 권한 부여
- [ ] 액세스 키 발급 및 안전하게 저장
- [ ] 환경 변수 설정 (.env 파일 또는 시스템 환경 변수)
- [ ] SNS 샌드박스 해제 요청 (또는 테스트 번호 추가)
- [ ] 데이터베이스 테이블 생성
- [ ] Maven 의존성 설치
- [ ] 애플리케이션 실행 및 Swagger 접속 확인
- [ ] SMS 전송 테스트
- [ ] 인증 코드 검증 테스트

---

설정 과정에서 문제가 발생하면 로그를 확인하거나 개발팀에 문의하세요.
