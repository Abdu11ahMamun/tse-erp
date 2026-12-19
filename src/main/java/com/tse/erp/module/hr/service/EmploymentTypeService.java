package com.tse.erp.module.hr.service;

import com.tse.erp.module.hr.dto.EmploymentTypeRequestDto;
import com.tse.erp.module.hr.dto.EmploymentTypeResponseDto;

import java.math.BigDecimal;
import java.util.List;

public interface EmploymentTypeService {

    List<EmploymentTypeResponseDto> getAllEmploymentTypes(
            Long bgId,
            Long buId,
            String category,
            String typeName,
            String shortName,
            Integer status,
            boolean activeOnly);

    EmploymentTypeResponseDto getEmploymentTypeById(Long id);

    BigDecimal getNextSortOrder(Long buId, String category);

    EmploymentTypeResponseDto createEmploymentType(EmploymentTypeRequestDto request);

    List<EmploymentTypeResponseDto> createEmploymentTypesBulk(List<EmploymentTypeRequestDto> requests);

    EmploymentTypeResponseDto updateEmploymentType(Long id, EmploymentTypeRequestDto request);

    void deleteEmploymentType(Long id);
}
