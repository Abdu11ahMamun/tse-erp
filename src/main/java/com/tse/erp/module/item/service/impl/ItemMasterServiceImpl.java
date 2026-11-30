package com.tse.erp.module.item.service.impl;

import com.tse.erp.common.AppConstants;
import com.tse.erp.common.StatusUtil;
import com.tse.erp.common.ValidationUtil;
import com.tse.erp.exception.BadRequestException;
import com.tse.erp.exception.DuplicateResourceException;
import com.tse.erp.exception.ResourceNotFoundException;
import com.tse.erp.module.admin.entity.BusinessGroup;
import com.tse.erp.module.admin.entity.BusinessUnit;
import com.tse.erp.module.admin.entity.User;
import com.tse.erp.module.admin.repository.BusinessGroupRepository;
import com.tse.erp.module.admin.repository.BusinessUnitRepository;
import com.tse.erp.module.admin.repository.UserRepository;
import com.tse.erp.module.asset.entity.AssetLookupValue;
import com.tse.erp.module.asset.entity.AssetUom;
import com.tse.erp.module.asset.repository.AssetLookupValueRepository;
import com.tse.erp.module.asset.repository.AssetUomRepository;
import com.tse.erp.module.hr.entity.Employee;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.inventory.entity.InvItemCategory;
import com.tse.erp.module.inventory.entity.InvItemStore;
import com.tse.erp.module.inventory.repository.InvItemCategoryRepository;
import com.tse.erp.module.inventory.repository.InvItemStoreRepository;
import com.tse.erp.module.item.dto.ItemMasterRequestDto;
import com.tse.erp.module.item.dto.ItemMasterResponseDto;
import com.tse.erp.module.item.dto.ItemMasterSetDto;
import com.tse.erp.module.item.dto.ItemSpecicationMapDto;
import com.tse.erp.module.item.entity.ItemMaster;
import com.tse.erp.module.item.entity.ItemMasterSet;
import com.tse.erp.module.item.entity.ItemSpecicationMap;
import com.tse.erp.module.item.entity.ItemSpecification;
import com.tse.erp.module.item.repository.ItemMasterRepository;
import com.tse.erp.module.item.repository.ItemMasterSetRepository;
import com.tse.erp.module.item.repository.ItemSpecicationMapRepository;
import com.tse.erp.module.item.repository.ItemSpecificationRepository;
import com.tse.erp.module.item.service.ItemMasterService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ItemMasterServiceImpl implements ItemMasterService {

    private final ItemMasterRepository itemMasterRepository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final AssetLookupValueRepository assetLookupValueRepository;
    private final AssetUomRepository assetUomRepository;
    private final InvItemCategoryRepository invItemCategoryRepository;
    private final InvItemStoreRepository invItemStoreRepository;
    private final ItemSpecicationMapRepository itemSpecicationMapRepository;
    private final ItemSpecificationRepository itemSpecificationRepository;
    private final ItemMasterSetRepository itemMasterSetRepository;

    @Override
    public List<ItemMasterResponseDto> getAllItemMasters(
            Long bgId,
            Long buId,
            String itemName,
            Integer isAssetItem,
            Integer isSalesItem,
            Integer isImportItem,
            Integer isSetItem,
            Integer status) {
        return itemMasterRepository.searchItemMasters(
                bgId, buId, itemName, isAssetItem, isSalesItem, isImportItem, isSetItem, status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public ItemMasterResponseDto getItemMasterById(Long id) {
        return toResponse(findItemMaster(id));
    }

    @Override
    @Transactional
    public ItemMasterResponseDto createItemMaster(ItemMasterRequestDto request) {
        validateParents(request.getBgId(), request.getBuId());

        if (request.getItemName() == null || request.getItemName().trim().isEmpty()) {
            throw new BadRequestException("Item Name is required");
        }
        String itemName = request.getItemName().trim();
        if (itemName.length() > 255) {
            throw new BadRequestException("Item Name cannot exceed 255 characters");
        }
        String itemCode = ValidationUtil.optionalText(request.getItemCode(), "Item Code", 50);

        if (itemMasterRepository.existsByBuIdAndItemNameIgnoreCase(request.getBuId(), itemName)) {
            throw new DuplicateResourceException("Item Name '" + itemName + "' already exists for this Business Unit");
        }

        StatusUtil.validate(request.getStatus());

        ItemMaster entity = ItemMaster.builder()
                .bgId(request.getBgId())
                .buId(request.getBuId())
                .itemName(itemName)
                .itemCode(itemCode)
                .uomId(request.getUomId())
                .isAssetItem(request.getIsAssetItem() != null ? request.getIsAssetItem() : 0)
                .isSalesItem(request.getIsSalesItem() != null ? request.getIsSalesItem() : 0)
                .isImportItem(request.getIsImportItem() != null ? request.getIsImportItem() : 0)
                .isSetItem(request.getIsSetItem() != null ? request.getIsSetItem() : 0)
                .depriciationMethodId(request.getDepriciationMethodId())
                .usefulLife(request.getUsefulLife())
                .depreciationRate(request.getDepreciationRate())
                .depreciationFrequency(request.getDepreciationFrequency())
                .assetNature(request.getAssetNature())
                .hsCode(request.getHsCode())
                .vatRatePer(request.getVatRatePer())
                .customDutyRatePer(request.getCustomDutyRatePer())
                .supplementaryDutyPer(request.getSupplementaryDutyPer())
                .regulatoryDutyPer(request.getRegulatoryDutyPer())
                .advanceTaxPer(request.getAdvanceTaxPer())
                .advanceIncomeTaxPer(request.getAdvanceIncomeTaxPer())
                .openingDate(request.getOpeningDate())
                .openingQty(request.getOpeningQty())
                .openingStockValue(request.getOpeningStockValue())
                .minStockLevel(request.getMinStockLevel())
                .maxStockLevel(request.getMaxStockLevel())
                .reorderLevel(request.getReorderLevel())
                .isBarchTracking(request.getIsBarchTracking() != null ? request.getIsBarchTracking() : 0)
                .itemCategoryId(request.getItemCategoryId())
                .itemStoreId(request.getItemStoreId())
                .build();

        entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        entity.setCreatedApp(AppConstants.APP_NAME);

        ItemMaster saved = itemMasterRepository.save(entity);
        saveSpecifications(saved, request.getItemSpecifications());
        saveItemSets(saved, request.getItemSets());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public ItemMasterResponseDto updateItemMaster(Long id, ItemMasterRequestDto request) {
        ItemMaster existing = findItemMaster(id);
        validateParents(request.getBgId(), request.getBuId());

        if (request.getItemName() == null || request.getItemName().trim().isEmpty()) {
            throw new BadRequestException("Item Name is required");
        }
        String itemName = request.getItemName().trim();
        if (itemName.length() > 255) {
            throw new BadRequestException("Item Name cannot exceed 255 characters");
        }
        String itemCode = ValidationUtil.optionalText(request.getItemCode(), "Item Code", 50);

        Optional<ItemMaster> byName = itemMasterRepository
                .findByBuIdAndItemNameIgnoreCase(request.getBuId(), itemName);
        if (byName.isPresent() && !byName.get().getId().equals(id)) {
            throw new DuplicateResourceException("Item Name '" + itemName + "' already exists for this Business Unit");
        }

        StatusUtil.validate(request.getStatus());

        existing.setBgId(request.getBgId());
        existing.setBuId(request.getBuId());
        existing.setItemName(itemName);
        existing.setItemCode(itemCode);
        existing.setUomId(request.getUomId());
        existing.setIsAssetItem(request.getIsAssetItem() != null ? request.getIsAssetItem() : 0);
        existing.setIsSalesItem(request.getIsSalesItem() != null ? request.getIsSalesItem() : 0);
        existing.setIsImportItem(request.getIsImportItem() != null ? request.getIsImportItem() : 0);
        existing.setIsSetItem(request.getIsSetItem() != null ? request.getIsSetItem() : 0);
        existing.setDepriciationMethodId(request.getDepriciationMethodId());
        existing.setUsefulLife(request.getUsefulLife());
        existing.setDepreciationRate(request.getDepreciationRate());
        existing.setDepreciationFrequency(request.getDepreciationFrequency());
        existing.setAssetNature(request.getAssetNature());
        existing.setHsCode(request.getHsCode());
        existing.setVatRatePer(request.getVatRatePer());
        existing.setCustomDutyRatePer(request.getCustomDutyRatePer());
        existing.setSupplementaryDutyPer(request.getSupplementaryDutyPer());
        existing.setRegulatoryDutyPer(request.getRegulatoryDutyPer());
        existing.setAdvanceTaxPer(request.getAdvanceTaxPer());
        existing.setAdvanceIncomeTaxPer(request.getAdvanceIncomeTaxPer());
        existing.setOpeningDate(request.getOpeningDate());
        existing.setOpeningQty(request.getOpeningQty());
        existing.setOpeningStockValue(request.getOpeningStockValue());
        existing.setMinStockLevel(request.getMinStockLevel());
        existing.setMaxStockLevel(request.getMaxStockLevel());
        existing.setReorderLevel(request.getReorderLevel());
        existing.setIsBarchTracking(request.getIsBarchTracking() != null ? request.getIsBarchTracking() : 0);
        existing.setItemCategoryId(request.getItemCategoryId());
        existing.setItemStoreId(request.getItemStoreId());

        if (request.getStatus() != null) {
            existing.setStatus(request.getStatus());
        }
        existing.setUpdatedApp(AppConstants.APP_NAME);

        ItemMaster saved = itemMasterRepository.save(existing);
        if (request.getItemSpecifications() != null) {
            saveSpecifications(saved, request.getItemSpecifications());
        }
        if (request.getItemSets() != null) {
            saveItemSets(saved, request.getItemSets());
        }
        return toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteItemMaster(Long id) {
        ItemMaster existing = findItemMaster(id);
        itemSpecicationMapRepository.deleteByItemMasterId(id);
        itemMasterSetRepository.deleteByItemMasterId(id);
        itemMasterRepository.delete(existing);
    }

    private void saveSpecifications(ItemMaster entity, List<ItemSpecicationMapDto> specDtos) {
        if (specDtos == null) {
            return;
        }
        itemSpecicationMapRepository.deleteByItemMasterId(entity.getId());
        for (int i = 0; i < specDtos.size(); i++) {
            ItemSpecicationMapDto dto = specDtos.get(i);
            if (dto.getItemSpecId() != null) {
                ItemSpecicationMap specMap = ItemSpecicationMap.builder()
                        .bgId(entity.getBgId())
                        .buId(entity.getBuId())
                        .itemMasterId(entity.getId())
                        .itemSpecId(dto.getItemSpecId())
                        .sortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : (i + 1))
                        .build();
                specMap.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
                specMap.setCreatedApp(AppConstants.APP_NAME);
                itemSpecicationMapRepository.save(specMap);
            }
        }
    }

    private void saveItemSets(ItemMaster entity, List<ItemMasterSetDto> setDtos) {
        itemMasterSetRepository.deleteByItemMasterId(entity.getId());
        if (entity.getIsSetItem() == null || entity.getIsSetItem() != 1 || setDtos == null) {
            return;
        }
        Set<Long> seenItemIds = new HashSet<>();
        for (int i = 0; i < setDtos.size(); i++) {
            ItemMasterSetDto dto = setDtos.get(i);
            if (dto.getItemId() != null) {
                if (dto.getItemId().equals(entity.getId())) {
                    throw new BadRequestException("An item cannot be added as a component of itself in Item Set");
                }
                if (!seenItemIds.add(dto.getItemId())) {
                    throw new DuplicateResourceException("Duplicate item is not allowed in Item Set (Item ID: " + dto.getItemId() + ")");
                }
                ItemMaster component = itemMasterRepository.findById(dto.getItemId())
                        .orElseThrow(() -> new ResourceNotFoundException("Component item not found with id: " + dto.getItemId()));
                if (component.getIsSetItem() != null && component.getIsSetItem() == 1) {
                    throw new BadRequestException("Item '" + component.getItemName() + "' is already a set item and cannot be added to a set");
                }
                ItemMasterSet setMap = ItemMasterSet.builder()
                        .bgId(entity.getBgId())
                        .buId(entity.getBuId())
                        .itemMasterId(entity.getId())
                        .itemId(dto.getItemId())
                        .sortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : (i + 1))
                        .build();
                setMap.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
                setMap.setCreatedApp(AppConstants.APP_NAME);
                itemMasterSetRepository.save(setMap);
            }
        }
    }

    private ItemMaster findItemMaster(Long id) {
        return itemMasterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item Master not found with id: " + id));
    }

    private void validateParents(Long bgId, Long buId) {
        if (bgId == null) {
            throw new BadRequestException("Business Group ID is required");
        }
        if (buId == null) {
            throw new BadRequestException("Business Unit ID is required");
        }
        if (!businessGroupRepository.existsById(bgId)) {
            throw new ResourceNotFoundException("Business Group not found with id: " + bgId);
        }
        BusinessUnit bu = businessUnitRepository.findById(buId)
                .orElseThrow(() -> new ResourceNotFoundException("Business Unit not found with id: " + buId));
        if (bu.getBgId() != null && !bu.getBgId().equals(bgId)) {
            throw new BadRequestException("Business Unit " + buId + " does not belong to Business Group " + bgId);
        }
    }

    private ItemMasterResponseDto toResponse(ItemMaster entity) {
        String groupName = businessGroupRepository.findById(entity.getBgId())
                .map(BusinessGroup::getGroupName)
                .orElse(null);

        String businessUnitName = businessUnitRepository.findById(entity.getBuId())
                .map(BusinessUnit::getBusinessUnit)
                .orElse(null);

        String createdUserName = entity.getCreatedUserId() != null
                ? userRepository.findById(entity.getCreatedUserId()).map(User::getUserName).orElse(null)
                : null;

        String createdEmpName = entity.getCreatedEmpId() != null
                ? employeeRepository.findById(entity.getCreatedEmpId())
                .map(e -> (e.getEmployeeCode() != null && !e.getEmployeeCode().isBlank() ? e.getEmployeeCode() + ": " : "") + e.getEmployeeName()).orElse(null)
                : null;

        String updatedUserName = entity.getUpdatedUserId() != null
                ? userRepository.findById(entity.getUpdatedUserId()).map(User::getUserName).orElse(null)
                : null;

        String updatedEmpName = entity.getUpdatedEmpId() != null
                ? employeeRepository.findById(entity.getUpdatedEmpId())
                .map(e -> (e.getEmployeeCode() != null && !e.getEmployeeCode().isBlank() ? e.getEmployeeCode() + ": " : "") + e.getEmployeeName()).orElse(null)
                : null;

        String depriciationMethodName = entity.getDepriciationMethodId() != null
                ? assetLookupValueRepository.findById(entity.getDepriciationMethodId()).map(AssetLookupValue::getValue).orElse(null)
                : null;

        String itemCategoryName = entity.getItemCategoryId() != null
                ? invItemCategoryRepository.findById(entity.getItemCategoryId()).map(InvItemCategory::getCategoryName).orElse(null)
                : null;

        String itemStoreName = entity.getItemStoreId() != null
                ? invItemStoreRepository.findById(entity.getItemStoreId()).map(InvItemStore::getStoreName).orElse(null)
                : null;

        String uomName = entity.getUomId() != null
                ? assetUomRepository.findById(entity.getUomId()).map(AssetUom::getUnitName).orElse(null)
                : null;

        List<ItemSpecicationMap> specMaps = itemSpecicationMapRepository.findByItemMasterIdOrderBySortOrderAscIdAsc(entity.getId());
        List<ItemSpecicationMapDto> specDtos = specMaps.stream().map(sm -> {
            String specName = itemSpecificationRepository.findById(sm.getItemSpecId())
                    .map(ItemSpecification::getSpecName)
                    .orElseGet(() -> assetLookupValueRepository.findById(sm.getItemSpecId())
                            .map(AssetLookupValue::getValue)
                            .orElse(null));

            String cUserName = sm.getCreatedUserId() != null
                    ? userRepository.findById(sm.getCreatedUserId()).map(User::getUserName).orElse(null)
                    : null;
            String cEmpName = sm.getCreatedEmpId() != null
                    ? employeeRepository.findById(sm.getCreatedEmpId())
                    .map(e -> (e.getEmployeeCode() != null && !e.getEmployeeCode().isBlank() ? e.getEmployeeCode() + ": " : "") + e.getEmployeeName()).orElse(null)
                    : null;

            return ItemSpecicationMapDto.builder()
                    .id(sm.getId())
                    .bgId(sm.getBgId())
                    .buId(sm.getBuId())
                    .itemMasterId(sm.getItemMasterId())
                    .itemSpecId(sm.getItemSpecId())
                    .itemSpecName(specName)
                    .sortOrder(sm.getSortOrder())
                    .status(sm.getStatus())
                    .createdUserId(sm.getCreatedUserId())
                    .createdUserName(cUserName)
                    .createdEmpId(sm.getCreatedEmpId())
                    .createdEmpName(cEmpName)
                    .createdDatetime(sm.getCreatedDatetime())
                    .createdApp(sm.getCreatedApp())
                    .build();
        }).toList();

        List<ItemMasterSet> setMaps = itemMasterSetRepository.findByItemMasterIdOrderBySortOrderAscIdAsc(entity.getId());
        List<ItemMasterSetDto> setDtos = setMaps.stream().map(sm -> {
            String childItemName = sm.getItemId() != null
                    ? itemMasterRepository.findById(sm.getItemId()).map(ItemMaster::getItemName).orElse(null)
                    : null;

            String cUserName = sm.getCreatedUserId() != null
                    ? userRepository.findById(sm.getCreatedUserId()).map(User::getUserName).orElse(null)
                    : null;
            String cEmpName = sm.getCreatedEmpId() != null
                    ? employeeRepository.findById(sm.getCreatedEmpId())
                    .map(e -> (e.getEmployeeCode() != null && !e.getEmployeeCode().isBlank() ? e.getEmployeeCode() + ": " : "") + e.getEmployeeName()).orElse(null)
                    : null;

            return ItemMasterSetDto.builder()
                    .id(sm.getId())
                    .bgId(sm.getBgId())
                    .buId(sm.getBuId())
                    .itemMasterId(sm.getItemMasterId())
                    .itemId(sm.getItemId())
                    .itemName(childItemName)
                    .sortOrder(sm.getSortOrder())
                    .status(sm.getStatus())
                    .createdUserId(sm.getCreatedUserId())
                    .createdUserName(cUserName)
                    .createdEmpId(sm.getCreatedEmpId())
                    .createdEmpName(cEmpName)
                    .createdDatetime(sm.getCreatedDatetime())
                    .createdApp(sm.getCreatedApp())
                    .build();
        }).toList();

        return ItemMasterResponseDto.builder()
                .id(entity.getId())
                .bgId(entity.getBgId())
                .groupName(groupName)
                .buId(entity.getBuId())
                .businessUnitName(businessUnitName)
                .itemName(entity.getItemName())
                .itemCode(entity.getItemCode())
                .uomId(entity.getUomId())
                .uomName(uomName)
                .isAssetItem(entity.getIsAssetItem())
                .isSalesItem(entity.getIsSalesItem())
                .isImportItem(entity.getIsImportItem())
                .isSetItem(entity.getIsSetItem())
                .depriciationMethodId(entity.getDepriciationMethodId())
                .depriciationMethodName(depriciationMethodName)
                .usefulLife(entity.getUsefulLife())
                .depreciationRate(entity.getDepreciationRate())
                .depreciationFrequency(entity.getDepreciationFrequency())
                .assetNature(entity.getAssetNature())
                .hsCode(entity.getHsCode())
                .vatRatePer(entity.getVatRatePer())
                .customDutyRatePer(entity.getCustomDutyRatePer())
                .supplementaryDutyPer(entity.getSupplementaryDutyPer())
                .regulatoryDutyPer(entity.getRegulatoryDutyPer())
                .advanceTaxPer(entity.getAdvanceTaxPer())
                .advanceIncomeTaxPer(entity.getAdvanceIncomeTaxPer())
                .openingDate(entity.getOpeningDate())
                .openingQty(entity.getOpeningQty())
                .openingStockValue(entity.getOpeningStockValue())
                .minStockLevel(entity.getMinStockLevel())
                .maxStockLevel(entity.getMaxStockLevel())
                .reorderLevel(entity.getReorderLevel())
                .isBarchTracking(entity.getIsBarchTracking())
                .itemCategoryId(entity.getItemCategoryId())
                .itemCategoryName(itemCategoryName)
                .itemStoreId(entity.getItemStoreId())
                .itemStoreName(itemStoreName)
                .status(entity.getStatus())
                .itemSpecifications(specDtos)
                .itemSets(setDtos)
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
}
