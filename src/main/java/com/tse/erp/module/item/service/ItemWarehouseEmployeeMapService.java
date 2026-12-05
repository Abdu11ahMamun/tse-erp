package com.tse.erp.module.item.service;

import com.tse.erp.module.item.dto.AssignItemWarehouseEmployeesRequestDto;
import com.tse.erp.module.item.dto.ItemWarehouseEmployeeMapDto;

import java.util.List;

public interface ItemWarehouseEmployeeMapService {

    List<ItemWarehouseEmployeeMapDto> getEmployeesByWarehouseId(Long warehouseId);

    List<ItemWarehouseEmployeeMapDto> assignEmployeesToWarehouse(AssignItemWarehouseEmployeesRequestDto request);

    void removeEmployeeFromWarehouse(Long warehouseId, Long employeeId);

    void deleteEmployeeMap(Long mapId);

    ItemWarehouseEmployeeMapDto updateMapStatus(Long mapId, Integer status);

    List<ItemWarehouseEmployeeMapDto> syncWarehouseEmployees(Long warehouseId, Long bgId, Long buId, List<Long> employeeIds);
}
