package com.solarmatch.solarmatch.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/dbtest")
@Tag(name = "데이터베이스 진단", description = "데이터베이스 연결 상세 진단 API (개발용)")
public class DatabaseTestController {

    @Operation(summary = "[개발용] 직접 DB 연결 테스트", description = "JDBC로 직접 데이터베이스에 연결하여 테스트합니다.")
    @GetMapping("/direct")
    public Map<String, Object> testDirectConnection() {
        Map<String, Object> result = new HashMap<>();
        
        String url = "jdbc:mysql://solarmatch.cxaw8iyoibb9.ap-northeast-2.rds.amazonaws.com:3306/solarmatch?useSSL=false&serverTimezone=Asia/Seoul&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=utf8&autoReconnect=true&failOverReadOnly=false&maxReconnects=10";
        String username = "admin";
        String password = "rkqldk0504!";
        
        result.put("attemptingConnection", "Starting database connection test...");
        
        try (Connection connection = DriverManager.getConnection(url, username, password)) {
            result.put("status", "success");
            result.put("message", "Direct database connection successful");
            result.put("database", connection.getCatalog());
            result.put("url", connection.getMetaData().getURL());
            result.put("driver", connection.getMetaData().getDriverName());
            result.put("username", connection.getMetaData().getUserName());
            result.put("connectionTimeout", connection.getNetworkTimeout());
        } catch (SQLException e) {
            result.put("status", "error");
            result.put("message", "Database connection failed: " + e.getMessage());
            result.put("error", e.getClass().getSimpleName());
            result.put("sqlState", e.getSQLState());
            result.put("errorCode", e.getErrorCode());
            
            // 추가 진단 정보
            if (e.getErrorCode() == 1045) {
                result.put("diagnosis", "IP 주소 접근 권한 문제 또는 잘못된 사용자 정보");
                result.put("suggestions", new String[]{
                    "AWS RDS 보안 그룹에서 현재 IP 주소 허용 확인",
                    "MySQL 사용자 권한 및 호스트 설정 확인",
                    "비밀번호 정확성 재확인"
                });
            }
        }
        
        return result;
    }
    
    @Operation(summary = "[개발용] 시스템 정보 조회", description = "서버의 시스템 정보를 조회합니다.")
    @GetMapping("/info")
    public Map<String, Object> getConnectionInfo() {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 시스템 정보
            result.put("javaVersion", System.getProperty("java.version"));
            result.put("osName", System.getProperty("os.name"));
            result.put("osVersion", System.getProperty("os.version"));
            result.put("userHome", System.getProperty("user.home"));
            
            // 네트워크 정보
            result.put("userTimezone", System.getProperty("user.timezone"));
            
            // 현재 IP 확인을 위한 추가 정보
            result.put("javaClassPath", System.getProperty("java.class.path"));
            result.put("fileEncoding", System.getProperty("file.encoding"));
            
        } catch (Exception e) {
            result.put("error", e.getMessage());
        }
        
        return result;
    }
    
    @GetMapping("/test-connection")
    public Map<String, Object> testConnectionWithDetails() {
        Map<String, Object> result = new HashMap<>();
        
        String url = "jdbc:mysql://solarmatch.cxaw8iyoibb9.ap-northeast-2.rds.amazonaws.com:3306/solarmatch?useSSL=false&serverTimezone=Asia/Seoul&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=utf8&autoReconnect=true&failOverReadOnly=false&maxReconnects=10";
        String username = "admin";
        String password = "rkqldk0504!";
        
        result.put("testTime", java.time.LocalDateTime.now().toString());
        result.put("connectionUrl", url);
        result.put("username", username);
        result.put("passwordMasked", password.replaceAll(".", "*"));
        
        // 여러 가지 연결 시도
        try {
            // 1. 기본 연결 테스트
            result.put("attemptingConnection", "Starting detailed connection test...");
            
            try (Connection connection = DriverManager.getConnection(url, username, password)) {
                result.put("status", "success");
                result.put("message", "Database connection successful!");
                result.put("database", connection.getCatalog());
                result.put("url", connection.getMetaData().getURL());
                result.put("driver", connection.getMetaData().getDriverName());
                result.put("username", connection.getMetaData().getUserName());
                result.put("connectionTimeout", connection.getNetworkTimeout());
                result.put("autoCommit", connection.getAutoCommit());
                
                // 데이터베이스 버전 정보
                result.put("databaseVersion", connection.getMetaData().getDatabaseProductVersion());
                result.put("driverVersion", connection.getMetaData().getDriverVersion());
                
            } catch (SQLException e) {
                result.put("status", "error");
                result.put("message", "Database connection failed: " + e.getMessage());
                result.put("error", e.getClass().getSimpleName());
                result.put("sqlState", e.getSQLState());
                result.put("errorCode", e.getErrorCode());
                
                // 상세한 오류 분석
                if (e.getErrorCode() == 1045) {
                    result.put("diagnosis", "MySQL 접근 거부 - 사용자 권한 또는 비밀번호 문제");
                    result.put("possibleCauses", new String[]{
                        "MySQL 사용자 'admin'이 현재 IP에서 접근 권한이 없음",
                        "비밀번호가 틀림",
                        "사용자 계정이 존재하지 않음",
                        "MySQL 서버가 해당 호스트에서의 연결을 거부"
                    });
                    result.put("suggestions", new String[]{
                        "AWS RDS에서 MySQL 사용자 권한 확인",
                        "비밀번호 재확인",
                        "새로운 사용자 생성 시도"
                    });
                }
                
                // 연결 문자열 테스트
                result.put("connectionStringTest", "Testing different connection parameters...");
            }
            
        } catch (Exception e) {
            result.put("status", "error");
            result.put("message", "Unexpected error: " + e.getMessage());
            result.put("error", e.getClass().getSimpleName());
        }
        
        return result;
    }
    
    @GetMapping("/test-admin")
    public Map<String, Object> testAdminConnection() {
        Map<String, Object> result = new HashMap<>();
        
        String url = "jdbc:mysql://solarmatch.cxaw8iyoibb9.ap-northeast-2.rds.amazonaws.com:3306/solarmatch?useSSL=false&serverTimezone=Asia/Seoul&allowPublicKeyRetrieval=true&useUnicode=true&characterEncoding=utf8&autoReconnect=true&failOverReadOnly=false&maxReconnects=10";
        String username = "admin";
        String password = "rkqldk0504!";
        
        result.put("testTime", java.time.LocalDateTime.now().toString());
        result.put("connectionUrl", url);
        result.put("username", username);
        result.put("passwordMasked", password.replaceAll(".", "*"));
        result.put("passwordSpecialChars", "비밀번호에 특수문자 '!' 포함됨");
        
        try {
            result.put("attemptingConnection", "Testing admin user with special character password...");
            
            try (Connection connection = DriverManager.getConnection(url, username, password)) {
                result.put("status", "success");
                result.put("message", "Admin user connection successful!");
                result.put("database", connection.getCatalog());
                result.put("username", connection.getMetaData().getUserName());
                result.put("diagnosis", "admin 사용자도 정상 작동 - 특수문자 문제가 아니었음");
                
            } catch (SQLException e) {
                result.put("status", "error");
                result.put("message", "Admin user connection failed: " + e.getMessage());
                result.put("error", e.getClass().getSimpleName());
                result.put("sqlState", e.getSQLState());
                result.put("errorCode", e.getErrorCode());
                
                if (e.getErrorCode() == 1045) {
                    result.put("diagnosis", "admin 사용자 권한 문제 - 특수문자와 무관");
                    result.put("possibleCauses", new String[]{
                        "admin 사용자가 현재 IP에서 접근 권한이 없음",
                        "MySQL 사용자 호스트 설정 문제",
                        "비밀번호 자체는 정상 (특수문자 문제 아님)"
                    });
                }
            }
            
        } catch (Exception e) {
            result.put("status", "error");
            result.put("message", "Unexpected error: " + e.getMessage());
            result.put("error", e.getClass().getSimpleName());
        }
        
        return result;
    }
}
