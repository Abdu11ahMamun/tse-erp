package com.tse.erp.module.hr.service;

import com.tse.erp.module.hr.dto.DepartmentRequestDto;
import com.tse.erp.module.hr.dto.DepartmentResponseDto;

import java.math.BigDecimal;
import java.util.List;

public interface DepartmentService {

    List<DepartmentResponseDto> getAllDepartments(
            Long bgId, Long buId, String departmentName, String shortName, Integer status);

    DepartmentResponseDto getDepartmentById(Long id);

    BigDecimal getNextSortOrder(Long buId);

    DepartmentResponseDto createDepartment(DepartmentRequestDto request);

    List<DepartmentResponseDto> createDepartmentsBulk(List<DepartmentRequestDto> requests);

    DepartmentResponseDto updateDepartment(Long id, DepartmentRequestDto request);

    void deleteDepartment(Long id);
}
