package com.tse.erp.module.item.service.impl;

import com.tse.erp.common.AppConstants;
import com.tse.erp.common.StatusUtil;
import com.tse.erp.exception.BadRequestException;
import com.tse.erp.exception.ResourceNotFoundException;
import com.tse.erp.module.admin.entity.User;
import com.tse.erp.module.admin.repository.UserRepository;
import com.tse.erp.module.hr.entity.Employee;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.item.dto.ItemMasterSetDto;
import com.tse.erp.module.item.entity.ItemMaster;
import com.tse.erp.module.item.entity.ItemMasterSet;
import com.tse.erp.module.item.repository.ItemMasterRepository;
import com.tse.erp.module.item.repository.ItemMasterSetRepository;
import com.tse.erp.module.item.service.ItemMasterSetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ItemMasterSetServiceImpl implements ItemMasterSetService {

    private final ItemMasterSetRepository itemMasterSetRepository;
    private final ItemMasterRepository itemMasterRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    public List<ItemMasterSetDto> getAllItemMasterSets(Long buId, Long itemMasterId) {
        List<ItemMasterSet> list;
        if (itemMasterId != null) {
            list = itemMasterSetRepository.findByItemMasterIdOrderBySortOrderAscIdAsc(itemMasterId);
        } else if (buId != null) {
            list = itemMasterSetRepository.findByBuId(buId);
        } else {
            list = itemMasterSetRepository.findAll();
        }
        return list.stream().map(this::toDto).toList();
    }

    @Override
    public ItemMasterSetDto getItemMasterSetById(Long id) {
        ItemMasterSet entity = itemMasterSetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item Master Set not found with id: " + id));
        return toDto(entity);
    }

    @Override
    @Transactional
    public ItemMasterSetDto createItemMasterSet(ItemMasterSetDto request) {
        if (request.getItemMasterId() == null) {
            throw new BadRequestException("Item Master ID is required");
        }
        if (request.getItemId() == null) {
            throw new BadRequestException("Item ID is required");
        }
        ItemMaster parentMaster = itemMasterRepository.findById(request.getItemMasterId())
                .orElseThrow(() -> new ResourceNotFoundException("Item Master not found with id: " + request.getItemMasterId()));

        Long bgId = request.getBgId() != null ? request.getBgId() : parentMaster.getBgId();
        Long buId = request.getBuId() != null ? request.getBuId() : parentMaster.getBuId();

        StatusUtil.validate(request.getStatus());

        ItemMasterSet entity = ItemMasterSet.builder()
                .bgId(bgId)
                .buId(buId)
                .itemMasterId(request.getItemMasterId())
                .itemId(request.getItemId())
                .sortOrder(request.getSortOrder())
                .build();
        entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        entity.setCreatedApp(AppConstants.APP_NAME);

        return toDto(itemMasterSetRepository.save(entity));
    }

    @Override
    @Transactional
    public ItemMasterSetDto updateItemMasterSet(Long id, ItemMasterSetDto request) {
        ItemMasterSet existing = itemMasterSetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item Master Set not found with id: " + id));

        if (request.getItemMasterId() != null) {
            existing.setItemMasterId(request.getItemMasterId());
        }
        if (request.getItemId() != null) {
            existing.setItemId(request.getItemId());
        }
        if (request.getSortOrder() != null) {
            existing.setSortOrder(request.getSortOrder());
        }
        if (request.getBgId() != null) {
            existing.setBgId(request.getBgId());
        }
        if (request.getBuId() != null) {
            existing.setBuId(request.getBuId());
        }
        if (request.getStatus() != null) {
            StatusUtil.validate(request.getStatus());
            existing.setStatus(request.getStatus());
        }
        existing.setUpdatedApp(AppConstants.APP_NAME);

        return toDto(itemMasterSetRepository.save(existing));
    }

    @Override
    @Transactional
    public void deleteItemMasterSet(Long id) {
        ItemMasterSet existing = itemMasterSetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item Master Set not found with id: " + id));
        itemMasterSetRepository.delete(existing);
    }

    private ItemMasterSetDto toDto(ItemMasterSet entity) {
        String itemName = entity.getItemId() != null
                ? itemMasterRepository.findById(entity.getItemId()).map(ItemMaster::getItemName).orElse(null)
                : null;

        String cUserName = entity.getCreatedUserId() != null
                ? userRepository.findById(entity.getCreatedUserId()).map(User::getUserName).orElse(null)
                : null;
        String cEmpName = entity.getCreatedEmpId() != null
                ? employeeRepository.findById(entity.getCreatedEmpId())
                .map(e -> (e.getEmployeeCode() != null && !e.getEmployeeCode().isBlank() ? e.getEmployeeCode() + ": " : "") + e.getEmployeeName()).orElse(null)
                : null;
        String uUserName = entity.getUpdatedUserId() != null
                ? userRepository.findById(entity.getUpdatedUserId()).map(User::getUserName).orElse(null)
                : null;
        String uEmpName = entity.getUpdatedEmpId() != null
                ? employeeRepository.findById(entity.getUpdatedEmpId())
                .map(e -> (e.getEmployeeCode() != null && !e.getEmployeeCode().isBlank() ? e.getEmployeeCode() + ": " : "") + e.getEmployeeName()).orElse(null)
                : null;

        return ItemMasterSetDto.builder()
                .id(entity.getId())
                .bgId(entity.getBgId())
                .buId(entity.getBuId())
                .itemMasterId(entity.getItemMasterId())
                .itemId(entity.getItemId())
                .itemName(itemName)
                .sortOrder(entity.getSortOrder())
                .status(entity.getStatus())
                .createdUserId(entity.getCreatedUserId())
                .createdUserName(cUserName)
                .createdEmpId(entity.getCreatedEmpId())
                .createdEmpName(cEmpName)
                .createdDatetime(entity.getCreatedDatetime())
                .createdApp(entity.getCreatedApp())
                .updatedUserId(entity.getUpdatedUserId())
                .updatedUserName(uUserName)
                .updatedEmpId(entity.getUpdatedEmpId())
                .updatedEmpName(uEmpName)
                .updatedDatetime(entity.getUpdatedDatetime())
                .updatedApp(entity.getUpdatedApp())
                .build();
    }
}
