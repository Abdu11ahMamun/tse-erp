package com.tse.erp.module.item.service;

import com.tse.erp.module.item.dto.AssignItemStoreEmployeesRequestDto;
import com.tse.erp.module.item.dto.ItemStoreEmployeeMapDto;

import java.util.List;

public interface ItemStoreEmployeeMapService {

    List<ItemStoreEmployeeMapDto> getEmployeesByStoreId(Long storeId);

    List<ItemStoreEmployeeMapDto> assignEmployeesToStore(AssignItemStoreEmployeesRequestDto request);

    void removeEmployeeFromStore(Long storeId, Long employeeId);

    void deleteEmployeeMap(Long mapId);

    ItemStoreEmployeeMapDto updateMapStatus(Long mapId, Integer status);

    List<ItemStoreEmployeeMapDto> syncStoreEmployees(Long storeId, Long bgId, Long buId, List<Long> employeeIds);
}
