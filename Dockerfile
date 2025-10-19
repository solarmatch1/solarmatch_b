# GitHub Actions에서 이미 빌드된 JAR 파일을 사용
FROM eclipse-temurin:17-jdk-alpine

WORKDIR /app

# GitHub Actions에서 빌드된 jar 파일 복사
COPY target/*.jar app.jar

# 포트 노출 (Spring Boot 기본 8080)
EXPOSE 8080

# 애플리케이션 실행
ENTRYPOINT ["java", "-jar", "app.jar"]
