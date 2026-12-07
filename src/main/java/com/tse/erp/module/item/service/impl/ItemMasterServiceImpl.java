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
import com.tse.erp.module.item.entity.ItemUom;
import com.tse.erp.module.asset.repository.AssetLookupValueRepository;
import com.tse.erp.module.item.repository.ItemUomRepository;
import com.tse.erp.module.hr.entity.Department;
import com.tse.erp.module.hr.entity.Employee;
import com.tse.erp.module.hr.repository.DepartmentRepository;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.item.dto.ItemMasterAttributeRateDto;
import com.tse.erp.module.item.dto.ItemMasterRequestDto;
import com.tse.erp.module.item.dto.ItemMasterResponseDto;
import com.tse.erp.module.item.dto.ItemMasterSalesRateDto;
import com.tse.erp.module.item.dto.ItemMasterSetDto;
import com.tse.erp.module.item.dto.ItemSpecicationMapDto;
import com.tse.erp.module.item.entity.ItemAttribute;
import com.tse.erp.module.item.entity.ItemBrand;
import com.tse.erp.module.item.entity.ItemCategory;
import com.tse.erp.module.item.entity.ItemMaster;
import com.tse.erp.module.item.entity.ItemMasterAttributeRate;
import com.tse.erp.module.item.entity.ItemMasterSalesRate;
import com.tse.erp.module.item.entity.ItemMasterSet;
import com.tse.erp.module.item.entity.ItemSpecicationMap;
import com.tse.erp.module.item.entity.ItemSpecification;
import com.tse.erp.module.item.entity.ItemStore;
import com.tse.erp.module.item.entity.ItemWarehouse;
import com.tse.erp.module.item.repository.ItemAttributeRepository;
import com.tse.erp.module.item.repository.ItemBrandRepository;
import com.tse.erp.module.item.repository.ItemCategoryRepository;
import com.tse.erp.module.item.repository.ItemStoreRepository;
import com.tse.erp.module.item.repository.ItemWarehouseRepository;
import com.tse.erp.module.item.repository.ItemMasterAttributeRateRepository;
import com.tse.erp.module.item.repository.ItemMasterRepository;
import com.tse.erp.module.item.repository.ItemMasterSalesRateRepository;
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
    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final AssetLookupValueRepository assetLookupValueRepository;
    private final ItemUomRepository itemUomRepository;
    private final ItemCategoryRepository itemCategoryRepository;
    private final ItemBrandRepository itemBrandRepository;
    private final ItemStoreRepository itemStoreRepository;
    private final ItemWarehouseRepository itemWarehouseRepository;
    private final ItemSpecicationMapRepository itemSpecicationMapRepository;
    private final ItemSpecificationRepository itemSpecificationRepository;
    private final ItemMasterSetRepository itemMasterSetRepository;
    private final ItemAttributeRepository itemAttributeRepository;
    private final ItemMasterAttributeRateRepository itemMasterAttributeRateRepository;
    private final ItemMasterSalesRateRepository itemMasterSalesRateRepository;

    @Override
    public List<ItemMasterResponseDto> getAllItemMasters(
            Long bgId,
            Long buId,
            String itemName,
            Integer isAssetItem,
            Integer isSalesItem,
            Integer isImportItem,
            Integer isSetItem,
            Long itemStoreId,
            Integer status) {
        String targetStoreId = itemStoreId != null ? String.valueOf(itemStoreId) : null;
        return itemMasterRepository.searchItemMasters(
                bgId, buId, itemName, isAssetItem, isSalesItem, isImportItem, isSetItem, status)
                .stream()
                .filter(m -> targetStoreId == null || hasStoreId(m.getItemStoreId(), targetStoreId))
                .map(this::toResponse)
                .toList();
    }

    private boolean hasStoreId(String csvStoreIds, String targetStoreId) {
        if (csvStoreIds == null || csvStoreIds.isBlank()) {
            return false;
        }
        for (String token : csvStoreIds.split(",")) {
            if (targetStoreId.equals(token.trim())) {
                return true;
            }
        }
        return false;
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
        if (request.getUomId() == null) {
            throw new BadRequestException("Item Unit is required");
        }
        int isAssetReq = request.getIsAssetItem() != null ? request.getIsAssetItem() : 0;
        if (isAssetReq == 1 && request.getAssetOwnerId() == null) {
            throw new BadRequestException("Asset Owner is required");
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

        int isAsset = request.getIsAssetItem() != null ? request.getIsAssetItem() : 0;
        int isSales = request.getIsSalesItem() != null ? request.getIsSalesItem() : 0;
        int isImport = request.getIsImportItem() != null ? request.getIsImportItem() : 0;
        String salesRateType = isSales == 1
                ? (request.getSalesRateType() != null && !request.getSalesRateType().isBlank()
                        ? request.getSalesRateType().trim()
                        : "Item wise")
                : null;
        int salesWarranty = isSales == 1 && request.getSalesWarranty() != null && request.getSalesWarranty() == 1 ? 1 : 0;
        int salesGuarantee = isSales == 1 && request.getSalesGuarantee() != null && request.getSalesGuarantee() == 1 ? 1 : 0;
        String warrantyDays = salesWarranty == 1 && request.getWarrantyDays() != null && !request.getWarrantyDays().isBlank()
                ? request.getWarrantyDays().trim()
                : null;
        String warrantyCriteria = salesWarranty == 1 && request.getWarrantyCriteria() != null && !request.getWarrantyCriteria().isBlank()
                ? request.getWarrantyCriteria().trim()
                : null;
        String guaranteeDays = salesGuarantee == 1 && request.getGuaranteeDays() != null && !request.getGuaranteeDays().isBlank()
                ? request.getGuaranteeDays().trim()
                : null;
        String guaranteeCriteria = salesGuarantee == 1 && request.getGuaranteeCriteria() != null && !request.getGuaranteeCriteria().isBlank()
                ? request.getGuaranteeCriteria().trim()
                : null;
        String cleanStoreIds = cleanCommaIds(request.getItemStoreId());
        if (cleanStoreIds == null) {
            throw new BadRequestException("Item Store is required");
        }
        String cleanWarehouseIds = cleanCommaIds(request.getItemWarehouseId());

        ItemMaster entity = ItemMaster.builder()
                .bgId(request.getBgId())
                .buId(request.getBuId())
                .itemName(itemName)
                .itemCode(itemCode)
                .uomId(request.getUomId())
                .isAssetItem(isAsset)
                .isSalesItem(isSales)
                .salesRateType(salesRateType)
                .salesWarranty(salesWarranty)
                .salesGuarantee(salesGuarantee)
                .warrantyDays(warrantyDays)
                .warrantyCriteria(warrantyCriteria)
                .guaranteeDays(guaranteeDays)
                .guaranteeCriteria(guaranteeCriteria)
                .isImportItem(isImport)
                .isSetItem(request.getIsSetItem() != null ? request.getIsSetItem() : 0)
                .depriciationMethodId(isAsset == 1 ? request.getDepriciationMethodId() : null)
                .usefulLife(isAsset == 1 ? request.getUsefulLife() : null)
                .depreciationRate(isAsset == 1 ? request.getDepreciationRate() : null)
                .depreciationFrequency(isAsset == 1 ? request.getDepreciationFrequency() : null)
                .assetNature(isAsset == 1 ? request.getAssetNature() : null)
                .assetOwnerId(isAsset == 1 ? request.getAssetOwnerId() : null)
                .hsCode(isImport == 1 ? request.getHsCode() : null)
                .vatRatePer(isImport == 1 ? request.getVatRatePer() : null)
                .customDutyRatePer(isImport == 1 ? request.getCustomDutyRatePer() : null)
                .supplementaryDutyPer(isImport == 1 ? request.getSupplementaryDutyPer() : null)
                .regulatoryDutyPer(isImport == 1 ? request.getRegulatoryDutyPer() : null)
                .advanceTaxPer(isImport == 1 ? request.getAdvanceTaxPer() : null)
                .advanceIncomeTaxPer(isImport == 1 ? request.getAdvanceIncomeTaxPer() : null)
                .openingDate(request.getOpeningDate())
                .openingQty(request.getOpeningQty())
                .openingStockValue(request.getOpeningStockValue())
                .minStockLevel(request.getMinStockLevel())
                .maxStockLevel(request.getMaxStockLevel())
                .reorderLevel(request.getReorderLevel())
                .isBarchTracking(request.getIsBarchTracking() != null ? request.getIsBarchTracking() : 0)
                .itemCategoryId(request.getItemCategoryId())
                .itemBrandId(request.getItemBrandId())
                .itemStoreId(cleanStoreIds)
                .itemWarehouseId(cleanWarehouseIds)
                .build();

        entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        entity.setCreatedApp(AppConstants.APP_NAME);

        ItemMaster saved = itemMasterRepository.save(entity);
        saveSpecifications(saved, request.getItemSpecifications());
        saveItemSets(saved, request.getItemSets());
        saveAttributeRates(saved, request.getItemAttributeRates());
        saveSalesRates(saved, request.getItemSalesRates());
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
        if (request.getUomId() == null) {
            throw new BadRequestException("Item Unit is required");
        }
        int isAssetReq = request.getIsAssetItem() != null ? request.getIsAssetItem() : 0;
        if (isAssetReq == 1 && request.getAssetOwnerId() == null) {
            throw new BadRequestException("Asset Owner is required");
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

        int isAsset = request.getIsAssetItem() != null ? request.getIsAssetItem() : 0;
        int isSales = request.getIsSalesItem() != null ? request.getIsSalesItem() : 0;
        int isImport = request.getIsImportItem() != null ? request.getIsImportItem() : 0;
        String salesRateType = isSales == 1
                ? (request.getSalesRateType() != null && !request.getSalesRateType().isBlank()
                        ? request.getSalesRateType().trim()
                        : "Item wise")
                : null;
        int salesWarranty = isSales == 1 && request.getSalesWarranty() != null && request.getSalesWarranty() == 1 ? 1 : 0;
        int salesGuarantee = isSales == 1 && request.getSalesGuarantee() != null && request.getSalesGuarantee() == 1 ? 1 : 0;
        String warrantyDays = salesWarranty == 1 && request.getWarrantyDays() != null && !request.getWarrantyDays().isBlank()
                ? request.getWarrantyDays().trim()
                : null;
        String warrantyCriteria = salesWarranty == 1 && request.getWarrantyCriteria() != null && !request.getWarrantyCriteria().isBlank()
                ? request.getWarrantyCriteria().trim()
                : null;
        String guaranteeDays = salesGuarantee == 1 && request.getGuaranteeDays() != null && !request.getGuaranteeDays().isBlank()
                ? request.getGuaranteeDays().trim()
                : null;
        String guaranteeCriteria = salesGuarantee == 1 && request.getGuaranteeCriteria() != null && !request.getGuaranteeCriteria().isBlank()
                ? request.getGuaranteeCriteria().trim()
                : null;
        String cleanStoreIds = cleanCommaIds(request.getItemStoreId());
        if (cleanStoreIds == null) {
            throw new BadRequestException("Item Store is required");
        }
        String cleanWarehouseIds = cleanCommaIds(request.getItemWarehouseId());

        existing.setBgId(request.getBgId());
        existing.setBuId(request.getBuId());
        existing.setItemName(itemName);
        existing.setItemCode(itemCode);
        existing.setUomId(request.getUomId());
        existing.setIsAssetItem(isAsset);
        existing.setIsSalesItem(isSales);
        existing.setSalesRateType(salesRateType);
        existing.setSalesWarranty(salesWarranty);
        existing.setSalesGuarantee(salesGuarantee);
        existing.setWarrantyDays(warrantyDays);
        existing.setWarrantyCriteria(warrantyCriteria);
        existing.setGuaranteeDays(guaranteeDays);
        existing.setGuaranteeCriteria(guaranteeCriteria);
        existing.setIsImportItem(isImport);
        existing.setIsSetItem(request.getIsSetItem() != null ? request.getIsSetItem() : 0);
        existing.setDepriciationMethodId(isAsset == 1 ? request.getDepriciationMethodId() : null);
        existing.setUsefulLife(isAsset == 1 ? request.getUsefulLife() : null);
        existing.setDepreciationRate(isAsset == 1 ? request.getDepreciationRate() : null);
        existing.setDepreciationFrequency(isAsset == 1 ? request.getDepreciationFrequency() : null);
        existing.setAssetNature(isAsset == 1 ? request.getAssetNature() : null);
        existing.setAssetOwnerId(isAsset == 1 ? request.getAssetOwnerId() : null);
        existing.setHsCode(isImport == 1 ? request.getHsCode() : null);
        existing.setVatRatePer(isImport == 1 ? request.getVatRatePer() : null);
        existing.setCustomDutyRatePer(isImport == 1 ? request.getCustomDutyRatePer() : null);
        existing.setSupplementaryDutyPer(isImport == 1 ? request.getSupplementaryDutyPer() : null);
        existing.setRegulatoryDutyPer(isImport == 1 ? request.getRegulatoryDutyPer() : null);
        existing.setAdvanceTaxPer(isImport == 1 ? request.getAdvanceTaxPer() : null);
        existing.setAdvanceIncomeTaxPer(isImport == 1 ? request.getAdvanceIncomeTaxPer() : null);
        existing.setOpeningDate(request.getOpeningDate());
        existing.setOpeningQty(request.getOpeningQty());
        existing.setOpeningStockValue(request.getOpeningStockValue());
        existing.setMinStockLevel(request.getMinStockLevel());
        existing.setMaxStockLevel(request.getMaxStockLevel());
        existing.setReorderLevel(request.getReorderLevel());
        existing.setIsBarchTracking(request.getIsBarchTracking() != null ? request.getIsBarchTracking() : 0);
        existing.setItemCategoryId(request.getItemCategoryId());
        existing.setItemBrandId(request.getItemBrandId());
        existing.setItemStoreId(cleanStoreIds);
        existing.setItemWarehouseId(cleanWarehouseIds);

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
        if (request.getItemAttributeRates() != null
                || saved.getIsSalesItem() == null
                || saved.getIsSalesItem() != 1
                || !"Attribute wise".equalsIgnoreCase(saved.getSalesRateType())) {
            saveAttributeRates(saved, request.getItemAttributeRates());
        }
        if (request.getItemSalesRates() != null
                || saved.getIsSalesItem() == null
                || saved.getIsSalesItem() != 1
                || "Attribute wise".equalsIgnoreCase(saved.getSalesRateType())) {
            saveSalesRates(saved, request.getItemSalesRates());
        }
        return toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteItemMaster(Long id) {
        ItemMaster existing = findItemMaster(id);
        itemSpecicationMapRepository.deleteByItemMasterId(id);
        itemMasterSetRepository.deleteByItemMasterId(id);
        itemMasterAttributeRateRepository.deleteByItemId(id);
        itemMasterSalesRateRepository.deleteByItemId(id);
        itemMasterRepository.delete(existing);
    }

    private void saveSpecifications(ItemMaster entity, List<ItemSpecicationMapDto> specDtos) {
        if (Integer.valueOf(1).equals(entity.getIsSetItem())) {
            itemSpecicationMapRepository.deleteByItemMasterId(entity.getId());
            return;
        }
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

    private void saveAttributeRates(ItemMaster entity, List<ItemMasterAttributeRateDto> attrDtos) {
        itemMasterAttributeRateRepository.deleteByItemId(entity.getId());
        if (entity.getIsSalesItem() == null
                || entity.getIsSalesItem() != 1
                || !"Attribute wise".equalsIgnoreCase(entity.getSalesRateType())
                || attrDtos == null) {
            return;
        }
        Set<Long> seenAttributeIds = new HashSet<>();
        for (ItemMasterAttributeRateDto dto : attrDtos) {
            if (dto == null || dto.getAttributeId() == null) {
                continue;
            }
            if (!seenAttributeIds.add(dto.getAttributeId())) {
                throw new DuplicateResourceException("Duplicate attribute is not allowed in Item Attributes (Attribute ID: " + dto.getAttributeId() + ")");
            }
            itemAttributeRepository.findById(dto.getAttributeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Item Attribute not found with id: " + dto.getAttributeId()));
            ItemMasterAttributeRate attrRate = ItemMasterAttributeRate.builder()
                    .bgId(entity.getBgId())
                    .buId(entity.getBuId())
                    .itemId(entity.getId())
                    .attributeId(dto.getAttributeId())
                    .price(dto.getPrice())
                    .openingStock(dto.getOpeningStock())
                    .openingDate(dto.getOpeningDate())
                    .build();
            attrRate.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
            attrRate.setCreatedApp(AppConstants.APP_NAME);
            itemMasterAttributeRateRepository.save(attrRate);
        }
    }

    private void saveSalesRates(ItemMaster entity, List<ItemMasterSalesRateDto> rateDtos) {
        itemMasterSalesRateRepository.deleteByItemId(entity.getId());
        if (entity.getIsSalesItem() == null
                || entity.getIsSalesItem() != 1
                || "Attribute wise".equalsIgnoreCase(entity.getSalesRateType())
                || rateDtos == null) {
            return;
        }
        for (ItemMasterSalesRateDto dto : rateDtos) {
            if (dto == null) {
                continue;
            }
            if (dto.getFromDate() == null && dto.getToDate() == null && dto.getRate() == null) {
                continue;
            }
            if (dto.getFromDate() != null && dto.getToDate() != null && dto.getFromDate().isAfter(dto.getToDate())) {
                throw new BadRequestException("From Date cannot be greater than To Date");
            }
            ItemMasterSalesRate salesRate = ItemMasterSalesRate.builder()
                    .bgId(entity.getBgId())
                    .buId(entity.getBuId())
                    .itemId(entity.getId())
                    .fromDate(dto.getFromDate())
                    .toDate(dto.getToDate())
                    .rate(dto.getRate())
                    .build();
            salesRate.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
            salesRate.setCreatedApp(AppConstants.APP_NAME);
            itemMasterSalesRateRepository.save(salesRate);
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

        String assetOwnerName = entity.getAssetOwnerId() != null
                ? departmentRepository.findById(entity.getAssetOwnerId()).map(Department::getDepartmentName).orElse(null)
                : null;

        String itemCategoryName = entity.getItemCategoryId() != null
                ? itemCategoryRepository.findById(entity.getItemCategoryId()).map(ItemCategory::getCategoryName).orElse(null)
                : null;

        String itemBrandName = entity.getItemBrandId() != null
                ? itemBrandRepository.findById(entity.getItemBrandId()).map(ItemBrand::getBrandName).orElse(null)
                : null;

        String itemStoreName = resolveStoreNames(entity.getItemStoreId());
        String itemWarehouseName = resolveWarehouseNames(entity.getItemWarehouseId());

        String uomName = entity.getUomId() != null
                ? itemUomRepository.findById(entity.getUomId()).map(ItemUom::getUnitName).orElse(null)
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

        List<ItemMasterAttributeRate> attrRates = itemMasterAttributeRateRepository.findByItemIdOrderByIdAsc(entity.getId());
        List<ItemMasterAttributeRateDto> attrRateDtos = attrRates.stream().map(ar -> {
            ItemAttribute attr = ar.getAttributeId() != null
                    ? itemAttributeRepository.findById(ar.getAttributeId()).orElse(null)
                    : null;
            String cUserName = ar.getCreatedUserId() != null
                    ? userRepository.findById(ar.getCreatedUserId()).map(User::getUserName).orElse(null)
                    : null;
            String cEmpName = ar.getCreatedEmpId() != null
                    ? employeeRepository.findById(ar.getCreatedEmpId())
                    .map(e -> (e.getEmployeeCode() != null && !e.getEmployeeCode().isBlank() ? e.getEmployeeCode() + ": " : "") + e.getEmployeeName()).orElse(null)
                    : null;

            return ItemMasterAttributeRateDto.builder()
                    .id(ar.getId())
                    .bgId(ar.getBgId())
                    .buId(ar.getBuId())
                    .itemId(ar.getItemId())
                    .attributeId(ar.getAttributeId())
                    .attributeName(attr != null ? attr.getAttributeName() : null)
                    .attributeCode(attr != null ? attr.getAttributeCode() : null)
                    .price(ar.getPrice())
                    .openingStock(ar.getOpeningStock())
                    .openingDate(ar.getOpeningDate())
                    .status(ar.getStatus())
                    .createdUserId(ar.getCreatedUserId())
                    .createdUserName(cUserName)
                    .createdEmpId(ar.getCreatedEmpId())
                    .createdEmpName(cEmpName)
                    .createdDatetime(ar.getCreatedDatetime())
                    .createdApp(ar.getCreatedApp())
                    .build();
        }).toList();

        List<ItemMasterSalesRate> salesRates = itemMasterSalesRateRepository.findByItemIdOrderByIdAsc(entity.getId());
        List<ItemMasterSalesRateDto> salesRateDtos = salesRates.stream().map(sr -> {
            String cUserName = sr.getCreatedUserId() != null
                    ? userRepository.findById(sr.getCreatedUserId()).map(User::getUserName).orElse(null)
                    : null;
            String cEmpName = sr.getCreatedEmpId() != null
                    ? employeeRepository.findById(sr.getCreatedEmpId())
                    .map(e -> (e.getEmployeeCode() != null && !e.getEmployeeCode().isBlank() ? e.getEmployeeCode() + ": " : "") + e.getEmployeeName()).orElse(null)
                    : null;

            return ItemMasterSalesRateDto.builder()
                    .id(sr.getId())
                    .bgId(sr.getBgId())
                    .buId(sr.getBuId())
                    .itemId(sr.getItemId())
                    .fromDate(sr.getFromDate())
                    .toDate(sr.getToDate())
                    .rate(sr.getRate())
                    .status(sr.getStatus())
                    .createdUserId(sr.getCreatedUserId())
                    .createdUserName(cUserName)
                    .createdEmpId(sr.getCreatedEmpId())
                    .createdEmpName(cEmpName)
                    .createdDatetime(sr.getCreatedDatetime())
                    .createdApp(sr.getCreatedApp())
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
                .salesRateType(entity.getSalesRateType())
                .salesWarranty(entity.getSalesWarranty())
                .salesGuarantee(entity.getSalesGuarantee())
                .warrantyDays(entity.getWarrantyDays())
                .warrantyCriteria(entity.getWarrantyCriteria())
                .guaranteeDays(entity.getGuaranteeDays())
                .guaranteeCriteria(entity.getGuaranteeCriteria())
                .isImportItem(entity.getIsImportItem())
                .isSetItem(entity.getIsSetItem())
                .depriciationMethodId(entity.getDepriciationMethodId())
                .depriciationMethodName(depriciationMethodName)
                .usefulLife(entity.getUsefulLife())
                .depreciationRate(entity.getDepreciationRate())
                .depreciationFrequency(entity.getDepreciationFrequency())
                .assetNature(entity.getAssetNature())
                .assetOwnerId(entity.getAssetOwnerId())
                .assetOwnerName(assetOwnerName)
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
                .itemBrandId(entity.getItemBrandId())
                .itemBrandName(itemBrandName)
                .itemStoreId(entity.getItemStoreId())
                .itemStoreName(itemStoreName)
                .itemWarehouseId(entity.getItemWarehouseId())
                .itemWarehouseName(itemWarehouseName)
                .status(entity.getStatus())
                .itemSpecifications(specDtos)
                .itemSets(setDtos)
                .itemAttributeRates(attrRateDtos)
                .itemSalesRates(salesRateDtos)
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

    private String cleanCommaIds(String raw) {
        if (raw == null || raw.isBlank()) return null;
        List<String> ids = java.util.Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
        return ids.isEmpty() ? null : String.join(",", ids);
    }

    private String resolveStoreNames(String storeIds) {
        if (storeIds == null || storeIds.isBlank()) return null;
        List<String> names = java.util.Arrays.stream(storeIds.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(idStr -> {
                    try {
                        Long sid = Long.parseLong(idStr);
                        return itemStoreRepository.findById(sid).map(ItemStore::getStoreName).orElse(null);
                    } catch (NumberFormatException ex) {
                        return null;
                    }
                })
                .filter(java.util.Objects::nonNull)
                .toList();
        return names.isEmpty() ? null : String.join(", ", names);
    }

    private String resolveWarehouseNames(String warehouseIds) {
        if (warehouseIds == null || warehouseIds.isBlank()) return null;
        List<String> names = java.util.Arrays.stream(warehouseIds.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(idStr -> {
                    try {
                        Long wid = Long.parseLong(idStr);
                        return itemWarehouseRepository.findById(wid).map(ItemWarehouse::getWarehouseName).orElse(null);
                    } catch (NumberFormatException ex) {
                        return null;
                    }
                })
                .filter(java.util.Objects::nonNull)
                .toList();
        return names.isEmpty() ? null : String.join(", ", names);
    }
}
