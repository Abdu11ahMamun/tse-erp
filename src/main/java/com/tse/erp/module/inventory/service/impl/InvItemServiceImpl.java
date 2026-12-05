package com.tse.erp.module.inventory.service.impl;

import com.tse.erp.common.AppConstants;
import com.tse.erp.common.StatusUtil;
import com.tse.erp.exception.BadRequestException;
import com.tse.erp.exception.DuplicateResourceException;
import com.tse.erp.exception.ResourceNotFoundException;
import com.tse.erp.module.admin.entity.BusinessGroup;
import com.tse.erp.module.admin.entity.BusinessUnit;
import com.tse.erp.module.admin.entity.User;
import com.tse.erp.module.admin.repository.BusinessGroupRepository;
import com.tse.erp.module.admin.repository.BusinessUnitRepository;
import com.tse.erp.module.admin.repository.UserRepository;
import com.tse.erp.module.item.entity.ItemBrand;
import com.tse.erp.module.item.entity.ItemCategory;
import com.tse.erp.module.item.entity.ItemStore;
import com.tse.erp.module.item.entity.ItemUom;
import com.tse.erp.module.item.repository.ItemBrandRepository;
import com.tse.erp.module.item.repository.ItemCategoryRepository;
import com.tse.erp.module.item.repository.ItemStoreRepository;
import com.tse.erp.module.item.repository.ItemUomRepository;
import com.tse.erp.module.hr.entity.Employee;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.inventory.dto.InvItemRequestDto;
import com.tse.erp.module.inventory.dto.InvItemResponseDto;
import com.tse.erp.module.inventory.entity.*;
import com.tse.erp.module.inventory.repository.*;
import com.tse.erp.module.inventory.service.InvItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class InvItemServiceImpl implements InvItemService {

    private final InvItemRepository itemRepository;
    private final ItemCategoryRepository itemCategoryRepository;
    private final ItemBrandRepository itemBrandRepository;
    private final ItemUomRepository itemUomRepository;
    private final ItemStoreRepository itemStoreRepository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    public List<InvItemResponseDto> getAllItems(
            Long bgId, Long buId, Long categoryId, Long brandId, Long uomId, String storeId, String itemName, String itemCode, Integer status) {
        return itemRepository.searchItems(bgId, buId, categoryId, brandId, uomId, storeId, itemName, itemCode, status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public InvItemResponseDto getItemById(Long id) {
        return toResponse(findItem(id));
    }

    @Override
    public String generateNextItemCode(Long buId) {
        if (buId == null) {
            throw new BadRequestException("Business Unit ID is required to generate next Item Code");
        }
        long count = itemRepository.countByBuId(buId);
        long next = count + 1;
        String code = String.format("ITEM-%05d", next);
        while (itemRepository.existsByBuIdAndItemCodeIgnoreCase(buId, code)) {
            next++;
            code = String.format("ITEM-%05d", next);
        }
        return code;
    }

    @Override
    @Transactional
    public InvItemResponseDto createItem(InvItemRequestDto request) {
        validateParents(request.getBgId(), request.getBuId());

        if (request.getItemName() == null || request.getItemName().trim().isEmpty()) {
            throw new BadRequestException("Item Name is required");
        }
        String itemName = request.getItemName().trim();
        if (itemName.length() > 150) {
            throw new BadRequestException("Item Name cannot exceed 150 characters");
        }

        if (itemRepository.existsByBuIdAndItemNameIgnoreCase(request.getBuId(), itemName)) {
            throw new DuplicateResourceException("Item Name '" + itemName + "' already exists for this Business Unit");
        }

        String itemCode = request.getItemCode();
        if (itemCode == null || itemCode.trim().isEmpty()) {
            itemCode = generateNextItemCode(request.getBuId());
        } else {
            itemCode = itemCode.trim();
            if (itemCode.length() > 50) {
                throw new BadRequestException("Item Code cannot exceed 50 characters");
            }
            if (itemRepository.existsByBuIdAndItemCodeIgnoreCase(request.getBuId(), itemCode)) {
                throw new DuplicateResourceException("Item Code '" + itemCode + "' already exists for this Business Unit");
            }
        }

        validateCategory(request.getCategoryId(), request.getBuId());
        validateBrand(request.getBrandId(), request.getBuId());
        validateUom(request.getUomId(), request.getBuId());
        String normalizedStoreId = normalizeStoreIds(request.getStoreId());
        validateStore(normalizedStoreId, request.getBuId());
        StatusUtil.validate(request.getStatus());

        Integer isWarranty = (request.getIsWarrantyApplicable() != null && request.getIsWarrantyApplicable() == 1) ? 1 : 0;
        Integer warrantyDay = isWarranty == 1 ? request.getWarrantyDay() : null;
        String warrantyCriteria = request.getWarrantyCriteria() != null ? request.getWarrantyCriteria().trim() : null;

        InvItem item = InvItem.builder()
                .bgId(request.getBgId())
                .buId(request.getBuId())
                .itemName(itemName)
                .itemCode(itemCode)
                .categoryId(request.getCategoryId())
                .brandId(request.getBrandId())
                .uomId(request.getUomId())
                .storeId(normalizedStoreId)
                .itemImage(request.getItemImage())
                .isWarrantyApplicable(isWarranty)
                .warrantyDay(warrantyDay)
                .warrantyCriteria(warrantyCriteria)
                .build();

        item.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        item.setCreatedApp(AppConstants.APP_NAME);

        InvItem savedItem = itemRepository.save(item);

        return toResponse(savedItem);
    }

    @Override
    @Transactional
    public InvItemResponseDto updateItem(Long id, InvItemRequestDto request) {
        InvItem existing = findItem(id);

        validateParents(request.getBgId(), request.getBuId());

        if (request.getItemName() == null || request.getItemName().trim().isEmpty()) {
            throw new BadRequestException("Item Name is required");
        }
        String itemName = request.getItemName().trim();
        if (itemName.length() > 150) {
            throw new BadRequestException("Item Name cannot exceed 150 characters");
        }

        itemRepository.findByBuIdAndItemNameIgnoreCase(request.getBuId(), itemName)
                .ifPresent(other -> {
                    if (!other.getId().equals(id)) {
                        throw new DuplicateResourceException("Item Name '" + itemName + "' already exists for this Business Unit");
                    }
                });

        if (request.getItemCode() == null || request.getItemCode().trim().isEmpty()) {
            throw new BadRequestException("Item Code cannot be empty");
        }
        String itemCode = request.getItemCode().trim();
        if (itemCode.length() > 50) {
            throw new BadRequestException("Item Code cannot exceed 50 characters");
        }

        itemRepository.findByBuIdAndItemCodeIgnoreCase(request.getBuId(), itemCode)
                .ifPresent(other -> {
                    if (!other.getId().equals(id)) {
                        throw new DuplicateResourceException("Item Code '" + itemCode + "' already exists for this Business Unit");
                    }
                });

        validateCategory(request.getCategoryId(), request.getBuId());
        validateBrand(request.getBrandId(), request.getBuId());
        validateUom(request.getUomId(), request.getBuId());
        String normalizedStoreId = normalizeStoreIds(request.getStoreId());
        validateStore(normalizedStoreId, request.getBuId());
        StatusUtil.validate(request.getStatus());

        Integer isWarranty = (request.getIsWarrantyApplicable() != null && request.getIsWarrantyApplicable() == 1) ? 1 : 0;
        Integer warrantyDay = isWarranty == 1 ? request.getWarrantyDay() : null;
        String warrantyCriteria = request.getWarrantyCriteria() != null ? request.getWarrantyCriteria().trim() : null;

        existing.setBgId(request.getBgId());
        existing.setBuId(request.getBuId());
        existing.setItemName(itemName);
        existing.setItemCode(itemCode);
        existing.setCategoryId(request.getCategoryId());
        existing.setBrandId(request.getBrandId());
        existing.setUomId(request.getUomId());
        existing.setStoreId(normalizedStoreId);
        if (request.getItemImage() != null) {
            existing.setItemImage(request.getItemImage());
        }
        existing.setIsWarrantyApplicable(isWarranty);
        existing.setWarrantyDay(warrantyDay);
        existing.setWarrantyCriteria(warrantyCriteria);
        if (request.getStatus() != null) {
            existing.setStatus(request.getStatus());
        }
        existing.setUpdatedApp(AppConstants.APP_NAME);

        InvItem savedItem = itemRepository.save(existing);

        return toResponse(savedItem);
    }

    @Override
    @Transactional
    public void deleteItem(Long id) {
        InvItem existing = findItem(id);
        itemRepository.delete(existing);
    }

    private InvItem findItem(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with id: " + id));
    }

    private void validateCategory(Long categoryId, Long buId) {
        if (categoryId == null) return;
        ItemCategory cat = itemCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Item Category not found with id: " + categoryId));
        if (buId != null && !buId.equals(cat.getBuId())) {
            throw new BadRequestException("Selected Item Category does not belong to the same Business Unit");
        }
    }

    private void validateBrand(Long brandId, Long buId) {
        if (brandId == null) return;
        ItemBrand brand = itemBrandRepository.findById(brandId)
                .orElseThrow(() -> new ResourceNotFoundException("Item Brand not found with id: " + brandId));
        if (buId != null && !buId.equals(brand.getBuId())) {
            throw new BadRequestException("Selected Item Brand does not belong to the same Business Unit");
        }
    }

    private void validateUom(Long uomId, Long buId) {
        if (uomId == null) return;
        ItemUom uom = itemUomRepository.findById(uomId)
                .orElseThrow(() -> new ResourceNotFoundException("Unit of Measure not found with id: " + uomId));
        if (buId != null && !buId.equals(uom.getBuId())) {
            throw new BadRequestException("Selected Unit of Measure does not belong to the same Business Unit");
        }
    }

    private String normalizeStoreIds(String storeId) {
        if (storeId == null || storeId.trim().isEmpty()) {
            return null;
        }
        List<String> list = Arrays.stream(storeId.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
        return list.isEmpty() ? null : String.join(",", list);
    }

    private void validateStore(String storeId, Long buId) {
        if (storeId == null || storeId.trim().isEmpty()) return;
        String[] parts = storeId.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) continue;
            Long sId;
            try {
                sId = Long.parseLong(trimmed);
            } catch (NumberFormatException e) {
                throw new BadRequestException("Invalid Store ID: " + trimmed);
            }
            ItemStore store = itemStoreRepository.findById(sId)
                    .orElseThrow(() -> new ResourceNotFoundException("Item Store not found with id: " + sId));
            if (buId != null && !buId.equals(store.getBuId())) {
                throw new BadRequestException("Selected Item Store '" + store.getStoreName() + "' does not belong to the same Business Unit");
            }
        }
    }

    private InvItemResponseDto toResponse(InvItem entity) {
        String groupName = businessGroupRepository.findById(entity.getBgId())
                .map(BusinessGroup::getGroupName)
                .orElse(null);

        String businessUnitName = businessUnitRepository.findById(entity.getBuId())
                .map(BusinessUnit::getBusinessUnit)
                .orElse(null);

        String categoryName = null;
        String categoryCode = null;
        if (entity.getCategoryId() != null) {
            Optional<ItemCategory> catOpt = itemCategoryRepository.findById(entity.getCategoryId());
            if (catOpt.isPresent()) {
                categoryName = catOpt.get().getCategoryName();
                categoryCode = catOpt.get().getCategoryCode();
            }
        }

        String brandName = null;
        String brandCode = null;
        if (entity.getBrandId() != null) {
            Optional<ItemBrand> brandOpt = itemBrandRepository.findById(entity.getBrandId());
            if (brandOpt.isPresent()) {
                brandName = brandOpt.get().getBrandName();
                brandCode = brandOpt.get().getBrandCode();
            }
        }

        String uomName = null;
        if (entity.getUomId() != null) {
            uomName = itemUomRepository.findById(entity.getUomId())
                    .map(ItemUom::getUnitName)
                    .orElse(null);
        }

        List<Long> storeIds = new ArrayList<>();
        List<String> storeNames = new ArrayList<>();
        List<String> storeCodes = new ArrayList<>();

        if (entity.getStoreId() != null && !entity.getStoreId().trim().isEmpty()) {
            String[] parts = entity.getStoreId().split(",");
            for (String part : parts) {
                String trimmed = part.trim();
                if (trimmed.isEmpty()) continue;
                try {
                    Long sId = Long.parseLong(trimmed);
                    storeIds.add(sId);
                    itemStoreRepository.findById(sId).ifPresent(s -> {
                        if (s.getStoreName() != null && !s.getStoreName().isEmpty()) {
                            storeNames.add(s.getStoreName());
                        }
                        if (s.getStoreCode() != null && !s.getStoreCode().isEmpty()) {
                            storeCodes.add(s.getStoreCode());
                        }
                    });
                } catch (NumberFormatException ignored) {}
            }
        }
        String storeName = String.join(", ", storeNames);
        String storeCode = String.join(", ", storeCodes);

        String createdUserName = entity.getCreatedUserId() != null
                ? userRepository.findById(entity.getCreatedUserId()).map(User::getUserName).orElse(null)
                : null;
        String createdEmpName = null;
        if (entity.getCreatedEmpId() != null) {
            Optional<Employee> empOpt = employeeRepository.findById(entity.getCreatedEmpId());
            if (empOpt.isPresent()) {
                Employee emp = empOpt.get();
                createdEmpName = (emp.getEmployeeCode() != null ? emp.getEmployeeCode() : "") + ": " + (emp.getEmployeeName() != null ? emp.getEmployeeName() : "");
            }
        }

        String updatedUserName = entity.getUpdatedUserId() != null
                ? userRepository.findById(entity.getUpdatedUserId()).map(User::getUserName).orElse(null)
                : null;
        String updatedEmpName = null;
        if (entity.getUpdatedEmpId() != null) {
            Optional<Employee> empOpt = employeeRepository.findById(entity.getUpdatedEmpId());
            if (empOpt.isPresent()) {
                Employee emp = empOpt.get();
                updatedEmpName = (emp.getEmployeeCode() != null ? emp.getEmployeeCode() : "") + ": " + (emp.getEmployeeName() != null ? emp.getEmployeeName() : "");
            }
        }

        return InvItemResponseDto.builder()
                .id(entity.getId())
                .bgId(entity.getBgId())
                .groupName(groupName)
                .buId(entity.getBuId())
                .businessUnitName(businessUnitName)
                .itemName(entity.getItemName())
                .itemCode(entity.getItemCode())
                .categoryId(entity.getCategoryId())
                .categoryName(categoryName)
                .categoryCode(categoryCode)
                .brandId(entity.getBrandId())
                .brandName(brandName)
                .brandCode(brandCode)
                .uomId(entity.getUomId())
                .uomName(uomName)
                .storeId(entity.getStoreId())
                .storeIds(storeIds)
                .storeNames(storeNames)
                .storeName(storeName.isEmpty() ? null : storeName)
                .storeCode(storeCode.isEmpty() ? null : storeCode)
                .itemImage(entity.getItemImage())
                .isWarrantyApplicable(entity.getIsWarrantyApplicable())
                .warrantyDay(entity.getWarrantyDay())
                .warrantyCriteria(entity.getWarrantyCriteria())
                .status(entity.getStatus())
                .createdUserId(entity.getCreatedUserId())
                .createdUserName(createdUserName)
                .createdEmpId(entity.getCreatedEmpId())
                .createdEmpName(createdEmpName)
                .createdDatetime(entity.getCreatedDatetime())
                .createdApp(entity.getCreatedApp())
                .updatedUserId(entity.getUpdatedUserId())
                .updatedUserName(updatedUserName)
                .updatedEmpId(entity.getUpdatedEmpId())
                .updatedEmpName(updatedEmpName)
                .updatedDatetime(entity.getUpdatedDatetime())
                .updatedApp(entity.getUpdatedApp())
                .build();
    }

    private void validateParents(Long bgId, Long buId) {
        if (bgId == null) {
            throw new BadRequestException("Business Group id cannot be empty");
        }
        if (buId == null) {
            throw new BadRequestException("Business Unit id cannot be empty");
        }

        businessGroupRepository.findById(bgId)
                .orElseThrow(() -> new ResourceNotFoundException("Business Group not found with id: " + bgId));

        BusinessUnit bu = businessUnitRepository.findById(buId)
                .orElseThrow(() -> new ResourceNotFoundException("Business Unit not found with id: " + buId));

        if (!Integer.valueOf(1).equals(bu.getStatus())) {
            throw new BadRequestException("Selected Business Unit is not active");
        }

        if (!bgId.equals(bu.getBgId())) {
            throw new BadRequestException("Business Unit does not belong to selected Business Group");
        }
    }
}

