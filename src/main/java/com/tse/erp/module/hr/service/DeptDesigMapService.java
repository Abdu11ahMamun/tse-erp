package com.tse.erp.module.hr.service;

import com.tse.erp.module.hr.dto.DeptDesigMapRequestDto;
import com.tse.erp.module.hr.dto.DeptDesigMapResponseDto;

import java.util.List;

public interface DeptDesigMapService {

    List<DeptDesigMapResponseDto> getAllMappings(
            Long bgId, Long buId, Long deptId, Long desigId, Integer status);

    DeptDesigMapResponseDto getMappingById(Long id);

    DeptDesigMapResponseDto createMapping(DeptDesigMapRequestDto request);

    List<DeptDesigMapResponseDto> createMappingsBulk(List<DeptDesigMapRequestDto> requests);

    DeptDesigMapResponseDto updateMapping(Long id, DeptDesigMapRequestDto request);

    void deleteMapping(Long id);
}
