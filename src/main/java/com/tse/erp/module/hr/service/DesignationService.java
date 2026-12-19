package com.tse.erp.module.hr.service;

import com.tse.erp.module.hr.dto.DesignationRequestDto;
import com.tse.erp.module.hr.dto.DesignationResponseDto;

import java.math.BigDecimal;
import java.util.List;

public interface DesignationService {

    List<DesignationResponseDto> getAllDesignations(
            Long bgId, Long buId, String designationName, String shortName, Integer status);

    DesignationResponseDto getDesignationById(Long id);

    BigDecimal getNextSortOrder(Long buId);

    DesignationResponseDto createDesignation(DesignationRequestDto request);

    List<DesignationResponseDto> createDesignationsBulk(List<DesignationRequestDto> requests);

    DesignationResponseDto updateDesignation(Long id, DesignationRequestDto request);

    void deleteDesignation(Long id);
}
