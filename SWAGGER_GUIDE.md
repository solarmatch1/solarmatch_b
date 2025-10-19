# 📚 SolarMatch API Swagger 문서

## 🚀 접속 방법

배포 후 다음 URL로 Swagger UI에 접속할 수 있습니다:

### HTTPS (프로덕션)

```
https://api.solarmatch.co.kr/swagger-ui.html
```

### 로컬 개발 환경

```
http://localhost:8080/swagger-ui.html
```

---

## 📋 API 문서 엔드포인트

### Swagger UI (웹 인터페이스)

- **URL**: `/swagger-ui.html`
- **설명**: 대화형 API 문서 및 테스트 도구

### OpenAPI JSON

- **URL**: `/api-docs`
- **설명**: OpenAPI 3.0 형식의 JSON 문서

---

## 🔍 주요 API 그룹

### 1️⃣ 이메일 인증

**태그**: `이메일 인증`

- `POST /api/email/send-verification` - 이메일 인증 코드 전송
- `POST /api/email/verify-code` - 인증 코드 확인
- `GET /api/email/check-verification` - 이메일 인증 상태 확인
- `DELETE /api/email/cleanup-expired` - 만료된 인증 코드 정리
- `GET /api/email/debug/get-code` - [개발용] 인증 코드 조회

### 2️⃣ 테스트 및 헬스 체크

**태그**: `테스트 및 헬스 체크`

- `GET /api/test/health` - 서버 헬스 체크
- `GET /api/test/database` - 데이터베이스 연결 테스트
- `GET /api/test/aws-config` - AWS SES 설정 확인

### 3️⃣ 데이터베이스 진단 (개발용)

**태그**: `데이터베이스 진단`

- `GET /api/dbtest/direct` - 직접 DB 연결 테스트
- `GET /api/dbtest/info` - 시스템 정보 조회
- `GET /api/dbtest/test-connection` - 상세 연결 테스트
- `GET /api/dbtest/test-admin` - Admin 계정 연결 테스트

---

## 🎯 Swagger UI 사용 방법

### 1. API 테스트하기

1. Swagger UI 페이지 접속
2. 테스트하고 싶은 API 선택
3. **"Try it out"** 버튼 클릭
4. 파라미터 입력
5. **"Execute"** 버튼 클릭
6. 응답 확인

### 2. 요청 예시 (이메일 인증 코드 전송)

**Request Body:**

```json
{
  "email": "user@example.com"
}
```

**Response (성공):**

```json
{
  "success": true,
  "message": "인증 코드가 이메일로 전송되었습니다.",
  "data": null
}
```

### 3. 인증 코드 확인 예시

**Request Body:**

```json
{
  "email": "user@example.com",
  "verificationCode": "123456"
}
```

**Response (성공):**

```json
{
  "success": true,
  "message": "이메일 인증이 완료되었습니다.",
  "data": null
}
```

---

## ⚙️ 설정 정보

### Swagger 설정

- **Swagger UI 경로**: `/swagger-ui.html`
- **API Docs 경로**: `/api-docs`
- **태그 정렬**: 알파벳순
- **작업 정렬**: 알파벳순
- **요청 시간 표시**: 활성화

### 서버 정보

- **프로덕션**: `https://api.solarmatch.co.kr`
- **로컬**: `http://localhost:8080`

---

## 📦 포함된 라이브러리

- **SpringDoc OpenAPI**: `2.6.0`
- **OpenAPI Specification**: `3.0`

---

## 🛠️ 개발자 참고사항

### 새 API 추가 시 문서화 방법

1. **컨트롤러에 태그 추가**

```java
@Tag(name = "카테고리 이름", description = "카테고리 설명")
public class MyController {
```

2. **메소드에 Operation 추가**

```java
@Operation(summary = "API 요약", description = "API 상세 설명")
@GetMapping("/endpoint")
public ResponseEntity<?> myMethod() {
```

3. **파라미터 설명 추가**

```java
@Parameter(description = "파라미터 설명") @RequestParam String param
```

### 프로덕션 배포 전 확인사항

- [ ] 모든 API에 `@Operation` 어노테이션 추가
- [ ] Request/Response DTO에 설명 추가 (필요 시)
- [ ] 민감한 정보 노출 방지 확인
- [ ] 에러 응답 문서화 확인

---

## 🔗 유용한 링크

- **OpenAPI Specification**: https://swagger.io/specification/
- **SpringDoc Documentation**: https://springdoc.org/
- **Swagger UI GitHub**: https://github.com/swagger-api/swagger-ui

---

## 📝 버전 정보

- **API Version**: 1.0.0
- **SpringDoc Version**: 2.6.0
- **Last Updated**: 2025-10-19
