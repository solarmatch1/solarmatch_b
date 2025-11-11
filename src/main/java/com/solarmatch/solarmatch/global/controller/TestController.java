package com.solarmatch.solarmatch.global.controller;

import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/test")
@Tag(name = "헬스 체크", description = "서버 상태 확인 및 테스트용 API")
public class TestController {

    @Autowired
    private DataSource dataSource;
    
    @Value("${aws.ses.access-key}")
    private String awsAccessKey;
    
    @Value("${aws.ses.secret-key}")
    private String awsSecretKey;
    
    @Value("${aws.ses.region}")
    private String awsRegion;
    
    @Value("${aws.ses.from-email}")
    private String fromEmail;
    
    @Value("${aws.sns.access-key}")
    private String awsSnsAccessKey;
    
    @Value("${aws.sns.secret-key}")
    private String awsSnsSecretKey;
    
    @Value("${aws.sns.region}")
    private String awsSnsRegion;
    
    @Value("${aws.sns.sender-id}")
    private String awsSnsSenderId;

    @Hidden
    @Operation(summary = "데이터베이스 연결 테스트", description = "RDS MySQL 데이터베이스 연결 상태를 확인합니다.")
    @GetMapping("/database")
    public Map<String, Object> testDatabaseConnection() {
        Map<String, Object> result = new HashMap<>();
        
        // 연결 정보 출력
        result.put("attemptingConnection", "Starting database connection test...");
        
        try (Connection connection = dataSource.getConnection()) {
            result.put("status", "success");
            result.put("message", "Database connection successful");
            result.put("database", connection.getCatalog());
            result.put("url", connection.getMetaData().getURL());
            result.put("driver", connection.getMetaData().getDriverName());
            result.put("driverVersion", connection.getMetaData().getDriverVersion());
            result.put("databaseProduct", connection.getMetaData().getDatabaseProductName());
            result.put("databaseVersion", connection.getMetaData().getDatabaseProductVersion());
            result.put("username", connection.getMetaData().getUserName());
            result.put("isValid", connection.isValid(5));
        } catch (SQLException e) {
            result.put("status", "error");
            result.put("message", "Database connection failed: " + e.getMessage());
            result.put("error", e.getClass().getSimpleName());
            result.put("sqlState", e.getSQLState());
            result.put("errorCode", e.getErrorCode());
            
            // 더 자세한 오류 정보
            if (e.getMessage().contains("Access denied")) {
                result.put("diagnosis", "IP 주소 접근 권한 문제 또는 잘못된 사용자 정보");
            } else if (e.getMessage().contains("UnknownHostException") || e.getMessage().contains("Name or service not known")) {
                result.put("diagnosis", "DNS 해석 실패 - 엔드포인트가 잘못되었을 수 있음");
            } else if (e.getMessage().contains("Connection refused") || e.getMessage().contains("Connection timed out")) {
                result.put("diagnosis", "네트워크 연결 문제 또는 포트 차단");
            }
        }
        
        return result;
    }

    @Operation(summary = "헬스 체크", description = "서버가 정상적으로 실행 중인지 확인합니다.")
    @GetMapping("/health")
    public Map<String, String> health() {
        Map<String, String> result = new HashMap<>();
        result.put("status", "UP");
        result.put("application", "SolarMatch API");
        return result;
    }
    
    @Hidden
    @Operation(summary = "AWS SES 설정 확인", description = "AWS SES 이메일 서비스 설정 상태를 확인합니다.")
    @GetMapping("/aws-config")
    public Map<String, Object> testAwsConfig() {
        Map<String, Object> result = new HashMap<>();
        
        // 보안을 위해 일부만 표시
        result.put("accessKey", maskString(awsAccessKey));
        result.put("secretKey", maskString(awsSecretKey));
        result.put("region", awsRegion);
        result.put("fromEmail", fromEmail);
        
        // 실제 로드된 값 확인 (기본값인지 체크)
        result.put("isAccessKeyDefault", "your-access-key".equals(awsAccessKey));
        result.put("isSecretKeyDefault", "your-secret-key".equals(awsSecretKey));
        
        // 환경 변수 직접 확인
        result.put("envAccessKey", maskString(System.getenv("AWS_SES_ACCESS_KEY")));
        result.put("envSecretKey", maskString(System.getenv("AWS_SES_SECRET_KEY")));
        
        return result;
    }
    
    @Hidden
    @Operation(summary = "AWS SNS 설정 확인", description = "AWS SNS SMS 서비스 설정 상태를 확인합니다.")
    @GetMapping("/aws-sns-config")
    public Map<String, Object> testAwsSnsConfig() {
        Map<String, Object> result = new HashMap<>();
        
        // 보안을 위해 일부만 표시
        result.put("accessKey", maskString(awsSnsAccessKey));
        result.put("secretKey", maskString(awsSnsSecretKey));
        result.put("region", awsSnsRegion);
        result.put("senderId", awsSnsSenderId);
        
        // 실제 로드된 값 확인 (기본값인지 체크)
        result.put("isAccessKeyDefault", "your-access-key".equals(awsSnsAccessKey));
        result.put("isSecretKeyDefault", "your-secret-key".equals(awsSnsSecretKey));
        
        // 중요: 리전 확인
        result.put("isRegionUsEast1", "us-east-1".equals(awsSnsRegion));
        result.put("regionWarning", awsSnsRegion.startsWith("ap-") ? 
            "경고: 아시아 리전은 SMS를 지원하지 않습니다. us-east-1을 사용하세요." : null);
        
        // 환경 변수 직접 확인
        result.put("envAccessKey", maskString(System.getenv("AWS_SNS_ACCESS_KEY")));
        result.put("envSecretKey", maskString(System.getenv("AWS_SNS_SECRET_KEY")));
        result.put("envRegion", System.getenv("AWS_SNS_REGION"));
        
        return result;
    }
    
    private String maskString(String value) {
        if (value == null || value.length() < 8) {
            return "***" + (value != null ? value.substring(Math.max(0, value.length() - 3)) : "null");
        }
        return value.substring(0, 4) + "***" + value.substring(value.length() - 4);
    }
}
