package com.tse.erp.module.asset.service.impl;

import com.tse.erp.common.AppConstants;
import com.tse.erp.common.StatusUtil;
import com.tse.erp.common.ValidationUtil;
import com.tse.erp.exception.BadRequestException;
import com.tse.erp.exception.ResourceNotFoundException;
import com.tse.erp.module.admin.entity.BusinessUnit;
import com.tse.erp.module.admin.repository.BusinessGroupRepository;
import com.tse.erp.module.admin.repository.BusinessUnitRepository;
import com.tse.erp.module.asset.dto.AssetMovementDto;
import com.tse.erp.module.asset.entity.AssetAllocationHistory;
import com.tse.erp.module.asset.entity.AssetBookRegister;
import com.tse.erp.module.asset.entity.AssetMovement;
import com.tse.erp.module.asset.repository.AssetAllocationHistoryRepository;
import com.tse.erp.module.asset.repository.AssetBookRegisterRepository;
import com.tse.erp.module.asset.repository.AssetItemRepository;
import com.tse.erp.module.asset.repository.AssetLocationRepository;
import com.tse.erp.module.asset.repository.AssetMovementRepository;
import com.tse.erp.module.asset.service.AssetMovementService;
import com.tse.erp.module.hr.entity.Department;
import com.tse.erp.module.hr.repository.DepartmentRepository;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.item.repository.ItemStoreRepository;
import com.tse.erp.module.item.repository.ItemMasterRepository;
import com.tse.erp.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AssetMovementServiceImpl implements AssetMovementService {

    private final AssetMovementRepository repository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;
    private final AssetBookRegisterRepository assetBookRegisterRepository;
    private final AssetAllocationHistoryRepository assetAllocationHistoryRepository;
    private final ItemMasterRepository itemMasterRepository;
    private final AssetItemRepository assetItemRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final AssetLocationRepository assetLocationRepository;
    private final ItemStoreRepository itemStoreRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AssetMovementDto> getAllAssetMovements(Long buId) {
        List<AssetMovement> list = (buId == null)
                ? repository.findAllByOrderByIdDesc()
                : repository.findByBuIdOrderByIdDesc(buId);
        return list.stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AssetMovementDto getAssetMovementById(Long id) {
        return toDto(findEntity(id));
    }

    @Override
    @Transactional
    public AssetMovementDto createAssetMovement(AssetMovementDto dto) {
        AssetMovement entity = new AssetMovement();
        validateAndApply(entity, dto);
        entity.setId(null);
        entity.setAssetMovementApvStatus("Draft");
        if (entity.getStatus() == null) {
            entity.setStatus(1);
        }
        entity.setCreatedDatetime(LocalDateTime.now());
        entity.setCreatedApp(AppConstants.APP_NAME);
        CurrentUser.get().ifPresent(u -> {
            entity.setCreatedUserId(u.userId());
            entity.setCreatedEmpId(u.empId());
        });
        return toDto(repository.saveAndFlush(entity));
    }

    @Override
    @Transactional
    public AssetMovementDto updateAssetMovement(Long id, AssetMovementDto dto) {
        AssetMovement existing = findEntity(id);
        String currentApvStatus = existing.getAssetMovementApvStatus();
        if ("Approved".equalsIgnoreCase(currentApvStatus)) {
            throw new BadRequestException("Approved Asset Movement cannot be edited.");
        }
        boolean isDraft = currentApvStatus == null
                || currentApvStatus.isBlank()
                || "Draft".equalsIgnoreCase(currentApvStatus.trim());
        validateAndApply(existing, dto);
        if (isDraft) {
            existing.setAssetMovementApvStatus("Draft");
        }
        applyUpdateAudit(existing);
        return toDto(repository.saveAndFlush(existing));
    }

    @Override
    @Transactional
    public AssetMovementDto changeStatus(Long id, Integer status) {
        AssetMovement entity = findEntity(id);
        entity.setStatus(StatusUtil.validate(status));
        applyUpdateAudit(entity);
        return toDto(repository.saveAndFlush(entity));
    }

    @Override
    @Transactional
    public AssetMovementDto approveAssetMovement(Long id) {
        AssetMovement entity = findEntity(id);
        if ("Approved".equalsIgnoreCase(entity.getAssetMovementApvStatus())) {
            throw new BadRequestException("Asset Movement is already approved.");
        }

        entity.setAssetMovementApvStatus("Approved");
        applyUpdateAudit(entity);
        AssetMovement saved = repository.saveAndFlush(entity);

        LocalDate movementDate = saved.getMAllocationDate() != null
                ? saved.getMAllocationDate()
                : LocalDate.now();

        if (saved.getAssetBookId() != null) {
            List<AssetAllocationHistory> existingHistories =
                    assetAllocationHistoryRepository.findByAssetBookIdOrderByFromDateDescIdDesc(saved.getAssetBookId());
            if (!existingHistories.isEmpty()) {
                AssetAllocationHistory lastHistory = existingHistories.get(0);
                lastHistory.setToDate(movementDate);
                lastHistory.setDuration(calculateDuration(lastHistory.getFromDate(), movementDate));
                lastHistory.setStatus(0);
                lastHistory.setUpdatedDatetime(LocalDateTime.now());
                lastHistory.setUpdatedApp(AppConstants.APP_NAME);
                CurrentUser.get().ifPresent(u -> {
                    lastHistory.setUpdatedUserId(u.userId());
                    lastHistory.setUpdatedEmpId(u.empId());
                });
                assetAllocationHistoryRepository.saveAndFlush(lastHistory);
            }
        }

        AssetAllocationHistory newHistory = AssetAllocationHistory.builder()
                .bgId(saved.getBgId())
                .buId(saved.getBuId())
                .assetBookId(saved.getAssetBookId())
                .allocationType(saved.getMAllocationType())
                .allocationRefId(saved.getMAllocationRefId())
                .usagesStatus(saved.getMUsageStatus())
                .assetCondition(saved.getMAssetCondition())
                .fromDate(movementDate)
                .toDate(null)
                .duration(calculateDuration(movementDate, null))
                .assetStatus(saved.getMAssetStatus())
                .build();
        newHistory.setStatus(1);
        newHistory.setCreatedDatetime(LocalDateTime.now());
        newHistory.setCreatedApp(AppConstants.APP_NAME);
        CurrentUser.get().ifPresent(u -> {
            newHistory.setCreatedUserId(u.userId());
            newHistory.setCreatedEmpId(u.empId());
        });
        assetAllocationHistoryRepository.saveAndFlush(newHistory);

        if (saved.getAssetBookId() != null) {
            assetBookRegisterRepository.findById(saved.getAssetBookId()).ifPresent(book -> {
                book.setAllocationType(saved.getMAllocationType());
                book.setAllocationRefId(saved.getMAllocationRefId());
                book.setUsageStatus(saved.getMUsageStatus());
                book.setAssetCondition(saved.getMAssetCondition());
                book.setAssetStatus(saved.getMAssetStatus());
                book.setAllocationDate(movementDate);
                book.setUpdatedDatetime(LocalDateTime.now());
                book.setUpdatedApp(AppConstants.APP_NAME);
                CurrentUser.get().ifPresent(u -> {
                    book.setUpdatedUserId(u.userId());
                    book.setUpdatedEmpId(u.empId());
                });
                assetBookRegisterRepository.saveAndFlush(book);
            });
        }

        return toDto(saved);
    }

    private String calculateDuration(LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null) return null;
        LocalDate endDate = toDate != null ? toDate : LocalDate.now();
        long days = ChronoUnit.DAYS.between(fromDate, endDate);
        if (days < 0) days = 0;
        return days == 1 ? "1 Day" : days + " Days";
    }

    @Override
    @Transactional
    public void deleteAssetMovement(Long id) {
        AssetMovement entity = findEntity(id);
        repository.delete(entity);
    }

    private AssetMovement findEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Asset Movement not found with id: " + id));
    }

    private void applyUpdateAudit(AssetMovement entity) {
        entity.setUpdatedDatetime(LocalDateTime.now());
        entity.setUpdatedApp(AppConstants.APP_NAME);
        CurrentUser.get().ifPresent(u -> {
            entity.setUpdatedUserId(u.userId());
            entity.setUpdatedEmpId(u.empId());
        });
    }

    private void validateAndApply(AssetMovement target, AssetMovementDto d) {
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

        if (d.getAssetBookId() == null) {
            throw new BadRequestException("Asset Name is required");
        }
        if (!assetBookRegisterRepository.existsById(d.getAssetBookId())) {
            throw new ResourceNotFoundException("Asset Book Register not found with id: " + d.getAssetBookId());
        }

        String movementType = ValidationUtil.optionalText(d.getMovementType(), "Movement type", 50);
        if (movementType == null) {
            throw new BadRequestException("Movement type is required");
        }

        validateAllocationRef(d.getPAllocationType(), d.getPAllocationRefId(), "Current");
        validateAllocationRef(d.getMAllocationType(), d.getMAllocationRefId(), "New");

        if (d.getStatus() != null) {
            target.setStatus(StatusUtil.validate(d.getStatus()));
        }

        target.setBgId(bgId);
        target.setBuId(d.getBuId());
        target.setAssetBookId(d.getAssetBookId());
        target.setMovementType(movementType);

        target.setPAllocationType(ValidationUtil.optionalText(d.getPAllocationType(), "Current allocation type", 50));
        target.setPAllocationRefId(d.getPAllocationRefId());
        target.setPUsageStatus(ValidationUtil.optionalText(d.getPUsageStatus(), "Current usage status", 50));
        target.setPAssetCondition(ValidationUtil.optionalText(d.getPAssetCondition(), "Current asset condition", 50));
        target.setPAssetStatus(ValidationUtil.optionalText(d.getPAssetStatus(), "Current asset status", 50));
        target.setPAllocationDate(d.getPAllocationDate());

        target.setMAllocationType(ValidationUtil.optionalText(d.getMAllocationType(), "New allocation type", 50));
        target.setMAllocationRefId(d.getMAllocationRefId());
        target.setMUsageStatus(ValidationUtil.optionalText(d.getMUsageStatus(), "New usage status", 50));
        target.setMAssetCondition(ValidationUtil.optionalText(d.getMAssetCondition(), "New asset condition", 50));
        target.setMAssetStatus(ValidationUtil.optionalText(d.getMAssetStatus(), "New asset status", 50));
        target.setMAllocationDate(d.getMAllocationDate());

        target.setRemarks(d.getRemarks() != null ? d.getRemarks().trim() : null);

        String approvalStatus = ValidationUtil.optionalText(d.getAssetApprovalStatus(), "Asset approval status", 50);
        if (approvalStatus == null) {
            approvalStatus = target.getAssetApprovalStatus() != null && !target.getAssetApprovalStatus().isBlank()
                    ? target.getAssetApprovalStatus()
                    : "Draft";
        }
        target.setAssetApprovalStatus(approvalStatus);

        String movementApvStatus = ValidationUtil.optionalText(d.getAssetMovementApvStatus(), "Asset movement approval status", 50);
        if (movementApvStatus == null) {
            movementApvStatus = target.getAssetMovementApvStatus() != null && !target.getAssetMovementApvStatus().isBlank()
                    ? target.getAssetMovementApvStatus()
                    : "Draft";
        }
        target.setAssetMovementApvStatus(movementApvStatus);
    }

    private void validateAllocationRef(String allocType, Long refId, String prefix) {
        if (refId == null) return;
        String type = allocType != null ? allocType.trim().toLowerCase() : "";
        if (type.contains("store")) {
            if (itemStoreRepository != null && !itemStoreRepository.existsById(refId)) {
                throw new ResourceNotFoundException(prefix + " Allocation Store not found with id: " + refId);
            }
        } else if (type.contains("location")) {
            if (assetLocationRepository != null && !assetLocationRepository.existsById(refId)) {
                throw new ResourceNotFoundException(prefix + " Allocation Location not found with id: " + refId);
            }
        } else if (type.contains("department")) {
            if (!departmentRepository.existsById(refId)) {
                throw new ResourceNotFoundException(prefix + " Allocation Department not found with id: " + refId);
            }
        } else {
            if (!employeeRepository.existsById(refId)) {
                throw new ResourceNotFoundException(prefix + " Allocation Employee not found with id: " + refId);
            }
        }
    }

    private String resolveRefName(String allocType, Long refId) {
        if (refId == null) return "";
        String type = allocType != null ? allocType.trim().toLowerCase() : "";
        if (type.contains("store")) {
            return itemStoreRepository != null
                    ? itemStoreRepository.findById(refId)
                            .map(store -> (store.getStoreCode() != null && !store.getStoreCode().trim().isEmpty())
                                    ? store.getStoreCode().trim() + " - " + store.getStoreName()
                                    : store.getStoreName())
                            .orElse("Store #" + refId)
                    : "Store #" + refId;
        } else if (type.contains("location")) {
            return assetLocationRepository != null
                    ? assetLocationRepository.findById(refId)
                            .map(loc -> (loc.getLocationCode() != null && !loc.getLocationCode().trim().isEmpty())
                                    ? loc.getLocationCode().trim() + " - " + loc.getLocationName()
                                    : loc.getLocationName())
                            .orElse("Loc #" + refId)
                    : "Loc #" + refId;
        } else if (type.contains("department")) {
            return departmentRepository.findById(refId)
                    .map(Department::getDepartmentName)
                    .orElse("Dept #" + refId);
        } else {
            return employeeRepository.findById(refId)
                    .map(emp -> {
                        String code = emp.getEmployeeCode() != null ? emp.getEmployeeCode().trim() : "";
                        String name = emp.getEmployeeName() != null ? emp.getEmployeeName().trim() : "";
                        return code.isEmpty() ? name : code + ": " + name;
                    })
                    .orElse("Emp #" + refId);
        }
    }

    private AssetMovementDto toDto(AssetMovement e) {
        if (e == null) return null;

        String assetNo = "";
        String assetItemName = "";
        if (e.getAssetBookId() != null) {
            AssetBookRegister book = assetBookRegisterRepository.findById(e.getAssetBookId()).orElse(null);
            if (book != null) {
                assetNo = book.getAssetNo() != null ? book.getAssetNo() : "";
                if (book.getAssetItemId() != null) {
                    assetItemName = itemMasterRepository.findById(book.getAssetItemId())
                            .map(com.tse.erp.module.item.entity.ItemMaster::getItemName)
                            .orElseGet(() -> assetItemRepository.findById(book.getAssetItemId())
                                    .map(com.tse.erp.module.asset.entity.AssetItem::getItemName)
                                    .orElse(""));
                }
            }
        }

        return AssetMovementDto.builder()
                .id(e.getId())
                .bgId(e.getBgId())
                .buId(e.getBuId())
                .assetBookId(e.getAssetBookId())
                .assetNo(assetNo)
                .assetItemName(assetItemName)
                .movementType(e.getMovementType())
                .pAllocationType(e.getPAllocationType())
                .pAllocationRefId(e.getPAllocationRefId())
                .pAllocationRefName(resolveRefName(e.getPAllocationType(), e.getPAllocationRefId()))
                .pUsageStatus(e.getPUsageStatus())
                .pAssetCondition(e.getPAssetCondition())
                .pAssetStatus(e.getPAssetStatus())
                .pAllocationDate(e.getPAllocationDate())
                .mAllocationType(e.getMAllocationType())
                .mAllocationRefId(e.getMAllocationRefId())
                .mAllocationRefName(resolveRefName(e.getMAllocationType(), e.getMAllocationRefId()))
                .mUsageStatus(e.getMUsageStatus())
                .mAssetCondition(e.getMAssetCondition())
                .mAssetStatus(e.getMAssetStatus())
                .mAllocationDate(e.getMAllocationDate())
                .remarks(e.getRemarks())
                .assetApprovalStatus(e.getAssetApprovalStatus())
                .assetMovementApvStatus(e.getAssetMovementApvStatus())
                .status(e.getStatus())
                .createdUserId(e.getCreatedUserId())
                .createdEmpId(e.getCreatedEmpId())
                .createdDatetime(e.getCreatedDatetime())
                .updatedUserId(e.getUpdatedUserId())
                .updatedEmpId(e.getUpdatedEmpId())
                .updatedDatetime(e.getUpdatedDatetime())
                .createdApp(e.getCreatedApp())
                .updatedApp(e.getUpdatedApp())
                .build();
    }
}
