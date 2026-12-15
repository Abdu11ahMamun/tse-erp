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
import com.tse.erp.module.item.entity.ItemMaster;
import com.tse.erp.module.item.repository.ItemMasterRepository;
import com.tse.erp.module.item.repository.ItemSpecificationRepository;
import com.tse.erp.module.hr.entity.Department;
import com.tse.erp.module.hr.repository.DepartmentRepository;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.item.repository.ItemStoreRepository;
import com.tse.erp.module.purchase.entity.PurchaseMrr;
import com.tse.erp.module.purchase.entity.PurchaseMrrDtls;
import com.tse.erp.module.purchase.entity.PurchaseMrrSpecDtls;
import com.tse.erp.module.purchase.entity.PurchaseOrder;
import com.tse.erp.module.purchase.repository.PurchaseMrrDtlsRepository;
import com.tse.erp.module.purchase.repository.PurchaseMrrRepository;
import com.tse.erp.module.purchase.repository.PurchaseMrrSpecDtlsRepository;
import com.tse.erp.module.purchase.repository.PurchaseOrderRepository;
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
    private final PurchaseMrrRepository purchaseMrrRepository;
    private final PurchaseMrrDtlsRepository purchaseMrrDtlsRepository;
    private final PurchaseMrrSpecDtlsRepository purchaseMrrSpecDtlsRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;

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

    @Override
    @Transactional
    public List<AssetBookRegisterDto> createAssetBookRegistersFromMrr(Long purchaseMrrId) {
        if (purchaseMrrId == null) {
            throw new BadRequestException("Purchase MRR ID is required.");
        }
        PurchaseMrr mrr = purchaseMrrRepository.findById(purchaseMrrId)
                .orElseThrow(() -> new ResourceNotFoundException("Material Received not found with id: " + purchaseMrrId));

        if (repository.existsByPurchaseMrrId(purchaseMrrId)) {
            throw new DuplicateResourceException("Material Received '" + mrr.getMrNo() + "' is already added to Asset Book Register.");
        }

        List<PurchaseMrrDtls> dtlsList = purchaseMrrDtlsRepository.findByPurchaseMrrIdOrderByIdAsc(purchaseMrrId);
        List<AssetMrrLine> assetLines = new ArrayList<>();
        for (PurchaseMrrDtls dtls : dtlsList) {
            if (dtls == null || (dtls.getStatus() != null && dtls.getStatus() != 1) || dtls.getItemId() == null) {
                continue;
            }
            ItemMaster itemMaster = itemMasterRepository.findById(dtls.getItemId()).orElse(null);
            if (itemMaster != null && Integer.valueOf(1).equals(itemMaster.getIsAssetItem())) {
                assetLines.add(new AssetMrrLine(dtls, itemMaster));
            }
        }

        if (assetLines.isEmpty()) {
            throw new BadRequestException("No asset items found in Material Received '" + mrr.getMrNo() + "'.");
        }

        String poNo = truncateToMax(resolvePoNoForMrr(mrr), 50);
        String challanRef = truncateToMax(mrr.getChallanNo(), 50);
        java.util.Set<String> reservedAssetNos = new java.util.HashSet<>();
        List<AssetBookRegisterDto> createdDtos = new ArrayList<>();

        for (AssetMrrLine line : assetLines) {
            PurchaseMrrDtls dtls = line.dtls();
            ItemMaster itemMaster = line.itemMaster();
            List<PurchaseMrrSpecDtls> specList = purchaseMrrSpecDtlsRepository
                    .findByPurchaseMrrDtlsIdOrderBySlNoAscIdAsc(dtls.getId())
                    .stream()
                    .filter(sp -> sp != null && (sp.getStatus() == null || sp.getStatus() == 1))
                    .toList();

            boolean hasWarranty = specList.stream()
                    .anyMatch(sp -> "Warranty".equalsIgnoreCase(
                            sp.getIsWarGuarApplicable() != null ? sp.getIsWarGuarApplicable().trim() : ""));
            boolean hasGuarantee = specList.stream()
                    .anyMatch(sp -> "Guarantee".equalsIgnoreCase(
                            sp.getIsWarGuarApplicable() != null ? sp.getIsWarGuarApplicable().trim() : ""));

            Long depriMethodId = (itemMaster.getDepriciationMethodId() != null
                    && depriCategoryRepository.existsById(itemMaster.getDepriciationMethodId()))
                    ? itemMaster.getDepriciationMethodId()
                    : null;
            Long majorCategoryId = depriMethodId != null
                    ? depriMethodId
                    : ((itemMaster.getItemCategoryId() != null
                            && depriCategoryRepository.existsById(itemMaster.getItemCategoryId()))
                            ? itemMaster.getItemCategoryId()
                            : null);
            Long assetOwnerId = (itemMaster.getAssetOwnerId() != null
                    && departmentRepository.existsById(itemMaster.getAssetOwnerId()))
                    ? itemMaster.getAssetOwnerId()
                    : null;
            String depriFrequency = (itemMaster.getDepreciationFrequency() != null
                    && !itemMaster.getDepreciationFrequency().isBlank())
                    ? truncateToMax(itemMaster.getDepreciationFrequency(), 50)
                    : "Monthly";

            BigDecimal unitValue = scale(dtls.getPrice());
            BigDecimal zero = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            int unitCount = resolveAssetUnitCount(dtls.getQty());

            for (int i = 0; i < unitCount; i++) {
                String assetNo = generateNextAssetNo(
                        mrr.getBuId(), itemMaster.getId(), itemMaster.getAssetNoPreFix(), reservedAssetNos);
                AssetBookRegister entity = AssetBookRegister.builder()
                        .bgId(mrr.getBgId())
                        .buId(mrr.getBuId())
                        .assetItemId(itemMaster.getId())
                        .assetNo(assetNo)
                        .isSetItem(itemMaster.getIsSetItem() != null ? itemMaster.getIsSetItem() : 0)
                        .assetMajorCategoryId(majorCategoryId)
                        .assetOwnerId(assetOwnerId)
                        .allocationType("Store Based")
                        .allocationRefId(mrr.getItemStoreId())
                        .usageStatus("Idle")
                        .assetCondition("New")
                        .assetStatus("In Stock")
                        .allocationDate(mrr.getMrDate())
                        .purchaseMrrId(mrr.getId())
                        .purchaseOrderId(mrr.getPurchaseOrderId())
                        .purchaseOrderNo(poNo)
                        .supplierId(mrr.getSupplierId())
                        .receivedDate(mrr.getMrDate())
                        .warCoverage(hasWarranty ? "Yes" : "No")
                        .warProviderType(hasWarranty ? "Supplier" : null)
                        .warProviderSupplierId(hasWarranty ? mrr.getSupplierId() : null)
                        .warRefNo(hasWarranty ? challanRef : null)
                        .warStatus("Active")
                        .guarCoverage(hasGuarantee ? "Yes" : "No")
                        .guarProviderType(hasGuarantee ? "Supplier" : null)
                        .guarProviderSupplierId(hasGuarantee ? mrr.getSupplierId() : null)
                        .guarRefNo(hasGuarantee ? challanRef : null)
                        .guarStatus("Active")
                        .assetValue(unitValue)
                        .salvageValue(zero)
                        .depriciationValue(unitValue)
                        .depriciationMethodId(depriMethodId)
                        .depriciationFrequency(depriFrequency)
                        .usefulLife(itemMaster.getUsefulLife())
                        .accumulatedDepriciation(zero)
                        .assetBookValue(unitValue)
                        .assetApprovalStatus("Draft")
                        .build();
                entity.setStatus(1);
                entity.setCreatedDatetime(LocalDateTime.now());
                entity.setCreatedApp(AppConstants.APP_NAME);
                CurrentUser.get().ifPresent(u -> {
                    entity.setCreatedUserId(u.userId());
                    entity.setCreatedEmpId(u.empId());
                });

                AssetBookRegister saved = repository.save(entity);
                copyMrrSpecsToAssetBook(saved, itemMaster.getId(), specList);
                createdDtos.add(toDto(saved));
            }
        }

        return createdDtos;
    }

    private record AssetMrrLine(PurchaseMrrDtls dtls, ItemMaster itemMaster) {}

    private String resolvePoNoForMrr(PurchaseMrr mrr) {
        if (mrr.getPoNo() != null && !mrr.getPoNo().isBlank()) {
            return mrr.getPoNo();
        }
        if (mrr.getPurchaseOrderId() != null && purchaseOrderRepository != null) {
            return purchaseOrderRepository.findById(mrr.getPurchaseOrderId())
                    .map(PurchaseOrder::getPoNo)
                    .orElse(null);
        }
        return null;
    }

    private String truncateToMax(String val, int maxLen) {
        if (val == null) return null;
        String trimmed = val.trim();
        if (trimmed.isEmpty()) return null;
        return trimmed.length() > maxLen ? trimmed.substring(0, maxLen) : trimmed;
    }

    private int resolveAssetUnitCount(BigDecimal qty) {
        if (qty == null || qty.compareTo(BigDecimal.ONE) <= 0) {
            return 1;
        }
        return Math.max(1, qty.setScale(0, RoundingMode.DOWN).intValue());
    }

    private String generateNextAssetNo(
            Long buId, Long assetItemId, String rawPrefix, java.util.Set<String> reserved) {
        String prefix = (rawPrefix != null && !rawPrefix.trim().isEmpty())
                ? rawPrefix.trim().toUpperCase().replaceAll("[^A-Z0-9]", "")
                : "AST";
        if (prefix.isEmpty()) {
            prefix = "AST";
        }
        if (prefix.length() > 40) {
            prefix = prefix.substring(0, 40);
        }
        int maxSeq = 0;
        for (AssetBookRegister existing : repository.findByBuIdOrderByIdDesc(buId)) {
            if (existing.getAssetItemId() != null && !existing.getAssetItemId().equals(assetItemId)) {
                continue;
            }
            String no = existing.getAssetNo();
            if (no != null && no.toUpperCase().startsWith(prefix)) {
                String suffix = no.substring(prefix.length());
                if (suffix.matches("\\d+")) {
                    try {
                        int val = Integer.parseInt(suffix);
                        if (val > maxSeq) maxSeq = val;
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        int seq = maxSeq + 1;
        String candidate = prefix + String.format("%03d", seq);
        while (reserved.contains(candidate.toUpperCase())
                || !repository.findByBuIdAndAssetNoIgnoreCase(buId, candidate).isEmpty()) {
            seq++;
            candidate = prefix + String.format("%03d", seq);
        }
        reserved.add(candidate.toUpperCase());
        return candidate;
    }

    private void copyMrrSpecsToAssetBook(
            AssetBookRegister saved, Long fallbackItemId, List<PurchaseMrrSpecDtls> specList) {
        if (specList == null || specList.isEmpty()) {
            return;
        }
        List<AssetBookItemSpec> entities = new ArrayList<>();
        int seq = 1;
        for (PurchaseMrrSpecDtls sp : specList) {
            if (sp.getItemSpecId() == null) continue;
            String normalizedWarGuar = normalizeWarGuarApplicable(sp.getIsWarGuarApplicable());
            boolean isApplicable = !"None".equals(normalizedWarGuar);
            String warGuarDetails = isApplicable && sp.getWarGuarDetails() != null
                    && !sp.getWarGuarDetails().isBlank()
                    ? sp.getWarGuarDetails().trim()
                    : null;
            Integer warGuarNoOfDays = isApplicable ? sp.getWarGuarNoOfDays() : null;
            String specValue = sp.getItemSpecValue() != null ? sp.getItemSpecValue().trim() : null;

            AssetBookItemSpec entity = AssetBookItemSpec.builder()
                    .bgId(saved.getBgId())
                    .buId(saved.getBuId())
                    .assetBookId(saved.getId())
                    .slNo(sp.getSlNo() != null ? sp.getSlNo() : seq)
                    .assetItemId(sp.getItemId() != null ? sp.getItemId() : fallbackItemId)
                    .itemSpecId(sp.getItemSpecId())
                    .itemSpecValue(specValue)
                    .isRequired(specValue != null && !specValue.isEmpty() ? 1 : 0)
                    .isWarGuarApplicable(normalizedWarGuar)
                    .warGuarDetails(warGuarDetails)
                    .warGuarNoOfDays(warGuarNoOfDays)
                    .build();
            entity.setStatus(1);
            entity.setCreatedDatetime(LocalDateTime.now());
            entity.setCreatedApp(AppConstants.APP_NAME);
            CurrentUser.get().ifPresent(u -> {
                entity.setCreatedUserId(u.userId());
                entity.setCreatedEmpId(u.empId());
            });
            entities.add(entity);
            seq++;
        }
        if (!entities.isEmpty()) {
            assetBookItemSpecRepository.saveAll(entities);
        }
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
                    .isWarGuarApplicable(
                            spec.getIsWarGuarApplicable() == null || spec.getIsWarGuarApplicable().isBlank()
                                    ? "None"
                                    : spec.getIsWarGuarApplicable())
                    .warGuarDetails(spec.getWarGuarDetails())
                    .warGuarNoOfDays(spec.getWarGuarNoOfDays())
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

            String isWarGuarApplicable = normalizeWarGuarApplicable(d.getIsWarGuarApplicable());
            boolean isApplicable = !"None".equals(isWarGuarApplicable);
            String warGuarDetails = isApplicable && d.getWarGuarDetails() != null
                    && !d.getWarGuarDetails().isBlank()
                    ? d.getWarGuarDetails().trim()
                    : null;
            Integer warGuarNoOfDays = isApplicable ? d.getWarGuarNoOfDays() : null;

            AssetBookItemSpec spec = AssetBookItemSpec.builder()
                    .bgId(bgId)
                    .buId(buId)
                    .assetBookId(assetBookId)
                    .slNo(d.getSlNo() != null ? d.getSlNo() : i + 1)
                    .assetItemId(assetItemId)
                    .itemSpecId(itemSpecId)
                    .itemSpecValue(d.getItemSpecValue() != null ? d.getItemSpecValue().trim() : null)
                    .isRequired(d.getIsRequired() != null ? d.getIsRequired() : 1)
                    .isWarGuarApplicable(isWarGuarApplicable)
                    .warGuarDetails(warGuarDetails)
                    .warGuarNoOfDays(warGuarNoOfDays)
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

    private String normalizeWarGuarApplicable(String value) {
        if (value == null) return "None";
        String trimmed = value.trim();
        if ("Warranty".equalsIgnoreCase(trimmed)) return "Warranty";
        if ("Guarantee".equalsIgnoreCase(trimmed)) return "Guarantee";
        if ("None".equalsIgnoreCase(trimmed) || trimmed.isEmpty()) return "None";
        throw new BadRequestException("isWarGuarApplicable must be Warranty, Guarantee, or None");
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
        Long resolvedPurchaseMrrId = d.getPurchaseMrrId();
        Long resolvedPurchaseOrderId = d.getPurchaseOrderId();
        String resolvedPurchaseOrderNo = ValidationUtil.optionalText(d.getPurchaseOrderNo(), "Purchase order no", 50);
        Long resolvedSupplierId = d.getSupplierId();
        LocalDate resolvedReceivedDate = d.getReceivedDate();

        if (resolvedPurchaseMrrId != null && purchaseMrrRepository != null) {
            PurchaseMrr mrr = purchaseMrrRepository.findById(resolvedPurchaseMrrId)
                    .orElseThrow(() -> new ResourceNotFoundException("Material Received not found with id: " + resolvedPurchaseMrrId));
            if (resolvedPurchaseOrderId == null) {
                resolvedPurchaseOrderId = mrr.getPurchaseOrderId();
            }
            if (resolvedPurchaseOrderNo == null && mrr.getPoNo() != null && !mrr.getPoNo().trim().isEmpty()) {
                resolvedPurchaseOrderNo = ValidationUtil.optionalText(mrr.getPoNo(), "Purchase order no", 50);
            }
            if (resolvedSupplierId == null) {
                resolvedSupplierId = mrr.getSupplierId();
            }
            if (resolvedReceivedDate == null) {
                resolvedReceivedDate = mrr.getMrDate();
            }
        }
        if (resolvedPurchaseOrderId != null && purchaseOrderRepository != null) {
            final Long lookupPoId = resolvedPurchaseOrderId;
            PurchaseOrder po = purchaseOrderRepository.findById(lookupPoId)
                    .orElseThrow(() -> new ResourceNotFoundException("Purchase Order not found with id: " + lookupPoId));
            if (resolvedPurchaseOrderNo == null && po.getPoNo() != null && !po.getPoNo().trim().isEmpty()) {
                resolvedPurchaseOrderNo = ValidationUtil.optionalText(po.getPoNo(), "Purchase order no", 50);
            }
        }

        if (resolvedSupplierId != null && !afmSupplierInfoRepository.existsById(resolvedSupplierId)) {
            throw new ResourceNotFoundException("Supplier not found with id: " + resolvedSupplierId);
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

        target.setPurchaseMrrId(resolvedPurchaseMrrId);
        target.setPurchaseOrderId(resolvedPurchaseOrderId);
        target.setPurchaseOrderNo(resolvedPurchaseOrderNo);
        target.setSupplierId(resolvedSupplierId);
        target.setReceivedDate(resolvedReceivedDate);

        target.setWarCoverage(ValidationUtil.optionalText(d.getWarCoverage(), "Warranty coverage", 50));
        target.setWarProviderType(ValidationUtil.optionalText(d.getWarProviderType(), "Warranty provider type", 50));
        target.setWarProviderSupplierId(d.getWarProviderSupplierId());
        target.setWarRefNo(ValidationUtil.optionalText(d.getWarRefNo(), "Warranty ref no", 50));
        target.setWarTerms(ValidationUtil.optionalText(d.getWarTerms(), "Warranty terms", 500));
        target.setWarStatus(ValidationUtil.optionalText(d.getWarStatus(), "Warranty status", 50));

        target.setGuarCoverage(ValidationUtil.optionalText(d.getGuarCoverage(), "Guaranty coverage", 50));
        target.setGuarProviderType(ValidationUtil.optionalText(d.getGuarProviderType(), "Guaranty provider type", 50));
        target.setGuarProviderSupplierId(d.getGuarProviderSupplierId());
        target.setGuarRefNo(ValidationUtil.optionalText(d.getGuarRefNo(), "Guaranty ref no", 50));
        target.setGuarTerms(ValidationUtil.optionalText(d.getGuarTerms(), "Guaranty terms", 500));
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
        String resolvedMrNo = null;
        if (e.getPurchaseMrrId() != null && purchaseMrrRepository != null) {
            resolvedMrNo = purchaseMrrRepository.findById(e.getPurchaseMrrId())
                    .map(PurchaseMrr::getMrNo)
                    .orElse(null);
        }
        String resolvedPoNo = e.getPurchaseOrderNo();
        if ((resolvedPoNo == null || resolvedPoNo.isBlank())
                && e.getPurchaseOrderId() != null
                && purchaseOrderRepository != null) {
            resolvedPoNo = purchaseOrderRepository.findById(e.getPurchaseOrderId())
                    .map(PurchaseOrder::getPoNo)
                    .orElse(null);
        }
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
                .purchaseMrrId(e.getPurchaseMrrId())
                .mrNo(resolvedMrNo)
                .purchaseOrderId(e.getPurchaseOrderId())
                .purchaseOrderNo(resolvedPoNo)
                .supplierId(e.getSupplierId())
                .receivedDate(e.getReceivedDate())
                .warCoverage(e.getWarCoverage())
                .warProviderType(e.getWarProviderType())
                .warProviderSupplierId(e.getWarProviderSupplierId())
                .warRefNo(e.getWarRefNo())
                .warTerms(e.getWarTerms())
                .warStatus(e.getWarStatus())
                .guarCoverage(e.getGuarCoverage())
                .guarProviderType(e.getGuarProviderType())
                .guarProviderSupplierId(e.getGuarProviderSupplierId())
                .guarRefNo(e.getGuarRefNo())
                .guarTerms(e.getGuarTerms())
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
