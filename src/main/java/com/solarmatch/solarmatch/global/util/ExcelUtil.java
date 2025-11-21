package com.solarmatch.solarmatch.global.util;

import com.solarmatch.solarmatch.domain.auth.dto.UserAdminListResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
@Slf4j
public class ExcelUtil {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 회원 목록을 엑셀 파일로 변환
     * @param userList 회원 목록
     * @param type 타입 (USER 또는 PARTNER)
     * @return 엑셀 파일 바이트 배열
     */
    public byte[] generateUserListExcel(List<UserAdminListResponse> userList, String type) throws IOException {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("회원 목록");

            // 스타일 생성
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);

            // 헤더 생성
            Row headerRow = sheet.createRow(0);
            int colNum = 0;

            if ("PARTNER".equalsIgnoreCase(type)) {
                // 파트너 헤더
                createHeaderCell(headerRow, colNum++, "구분", headerStyle);
                createHeaderCell(headerRow, colNum++, "UID", headerStyle);
                createHeaderCell(headerRow, colNum++, "가입 방식", headerStyle);
                createHeaderCell(headerRow, colNum++, "업체명", headerStyle);
                createHeaderCell(headerRow, colNum++, "대표자 성명", headerStyle);
                createHeaderCell(headerRow, colNum++, "업체 이메일", headerStyle);
                createHeaderCell(headerRow, colNum++, "업체 전화번호", headerStyle);
                createHeaderCell(headerRow, colNum++, "기본 주소", headerStyle);
                createHeaderCell(headerRow, colNum++, "상세 주소", headerStyle);
                createHeaderCell(headerRow, colNum++, "활동경력 (년)", headerStyle);
                createHeaderCell(headerRow, colNum++, "활동 가능 지역", headerStyle);
                createHeaderCell(headerRow, colNum++, "파트너 상태", headerStyle);
                createHeaderCell(headerRow, colNum++, "계정 활성화 여부", headerStyle);
                createHeaderCell(headerRow, colNum++, "가입일", headerStyle);
                createHeaderCell(headerRow, colNum++, "신청일", headerStyle);
                createHeaderCell(headerRow, colNum++, "승인일", headerStyle);
                createHeaderCell(headerRow, colNum++, "탈퇴일", headerStyle);

                // 데이터 행 생성
                int rowNum = 1;
                for (UserAdminListResponse user : userList) {
                    if (user.getPartnerInfo() != null) {
                        Row row = sheet.createRow(rowNum++);
                        colNum = 0;

                        createDataCell(row, colNum++, user.getCategory(), dataStyle);
                        createDataCell(row, colNum++, user.getPartnerInfo().getUserId() != null ? user.getPartnerInfo().getUserId().toString() : "", dataStyle);
                        createDataCell(row, colNum++, user.getPartnerInfo().getProvider() != null ? user.getPartnerInfo().getProvider() : "LOCAL", dataStyle);
                        createDataCell(row, colNum++, user.getPartnerInfo().getCompanyName() != null ? user.getPartnerInfo().getCompanyName() : "", dataStyle);
                        createDataCell(row, colNum++, user.getPartnerInfo().getRepresentativeName() != null ? user.getPartnerInfo().getRepresentativeName() : "", dataStyle);
                        createDataCell(row, colNum++, user.getPartnerInfo().getCompanyEmail() != null ? user.getPartnerInfo().getCompanyEmail() : "", dataStyle);
                        createDataCell(row, colNum++, user.getPartnerInfo().getPhone() != null ? user.getPartnerInfo().getPhone() : "", dataStyle);
                        createDataCell(row, colNum++, user.getPartnerInfo().getBaseAddress() != null ? user.getPartnerInfo().getBaseAddress() : "", dataStyle);
                        createDataCell(row, colNum++, user.getPartnerInfo().getDetailAddress() != null ? user.getPartnerInfo().getDetailAddress() : "", dataStyle);
                        createDataCell(row, colNum++, user.getPartnerInfo().getExperienceYears() != null ? user.getPartnerInfo().getExperienceYears().toString() : "", dataStyle);
                        createDataCell(row, colNum++, user.getPartnerInfo().getServiceAreas() != null ? String.join(", ", user.getPartnerInfo().getServiceAreas()) : "", dataStyle);
                        createDataCell(row, colNum++, convertPartnerStatusToKorean(user.getPartnerInfo().getStatus()), dataStyle);
                        createDataCell(row, colNum++, user.getPartnerInfo().getIsActive() != null ? (user.getPartnerInfo().getIsActive() ? "활성" : "비활성") : "", dataStyle);
                        createDataCell(row, colNum++, user.getPartnerInfo().getUserCreatedAt() != null ? user.getPartnerInfo().getUserCreatedAt().format(DATE_FORMATTER) : "", dataStyle);
                        createDataCell(row, colNum++, user.getPartnerInfo().getCreatedAt() != null ? user.getPartnerInfo().getCreatedAt().format(DATE_FORMATTER) : "", dataStyle);
                        createDataCell(row, colNum++, user.getPartnerInfo().getApprovedAt() != null ? user.getPartnerInfo().getApprovedAt().format(DATE_FORMATTER) : "", dataStyle);
                        createDataCell(row, colNum++, user.getPartnerInfo().getUserDeletedAt() != null ? user.getPartnerInfo().getUserDeletedAt().format(DATE_FORMATTER) : "", dataStyle);
                    }
                }
            } else {
                // 일반 회원 헤더
                createHeaderCell(headerRow, colNum++, "구분", headerStyle);
                createHeaderCell(headerRow, colNum++, "UID", headerStyle);
                createHeaderCell(headerRow, colNum++, "가입 방식", headerStyle);
                createHeaderCell(headerRow, colNum++, "이름", headerStyle);
                createHeaderCell(headerRow, colNum++, "이메일", headerStyle);
                createHeaderCell(headerRow, colNum++, "전화번호", headerStyle);
                createHeaderCell(headerRow, colNum++, "파트너 지원 상태", headerStyle);
                createHeaderCell(headerRow, colNum++, "계정 활성화 여부", headerStyle);
                createHeaderCell(headerRow, colNum++, "가입일", headerStyle);
                createHeaderCell(headerRow, colNum++, "탈퇴일", headerStyle);

                // 데이터 행 생성
                int rowNum = 1;
                for (UserAdminListResponse user : userList) {
                    if (user.getUserInfo() != null) {
                        Row row = sheet.createRow(rowNum++);
                        colNum = 0;

                        createDataCell(row, colNum++, user.getCategory(), dataStyle);
                        createDataCell(row, colNum++, user.getUserInfo().getId() != null ? user.getUserInfo().getId().toString() : "", dataStyle);
                        createDataCell(row, colNum++, user.getUserInfo().getProvider() != null ? user.getUserInfo().getProvider() : "LOCAL", dataStyle);
                        createDataCell(row, colNum++, user.getUserInfo().getName() != null ? user.getUserInfo().getName() : "", dataStyle);
                        createDataCell(row, colNum++, user.getUserInfo().getEmail() != null ? user.getUserInfo().getEmail() : "", dataStyle);
                        createDataCell(row, colNum++, user.getUserInfo().getPhone() != null ? user.getUserInfo().getPhone() : "", dataStyle);
                        createDataCell(row, colNum++, convertPartnerStatusToKorean(user.getUserInfo().getPartnerStatus()), dataStyle);
                        createDataCell(row, colNum++, user.getUserInfo().getIsActive() != null ? (user.getUserInfo().getIsActive() ? "활성" : "비활성") : "", dataStyle);
                        createDataCell(row, colNum++, user.getUserInfo().getCreatedAt() != null ? user.getUserInfo().getCreatedAt().format(DATE_FORMATTER) : "", dataStyle);
                        createDataCell(row, colNum++, user.getUserInfo().getDeletedAt() != null ? user.getUserInfo().getDeletedAt().format(DATE_FORMATTER) : "", dataStyle);
                    }
                }
            }

            // 컬럼 너비 자동 조정
            for (int i = 0; i < colNum; i++) {
                sheet.autoSizeColumn(i);
                // 최소 너비 설정
                sheet.setColumnWidth(i, Math.max(sheet.getColumnWidth(i), 3000));
            }

            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    /**
     * 헤더 스타일 생성
     */
    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 11);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    /**
     * 데이터 스타일 생성
     */
    private CellStyle createDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    /**
     * 헤더 셀 생성
     */
    private void createHeaderCell(Row row, int colNum, String value, CellStyle style) {
        Cell cell = row.createCell(colNum);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    /**
     * 데이터 셀 생성
     */
    private void createDataCell(Row row, int colNum, String value, CellStyle style) {
        Cell cell = row.createCell(colNum);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    /**
     * 파트너 상태를 한글로 변환
     */
    private String convertPartnerStatusToKorean(String partnerStatus) {
        if (partnerStatus == null || partnerStatus.trim().isEmpty()) {
            return "-";
        }
        
        switch (partnerStatus.toUpperCase()) {
            case "PENDING":
                return "대기";
            case "APPROVED":
                return "승인";
            case "REJECTED":
                return "반려";
            default:
                return partnerStatus;
        }
    }
}

