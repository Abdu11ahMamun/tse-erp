package com.tse.erp.module.asset.service.impl;

import com.tse.erp.common.AppConstants;
import com.tse.erp.common.StatusUtil;
import com.tse.erp.common.ValidationUtil;
import com.tse.erp.security.CurrentUser;
import com.tse.erp.exception.BadRequestException;
import com.tse.erp.exception.DuplicateResourceException;
import com.tse.erp.exception.ResourceNotFoundException;
import com.tse.erp.module.accounting.repository.AfmSupplierInfoRepository;
import com.tse.erp.module.admin.entity.BusinessUnit;
import com.tse.erp.module.admin.repository.BusinessGroupRepository;
import com.tse.erp.module.admin.repository.BusinessUnitRepository;
import com.tse.erp.module.asset.dto.AssetAllocationHistoryDto;
import com.tse.erp.module.asset.dto.AssetBookItemSpecDto;
import com.tse.erp.module.asset.dto.AssetBookRegisterDto;
import com.tse.erp.module.asset.dto.AssetRemarksHistoryDto;
import com.tse.erp.module.asset.entity.AssetAllocationHistory;
import com.tse.erp.module.asset.entity.AssetBookItemSpec;
import com.tse.erp.module.asset.entity.AssetBookRegister;
import com.tse.erp.module.asset.entity.AssetRemarksHistory;
import com.tse.erp.module.asset.repository.AssetAllocationHistoryRepository;
import com.tse.erp.module.asset.repository.AssetBookItemSpecRepository;
import com.tse.erp.module.asset.repository.AssetBookRegisterRepository;
import com.tse.erp.module.asset.repository.AssetItemRepository;
import com.tse.erp.module.asset.repository.AssetLocationRepository;
import com.tse.erp.module.asset.repository.AssetLookupValueRepository;
import com.tse.erp.module.asset.repository.AssetRemarksHistoryRepository;
import com.tse.erp.module.asset.repository.DepriCategoryRepository;
import com.tse.erp.module.asset.service.AssetBookRegisterService;
import com.tse.erp.module.item.repository.ItemMasterRepository;
import com.tse.erp.module.item.repository.ItemSpecificationRepository;
import com.tse.erp.module.hr.entity.Department;
import com.tse.erp.module.hr.repository.DepartmentRepository;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.item.repository.ItemStoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AssetBookRegisterServiceImpl implements AssetBookRegisterService {

    private final AssetBookRegisterRepository repository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;
    private final AssetItemRepository assetItemRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final AfmSupplierInfoRepository afmSupplierInfoRepository;
    private final DepriCategoryRepository depriCategoryRepository;
    private final AssetBookItemSpecRepository assetBookItemSpecRepository;
    private final AssetLookupValueRepository assetLookupValueRepository;
    private final ItemMasterRepository itemMasterRepository;
    private final ItemSpecificationRepository itemSpecificationRepository;
    private final AssetAllocationHistoryRepository assetAllocationHistoryRepository;
    private final AssetRemarksHistoryRepository assetRemarksHistoryRepository;
    private final AssetLocationRepository assetLocationRepository;
    private final ItemStoreRepository itemStoreRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AssetBookRegisterDto> getAllAssetBookRegisters(Long buId) {
        List<AssetBookRegister> list = (buId == null)
                ? repository.findAllByOrderByIdDesc()
                : repository.findByBuIdOrderByIdDesc(buId);
        return list.stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AssetBookRegisterDto getAssetBookRegisterById(Long id) {
        return toDto(findEntity(id));
    }

    @Override
    @Transactional
    public AssetBookRegisterDto createAssetBookRegister(AssetBookRegisterDto dto) {
        AssetBookRegister entity = new AssetBookRegister();
        validateAndApply(entity, dto, null);
        entity.setId(null);
        AssetBookRegister saved = repository.save(entity);
        saveItemSpecs(saved.getId(), saved.getBgId(), saved.getBuId(), dto.getItemSpecifications());
        return toDto(saved);
    }

    @Override
    @Transactional
    public AssetBookRegisterDto updateAssetBookRegister(Long id, AssetBookRegisterDto dto) {
        AssetBookRegister existing = findEntity(id);
        validateAndApply(existing, dto, id);
        applyUpdateAudit(existing);
        AssetBookRegister saved = repository.saveAndFlush(existing);
        saveItemSpecs(id, saved.getBgId(), saved.getBuId(), dto.getItemSpecifications());
        return toDto(saved);
    }

    @Override
    @Transactional
    public AssetBookRegisterDto changeStatus(Long id, Integer status) {
        AssetBookRegister entity = findEntity(id);
        entity.setStatus(StatusUtil.validate(status));
        applyUpdateAudit(entity);
        return toDto(repository.saveAndFlush(entity));
    }

    @Override
    @Transactional
    public AssetBookRegisterDto approveAssetBookRegister(Long id) {
        AssetBookRegister entity = findEntity(id);
        if ("Approved".equalsIgnoreCase(entity.getAssetApprovalStatus())) {
            throw new BadRequestException("Asset Book Register is already approved.");
        }

        entity.setAssetApprovalStatus("Approved");
        applyUpdateAudit(entity);
        AssetBookRegister saved = repository.saveAndFlush(entity);

        LocalDate fromDate = saved.getAllocationDate() != null ? saved.getAllocationDate() : LocalDate.now();
        AssetAllocationHistory history = AssetAllocationHistory.builder()
                .bgId(saved.getBgId())
                .buId(saved.getBuId())
                .assetBookId(saved.getId())
                .allocationType(saved.getAllocationType())
                .allocationRefId(saved.getAllocationRefId())
                .usagesStatus(saved.getUsageStatus())
                .assetCondition(saved.getAssetCondition())
                .fromDate(fromDate)
                .toDate(null)
                .duration(calculateDuration(fromDate, null))
                .assetStatus(saved.getAssetStatus())
                .build();
        history.setStatus(1);
        history.setCreatedDatetime(LocalDateTime.now());
        history.setCreatedApp(AppConstants.APP_NAME);
        CurrentUser.get().ifPresent(u -> {
            history.setCreatedUserId(u.userId());
            history.setCreatedEmpId(u.empId());
        });
        assetAllocationHistoryRepository.saveAndFlush(history);

        return toDto(saved);
    }

    private String calculateDuration(LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null) return null;
        LocalDate endDate = toDate != null ? toDate : LocalDate.now();
        long days = ChronoUnit.DAYS.between(fromDate, endDate);
        if (days < 0) days = 0;
        return days == 1 ? "1 Day" : days + " Days";
    }

    private void applyUpdateAudit(AssetBookRegister entity) {
        entity.setUpdatedDatetime(LocalDateTime.now());
        entity.setUpdatedApp(AppConstants.APP_NAME);
        CurrentUser.get().ifPresent(u -> {
            entity.setUpdatedUserId(u.userId());
            entity.setUpdatedEmpId(u.empId());
        });
    }

    @Override
    @Transactional
    public void deleteAssetBookRegister(Long id) {
        AssetBookRegister entity = findEntity(id);
        assetBookItemSpecRepository.deleteByAssetBookId(id);
        repository.delete(entity);
    }

    private List<AssetBookItemSpecDto> getItemSpecsForBook(Long assetBookId) {
        if (assetBookId == null) return Collections.emptyList();
        List<AssetBookItemSpec> list = assetBookItemSpecRepository.findByAssetBookIdOrderBySlNoAscIdAsc(assetBookId);
        if (list == null || list.isEmpty()) return Collections.emptyList();

        return list.stream().map(spec -> {
            String itemName = itemMasterRepository.findById(spec.getAssetItemId())
                    .map(com.tse.erp.module.item.entity.ItemMaster::getItemName)
                    .orElseGet(() -> assetItemRepository.findById(spec.getAssetItemId())
                            .map(com.tse.erp.module.asset.entity.AssetItem::getItemName)
                            .orElse(""));
            String specName = itemSpecificationRepository.findById(spec.getItemSpecId())
                    .map(com.tse.erp.module.item.entity.ItemSpecification::getSpecName)
                    .orElseGet(() -> assetLookupValueRepository.findById(spec.getItemSpecId())
                            .map(com.tse.erp.module.asset.entity.AssetLookupValue::getValue)
                            .orElse(""));
            return AssetBookItemSpecDto.builder()
                    .id(spec.getId())
                    .assetBookId(spec.getAssetBookId())
                    .slNo(spec.getSlNo())
                    .assetItemId(spec.getAssetItemId())
                    .assetItemName(itemName)
                    .itemSpecId(spec.getItemSpecId())
                    .itemSpecName(specName)
                    .itemSpecValue(spec.getItemSpecValue())
                    .isRequired(spec.getIsRequired())
                    .build();
        }).toList();
    }

    private void saveItemSpecs(Long assetBookId, Long bgId, Long buId, List<AssetBookItemSpecDto> specDtos) {
        assetBookItemSpecRepository.deleteByAssetBookId(assetBookId);
        if (specDtos == null || specDtos.isEmpty()) {
            return;
        }

        List<AssetBookItemSpec> entities = new ArrayList<>();
        for (int i = 0; i < specDtos.size(); i++) {
            AssetBookItemSpecDto d = specDtos.get(i);
            if (d == null) continue;

            Long assetItemId = (d.getAssetItemId() != null && d.getAssetItemId() > 0) ? d.getAssetItemId() : null;
            if (assetItemId == null && d.getAssetItemName() != null && !d.getAssetItemName().trim().isEmpty()) {
                String name = d.getAssetItemName().trim();
                assetItemId = itemMasterRepository.findAll().stream()
                        .filter(item -> name.equalsIgnoreCase(item.getItemName()))
                        .map(com.tse.erp.module.item.entity.ItemMaster::getId)
                        .findFirst()
                        .orElseGet(() -> assetItemRepository.findAll().stream()
                                .filter(item -> name.equalsIgnoreCase(item.getItemName()))
                                .map(com.tse.erp.module.asset.entity.AssetItem::getId)
                                .findFirst()
                                .orElse(null));
            }
            if (assetItemId == null) continue;

            Long itemSpecId = (d.getItemSpecId() != null && d.getItemSpecId() > 0) ? d.getItemSpecId() : null;
            if (itemSpecId == null && d.getItemSpecName() != null && !d.getItemSpecName().trim().isEmpty()) {
                String searchVal = d.getItemSpecName().trim();
                itemSpecId = itemSpecificationRepository.findAll().stream()
                        .filter(is -> searchVal.equalsIgnoreCase(is.getSpecName()))
                        .map(com.tse.erp.module.item.entity.ItemSpecification::getId)
                        .findFirst()
                        .orElseGet(() -> assetLookupValueRepository.findAll().stream()
                                .filter(lv -> searchVal.equalsIgnoreCase(lv.getValue()))
                                .map(com.tse.erp.module.asset.entity.AssetLookupValue::getId)
                                .findFirst()
                                .orElse(null));
            }
            if (itemSpecId == null) continue;

            AssetBookItemSpec spec = AssetBookItemSpec.builder()
                    .bgId(bgId)
                    .buId(buId)
                    .assetBookId(assetBookId)
                    .slNo(d.getSlNo() != null ? d.getSlNo() : i + 1)
                    .assetItemId(assetItemId)
                    .itemSpecId(itemSpecId)
                    .itemSpecValue(d.getItemSpecValue() != null ? d.getItemSpecValue().trim() : null)
                    .isRequired(d.getIsRequired() != null ? d.getIsRequired() : 1)
                    .build();
            spec.setStatus(1);
            spec.setCreatedApp(AppConstants.APP_NAME);
            CurrentUser.get().ifPresent(u -> {
                spec.setCreatedUserId(u.userId());
                spec.setCreatedEmpId(u.empId());
            });
            entities.add(spec);
        }
        if (!entities.isEmpty()) {
            assetBookItemSpecRepository.saveAll(entities);
        }
    }

    private List<AssetAllocationHistoryDto> getAllocationHistoryForBook(Long assetBookId) {
        if (assetBookId == null || assetAllocationHistoryRepository == null) return Collections.emptyList();
        List<AssetAllocationHistory> list = assetAllocationHistoryRepository.findByAssetBookIdOrderByFromDateDescIdDesc(assetBookId);
        if (list == null || list.isEmpty()) return Collections.emptyList();

        java.util.Map<Long, String> employeeMap = new java.util.HashMap<>();
        return list.stream().map(e -> {
            String refName = "";
            if (e.getAllocationRefId() != null) {
                String aType = e.getAllocationType() != null ? e.getAllocationType().trim().toLowerCase() : "";
                if (aType.contains("store")) {
                    refName = itemStoreRepository != null
                            ? itemStoreRepository.findById(e.getAllocationRefId())
                                .map(st -> (st.getStoreCode() != null && !st.getStoreCode().trim().isEmpty())
                                        ? st.getStoreCode().trim() + " - " + st.getStoreName()
                                        : st.getStoreName())
                                .orElse("Store #" + e.getAllocationRefId())
                            : "Store #" + e.getAllocationRefId();
                } else if (aType.contains("location")) {
                    refName = assetLocationRepository != null
                            ? assetLocationRepository.findById(e.getAllocationRefId())
                                .map(loc -> (loc.getLocationCode() != null && !loc.getLocationCode().trim().isEmpty())
                                        ? loc.getLocationCode().trim() + " - " + loc.getLocationName()
                                        : loc.getLocationName())
                                .orElse("Loc #" + e.getAllocationRefId())
                            : "Loc #" + e.getAllocationRefId();
                } else if (aType.contains("department")) {
                    refName = departmentRepository.findById(e.getAllocationRefId())
                            .map(Department::getDepartmentName)
                            .orElse("Dept #" + e.getAllocationRefId());
                } else {
                    refName = employeeMap.computeIfAbsent(e.getAllocationRefId(), id ->
                            employeeRepository.findById(id)
                                    .map(emp -> {
                                        String code = emp.getEmployeeCode() != null ? emp.getEmployeeCode().trim() : "";
                                        String name = emp.getEmployeeName() != null ? emp.getEmployeeName().trim() : "";
                                        return (code.isEmpty() ? name : code + " - " + name);
                                    })
                                    .orElse("Ref #" + id)
                    );
                }
            }
            String computedDuration = e.getToDate() == null
                    ? calculateDuration(e.getFromDate(), null)
                    : (e.getDuration() != null && !e.getDuration().isBlank()
                            ? e.getDuration()
                            : calculateDuration(e.getFromDate(), e.getToDate()));
            return AssetAllocationHistoryDto.builder()
                    .id(e.getId())
                    .bgId(e.getBgId())
                    .buId(e.getBuId())
                    .assetBookId(e.getAssetBookId())
                    .allocationType(e.getAllocationType())
                    .allocationRefId(e.getAllocationRefId())
                    .referenceName(refName)
                    .usagesStatus(e.getUsagesStatus())
                    .assetCondition(e.getAssetCondition())
                    .fromDate(e.getFromDate())
                    .toDate(e.getToDate())
                    .duration(computedDuration)
                    .assetStatus(e.getAssetStatus())
                    .createdUserId(e.getCreatedUserId())
                    .createdEmpId(e.getCreatedEmpId())
                    .createdDatetime(e.getCreatedDatetime())
                    .updatedUserId(e.getUpdatedUserId())
                    .updatedEmpId(e.getUpdatedEmpId())
                    .updatedDatetime(e.getUpdatedDatetime())
                    .createdApp(e.getCreatedApp())
                    .updatedApp(e.getUpdatedApp())
                    .status(e.getStatus())
                    .build();
        }).toList();
    }

    private List<AssetRemarksHistoryDto> getRemarksHistoryForBook(Long assetBookId) {
        if (assetBookId == null || assetRemarksHistoryRepository == null) return Collections.emptyList();
        List<AssetRemarksHistory> list = assetRemarksHistoryRepository.findByAssetBookIdOrderByRemarksDateDescIdDesc(assetBookId);
        if (list == null || list.isEmpty()) return Collections.emptyList();

        return list.stream().map(e -> AssetRemarksHistoryDto.builder()
                .id(e.getId())
                .bgId(e.getBgId())
                .buId(e.getBuId())
                .assetBookId(e.getAssetBookId())
                .remarksDate(e.getRemarksDate())
                .remarksInDetails(e.getRemarksInDetails())
                .remarksSources(e.getRemarksSources())
                .createdUserId(e.getCreatedUserId())
                .createdEmpId(e.getCreatedEmpId())
                .createdDatetime(e.getCreatedDatetime())
                .updatedUserId(e.getUpdatedUserId())
                .updatedEmpId(e.getUpdatedEmpId())
                .updatedDatetime(e.getUpdatedDatetime())
                .createdApp(e.getCreatedApp())
                .updatedApp(e.getUpdatedApp())
                .status(e.getStatus())
                .build()
        ).toList();
    }

    private AssetBookRegister findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Asset Book Register not found with id: " + id));
    }

    private void validateAndApply(AssetBookRegister target, AssetBookRegisterDto d, Long selfId) {
        if (d == null) {
            throw new BadRequestException("Payload cannot be empty");
        }

        if (d.getBuId() == null) {
            throw new BadRequestException("Business Unit cannot be empty");
        }
        BusinessUnit bu = businessUnitRepository.findById(d.getBuId())
                .orElseThrow(() -> new ResourceNotFoundException("Business Unit not found with id: " + d.getBuId()));

        Long bgId = d.getBgId() != null ? d.getBgId() : bu.getBgId();
        if (bgId == null) {
            throw new BadRequestException("Business Group cannot be empty");
        }
        if (!businessGroupRepository.existsById(bgId)) {
            throw new ResourceNotFoundException("Business Group not found with id: " + bgId);
        }

        // asset_no mandatory & uniqueness check per BU
        String assetNo = ValidationUtil.optionalText(d.getAssetNo(), "Asset no", 50);
        if (assetNo == null) {
            throw new BadRequestException("Asset No is required");
        }
        boolean duplicate = repository.findByBuIdAndAssetNoIgnoreCase(d.getBuId(), assetNo).stream()
                .anyMatch(x -> selfId == null || !x.getId().equals(selfId));
        if (duplicate) {
            throw new DuplicateResourceException("Asset no already exists: " + assetNo);
        }

        // FK validations if provided (supports ItemMaster and legacy AssetItem)
        if (d.getAssetItemId() != null
                && !itemMasterRepository.existsById(d.getAssetItemId())
                && !assetItemRepository.existsById(d.getAssetItemId())) {
            throw new ResourceNotFoundException("Asset Item not found with id: " + d.getAssetItemId());
        }
        if (d.getAssetMajorCategoryId() != null && !depriCategoryRepository.existsById(d.getAssetMajorCategoryId())) {
            throw new ResourceNotFoundException("Asset Major Category (Depreciation Category) not found with id: " + d.getAssetMajorCategoryId());
        }
        Long resolvedAssetOwnerId = d.getAssetOwnerId();
        if (resolvedAssetOwnerId == null && d.getAssetItemId() != null && itemMasterRepository != null) {
            resolvedAssetOwnerId = itemMasterRepository.findById(d.getAssetItemId())
                    .map(com.tse.erp.module.item.entity.ItemMaster::getAssetOwnerId)
                    .orElse(null);
        }
        if (resolvedAssetOwnerId != null && !departmentRepository.existsById(resolvedAssetOwnerId)) {
            throw new ResourceNotFoundException("Asset Owner (Department) not found with id: " + resolvedAssetOwnerId);
        }
        if (d.getAllocationRefId() != null) {
            String allocType = d.getAllocationType() != null ? d.getAllocationType().trim().toLowerCase() : "";
            if (allocType.contains("store")) {
                if (itemStoreRepository != null && !itemStoreRepository.existsById(d.getAllocationRefId())) {
                    throw new ResourceNotFoundException("Allocation Store not found with id: " + d.getAllocationRefId());
                }
            } else if (allocType.contains("location")) {
                if (assetLocationRepository != null && !assetLocationRepository.existsById(d.getAllocationRefId())) {
                    throw new ResourceNotFoundException("Allocation Location not found with id: " + d.getAllocationRefId());
                }
            } else if (allocType.contains("department")) {
                if (!departmentRepository.existsById(d.getAllocationRefId())) {
                    throw new ResourceNotFoundException("Allocation Department not found with id: " + d.getAllocationRefId());
                }
            } else {
                if (!employeeRepository.existsById(d.getAllocationRefId())) {
                    throw new ResourceNotFoundException("Allocation Employee not found with id: " + d.getAllocationRefId());
                }
            }
        }
        if (d.getSupplierId() != null && !afmSupplierInfoRepository.existsById(d.getSupplierId())) {
            throw new ResourceNotFoundException("Supplier not found with id: " + d.getSupplierId());
        }
        if (d.getWarProviderSupplierId() != null && !afmSupplierInfoRepository.existsById(d.getWarProviderSupplierId())) {
            throw new ResourceNotFoundException("Warranty Provider Supplier not found with id: " + d.getWarProviderSupplierId());
        }
        if (d.getGuarProviderSupplierId() != null && !afmSupplierInfoRepository.existsById(d.getGuarProviderSupplierId())) {
            throw new ResourceNotFoundException("Guaranty Provider Supplier not found with id: " + d.getGuarProviderSupplierId());
        }
        if (d.getDepriciationMethodId() != null && !depriCategoryRepository.existsById(d.getDepriciationMethodId())) {
            throw new ResourceNotFoundException("Depreciation Category not found with id: " + d.getDepriciationMethodId());
        }

        if (d.getStatus() != null) {
            target.setStatus(StatusUtil.validate(d.getStatus()));
        }

        target.setBgId(bgId);
        target.setBuId(d.getBuId());
        target.setAssetItemId(d.getAssetItemId());
        target.setAssetNo(assetNo);
        target.setIsSetItem(d.getIsSetItem() != null ? d.getIsSetItem() : 0);
        target.setAssetMajorCategoryId(d.getAssetMajorCategoryId());
        target.setAssetOwnerId(resolvedAssetOwnerId);
        target.setAllocationType(ValidationUtil.optionalText(d.getAllocationType(), "Allocation type", 50));
        target.setAllocationRefId(d.getAllocationRefId());
        target.setUsageStatus(ValidationUtil.optionalText(d.getUsageStatus(), "Usage status", 50));
        target.setAssetCondition(ValidationUtil.optionalText(d.getAssetCondition(), "Asset condition", 50));
        target.setAssetStatus(ValidationUtil.optionalText(d.getAssetStatus(), "Asset status", 50));
        target.setAllocationDate(d.getAllocationDate());

        target.setPurchaseThrough(ValidationUtil.optionalText(d.getPurchaseThrough(), "Purchase through", 50));
        target.setPurchaseOrderNo(ValidationUtil.optionalText(d.getPurchaseOrderNo(), "Purchase order no", 50));
        target.setSupplierId(d.getSupplierId());
        target.setReceivedDate(d.getReceivedDate());

        target.setWarCoverage(ValidationUtil.optionalText(d.getWarCoverage(), "Warranty coverage", 50));
        target.setWarProviderType(ValidationUtil.optionalText(d.getWarProviderType(), "Warranty provider type", 50));
        target.setWarProviderSupplierId(d.getWarProviderSupplierId());
        target.setWarRefNo(ValidationUtil.optionalText(d.getWarRefNo(), "Warranty ref no", 50));
        target.setWarTerms(ValidationUtil.optionalText(d.getWarTerms(), "Warranty terms", 500));
        target.setWarMonths(d.getWarMonths());
        target.setWarStartDate(d.getWarStartDate());
        target.setWarEndDate(d.getWarEndDate());
        target.setWarStatus(ValidationUtil.optionalText(d.getWarStatus(), "Warranty status", 50));

        target.setGuarCoverage(ValidationUtil.optionalText(d.getGuarCoverage(), "Guaranty coverage", 50));
        target.setGuarProviderType(ValidationUtil.optionalText(d.getGuarProviderType(), "Guaranty provider type", 50));
        target.setGuarProviderSupplierId(d.getGuarProviderSupplierId());
        target.setGuarRefNo(ValidationUtil.optionalText(d.getGuarRefNo(), "Guaranty ref no", 50));
        target.setGuarTerms(ValidationUtil.optionalText(d.getGuarTerms(), "Guaranty terms", 500));
        target.setGuarMonths(d.getGuarMonths());
        target.setGuarStartDate(d.getGuarStartDate());
        target.setGuarEndDate(d.getGuarEndDate());
        target.setGuarStatus(ValidationUtil.optionalText(d.getGuarStatus(), "Guaranty status", 50));

        target.setAssetValue(scale(d.getAssetValue()));
        target.setSalvageValue(scale(d.getSalvageValue()));
        target.setDepriciationValue(scale(d.getDepriciationValue()));
        target.setDepriciationMethodId(d.getDepriciationMethodId());
        target.setDepriciationFrequency(ValidationUtil.optionalText(d.getDepriciationFrequency(), "Depreciation frequency", 50));
        target.setUsefulLife(d.getUsefulLife());
        target.setDepriciationStartDate(d.getDepriciationStartDate());
        target.setDepriciationEndDate(d.getDepriciationEndDate());

        target.setAccumulatedDepriciation(scale(d.getAccumulatedDepriciation()));
        target.setAssetBookValue(scale(d.getAssetBookValue()));
        String approvalStatus = ValidationUtil.optionalText(d.getAssetApprovalStatus(), "Asset approval status", 50);
        if (approvalStatus == null) {
            approvalStatus = target.getAssetApprovalStatus() != null && !target.getAssetApprovalStatus().isBlank()
                    ? target.getAssetApprovalStatus()
                    : "Draft";
        }
        target.setAssetApprovalStatus(approvalStatus);
    }

    private BigDecimal scale(BigDecimal val) {
        return val == null ? null : val.setScale(2, RoundingMode.HALF_UP);
    }

    private AssetBookRegisterDto toDto(AssetBookRegister e) {
        if (e == null) return null;
        return AssetBookRegisterDto.builder()
                .id(e.getId())
                .bgId(e.getBgId())
                .buId(e.getBuId())
                .assetItemId(e.getAssetItemId())
                .assetNo(e.getAssetNo())
                .isSetItem(e.getIsSetItem() != null ? e.getIsSetItem() : 0)
                .assetMajorCategoryId(e.getAssetMajorCategoryId())
                .assetOwnerId(e.getAssetOwnerId())
                .allocationType(e.getAllocationType())
                .allocationRefId(e.getAllocationRefId())
                .usageStatus(e.getUsageStatus())
                .assetCondition(e.getAssetCondition())
                .assetStatus(e.getAssetStatus())
                .allocationDate(e.getAllocationDate())
                .purchaseThrough(e.getPurchaseThrough())
                .purchaseOrderNo(e.getPurchaseOrderNo())
                .supplierId(e.getSupplierId())
                .receivedDate(e.getReceivedDate())
                .warCoverage(e.getWarCoverage())
                .warProviderType(e.getWarProviderType())
                .warProviderSupplierId(e.getWarProviderSupplierId())
                .warRefNo(e.getWarRefNo())
                .warTerms(e.getWarTerms())
                .warMonths(e.getWarMonths())
                .warStartDate(e.getWarStartDate())
                .warEndDate(e.getWarEndDate())
                .warStatus(e.getWarStatus())
                .guarCoverage(e.getGuarCoverage())
                .guarProviderType(e.getGuarProviderType())
                .guarProviderSupplierId(e.getGuarProviderSupplierId())
                .guarRefNo(e.getGuarRefNo())
                .guarTerms(e.getGuarTerms())
                .guarMonths(e.getGuarMonths())
                .guarStartDate(e.getGuarStartDate())
                .guarEndDate(e.getGuarEndDate())
                .guarStatus(e.getGuarStatus())
                .assetValue(e.getAssetValue())
                .salvageValue(e.getSalvageValue())
                .depriciationValue(e.getDepriciationValue())
                .depriciationMethodId(e.getDepriciationMethodId())
                .depriciationFrequency(e.getDepriciationFrequency())
                .usefulLife(e.getUsefulLife())
                .depriciationStartDate(e.getDepriciationStartDate())
                .depriciationEndDate(e.getDepriciationEndDate())
                .accumulatedDepriciation(e.getAccumulatedDepriciation())
                .assetBookValue(e.getAssetBookValue())
                .assetApprovalStatus(e.getAssetApprovalStatus())
                .itemSpecifications(getItemSpecsForBook(e.getId()))
                .allocationHistory(getAllocationHistoryForBook(e.getId()))
                .remarksHistory(getRemarksHistoryForBook(e.getId()))
                .createdUserId(e.getCreatedUserId())
                .createdEmpId(e.getCreatedEmpId())
                .createdDatetime(e.getCreatedDatetime())
                .updatedUserId(e.getUpdatedUserId())
                .updatedEmpId(e.getUpdatedEmpId())
                .updatedDatetime(e.getUpdatedDatetime())
                .createdApp(e.getCreatedApp())
                .updatedApp(e.getUpdatedApp())
                .status(e.getStatus())
                .build();
    }
}
