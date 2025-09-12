package com.solarmatch.solarmatch.controller;

import org.springframework.beans.factory.annotation.Autowired;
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
public class TestController {

    @Autowired
    private DataSource dataSource;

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

    @GetMapping("/health")
    public Map<String, String> health() {
        Map<String, String> result = new HashMap<>();
        result.put("status", "UP");
        result.put("application", "SolarMatch API");
        return result;
    }
}
