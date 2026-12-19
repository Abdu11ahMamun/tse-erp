package com.tse.erp.module.admin.service;

import com.tse.erp.module.admin.dto.UserBuDto;
import com.tse.erp.module.admin.dto.UserEmployeeDto;
import com.tse.erp.module.admin.dto.UserEmployeeHistoryRowDto;

import java.util.List;

public interface UserAssignmentService {

    UserEmployeeDto getEmployee(Long userId);

    List<UserEmployeeHistoryRowDto> getEmployeeHistory(Long userId);

    UserEmployeeDto saveEmployee(Long userId, UserEmployeeDto dto);

    UserBuDto getBusinessUnits(Long userId);

    UserBuDto saveBusinessUnits(Long userId, UserBuDto dto);
}
