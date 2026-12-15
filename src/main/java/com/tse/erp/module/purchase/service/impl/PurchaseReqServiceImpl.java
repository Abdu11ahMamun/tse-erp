package com.tse.erp.module.purchase.service.impl;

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
import com.tse.erp.module.hr.entity.Employee;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.item.entity.ItemMaster;
import com.tse.erp.module.item.entity.ItemSpecification;
import com.tse.erp.module.item.entity.ItemStore;
import com.tse.erp.module.item.entity.ItemUom;
import com.tse.erp.module.item.repository.ItemMasterRepository;
import com.tse.erp.module.item.repository.ItemSpecificationRepository;
import com.tse.erp.module.item.repository.ItemStoreRepository;
import com.tse.erp.module.item.repository.ItemUomRepository;
import com.tse.erp.module.purchase.dto.PurchaseReqDtlsDto;
import com.tse.erp.module.purchase.dto.PurchaseReqRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseReqResponseDto;
import com.tse.erp.module.purchase.dto.PurchaseReqSpecDtlsDto;
import com.tse.erp.module.purchase.entity.PurchaseReq;
import com.tse.erp.module.purchase.entity.PurchaseReqDtls;
import com.tse.erp.module.purchase.entity.PurchaseReqSpecDtls;
import com.tse.erp.module.purchase.repository.PurchaseOrderDtlsRepository;
import com.tse.erp.module.purchase.repository.PurchaseReqDtlsRepository;
import com.tse.erp.module.purchase.repository.PurchaseReqRepository;
import com.tse.erp.module.purchase.repository.PurchaseReqSpecDtlsRepository;
import com.tse.erp.module.purchase.service.PurchaseReqService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PurchaseReqServiceImpl implements PurchaseReqService {

    private final PurchaseReqRepository purchaseReqRepository;
    private final PurchaseReqDtlsRepository purchaseReqDtlsRepository;
    private final PurchaseOrderDtlsRepository purchaseOrderDtlsRepository;
    private final PurchaseReqSpecDtlsRepository purchaseReqSpecDtlsRepository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final ItemStoreRepository itemStoreRepository;
    private final ItemMasterRepository itemMasterRepository;
    private final ItemUomRepository itemUomRepository;
    private final ItemSpecificationRepository itemSpecificationRepository;

    @Override
    public List<PurchaseReqResponseDto> getAllPurchaseReqs(
            Long bgId, Long buId, String prNo, Long prBy, Long itemStoreId, Integer status) {
        String cleanPrNo = (prNo != null && !prNo.trim().isEmpty()) ? prNo.trim() : null;
        return purchaseReqRepository
                .searchPurchaseReqs(bgId, buId, cleanPrNo, prBy, itemStoreId, status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public PurchaseReqResponseDto getPurchaseReqById(Long id) {
        return toResponse(findPurchaseReq(id));
    }

    @Override
    public String generateNextPrNo(Long buId) {
        if (buId == null) {
            throw new BadRequestException("Business Unit ID is required to generate next Requisition No");
        }
        long count = purchaseReqRepository.countByBuId(buId);
        long next = count + 1;
        String code = String.format("PR-%05d", next);
        while (purchaseReqRepository.existsByBuIdAndPrNoIgnoreCase(buId, code)) {
            next++;
            code = String.format("PR-%05d", next);
        }
        return code;
    }

    @Override
    @Transactional
    public PurchaseReqResponseDto createPurchaseReq(PurchaseReqRequestDto request) {
        validateParents(request.getBgId(), request.getBuId());

        LocalDate prDate = request.getPrDate();
        if (prDate == null) {
            throw new BadRequestException("Requisition Date is required");
        }

        if (request.getPrNo() == null || request.getPrNo().trim().isEmpty()) {
            throw new BadRequestException("Requisition No is required");
        }
        String prNo = request.getPrNo().trim();
        if (prNo.length() > 50) {
            throw new BadRequestException("Requisition No cannot exceed 50 characters");
        }
        if (purchaseReqRepository.existsByBuIdAndPrNoIgnoreCase(request.getBuId(), prNo)) {
            throw new DuplicateResourceException("Requisition No '" + prNo + "' already exists for this Business Unit");
        }
        if (request.getPrBy() == null) {
            throw new BadRequestException("Requisition By is required");
        }
        if (request.getItemStoreId() == null) {
            throw new BadRequestException("Item Store is required");
        }

        validateReferences(request.getPrBy(), request.getItemStoreId());

        String remarks = (request.getRemarks() != null && !request.getRemarks().trim().isEmpty())
                ? request.getRemarks().trim()
                : null;
        if (remarks != null && remarks.length() > 1000) {
            throw new BadRequestException("Remark cannot exceed 1000 characters");
        }

        StatusUtil.validate(request.getStatus());

        String prApprovalStatus = (request.getPrApprovalStatus() != null && !request.getPrApprovalStatus().trim().isEmpty())
                ? request.getPrApprovalStatus().trim()
                : "Draft";

        PurchaseReq entity = PurchaseReq.builder()
                .bgId(request.getBgId())
                .buId(request.getBuId())
                .prDate(prDate)
                .prNo(prNo)
                .prBy(request.getPrBy())
                .itemStoreId(request.getItemStoreId())
                .remarks(remarks)
                .prApprovalStatus(prApprovalStatus)
                .build();

        entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        entity.setCreatedApp(AppConstants.APP_NAME);

        PurchaseReq saved = purchaseReqRepository.save(entity);
        saveItemsAndSpecs(saved, request.getItems());

        return toResponse(saved);
    }

    @Override
    @Transactional
    public PurchaseReqResponseDto updatePurchaseReq(Long id, PurchaseReqRequestDto request) {
        PurchaseReq existing = findPurchaseReq(id);
        assertNotApproved(existing);
        validateParents(request.getBgId(), request.getBuId());

        LocalDate prDate = request.getPrDate();
        if (prDate == null) {
            throw new BadRequestException("Requisition Date is required");
        }

        if (request.getPrNo() == null || request.getPrNo().trim().isEmpty()) {
            throw new BadRequestException("Requisition No is required");
        }
        String prNo = request.getPrNo().trim();
        if (prNo.length() > 50) {
            throw new BadRequestException("Requisition No cannot exceed 50 characters");
        }
        if (request.getPrBy() == null) {
            throw new BadRequestException("Requisition By is required");
        }
        if (request.getItemStoreId() == null) {
            throw new BadRequestException("Item Store is required");
        }

        Optional<PurchaseReq> duplicate = purchaseReqRepository.findByBuIdAndPrNoIgnoreCase(request.getBuId(), prNo);
        if (duplicate.isPresent() && !duplicate.get().getId().equals(id)) {
            throw new DuplicateResourceException("Requisition No '" + prNo + "' already exists for this Business Unit");
        }

        validateReferences(request.getPrBy(), request.getItemStoreId());

        String remarks = (request.getRemarks() != null && !request.getRemarks().trim().isEmpty())
                ? request.getRemarks().trim()
                : null;
        if (remarks != null && remarks.length() > 1000) {
            throw new BadRequestException("Remark cannot exceed 1000 characters");
        }

        StatusUtil.validate(request.getStatus());

        existing.setBgId(request.getBgId());
        existing.setBuId(request.getBuId());
        existing.setPrDate(prDate);
        existing.setPrNo(prNo);
        existing.setPrBy(request.getPrBy());
        existing.setItemStoreId(request.getItemStoreId());
        existing.setRemarks(remarks);
        if (request.getPrApprovalStatus() != null && !request.getPrApprovalStatus().trim().isEmpty()) {
            existing.setPrApprovalStatus(request.getPrApprovalStatus().trim());
        } else if (existing.getPrApprovalStatus() == null || existing.getPrApprovalStatus().trim().isEmpty()) {
            existing.setPrApprovalStatus("Draft");
        }
        if (request.getStatus() != null) {
            existing.setStatus(request.getStatus());
        }
        existing.setUpdatedApp(AppConstants.APP_NAME);

        PurchaseReq saved = purchaseReqRepository.save(existing);
        if (request.getItems() != null) {
            Map<Long, LocalDate> existingRequiredDates = new HashMap<>();
            for (PurchaseReqDtls d : purchaseReqDtlsRepository.findByPurchaseReqIdOrderByIdAsc(saved.getId())) {
                existingRequiredDates.put(d.getId(), d.getRequiredDate());
            }
            deleteItemsAndSpecs(saved.getId());
            saveItemsAndSpecs(saved, request.getItems(), existingRequiredDates);
        }

        return toResponse(saved);
    }

    @Override
    @Transactional
    public void deletePurchaseReq(Long id) {
        PurchaseReq existing = findPurchaseReq(id);
        assertNotApproved(existing);
        deleteItemsAndSpecs(existing.getId());
        purchaseReqRepository.delete(existing);
    }

    @Override
    @Transactional
    public PurchaseReqResponseDto approvePurchaseReq(Long id) {
        PurchaseReq existing = findPurchaseReq(id);
        if ("Approved".equalsIgnoreCase(existing.getPrApprovalStatus())) {
            throw new BadRequestException("Purchase Requisition is already approved");
        }
        existing.setPrApprovalStatus("Approved");
        existing.setUpdatedApp(AppConstants.APP_NAME);
        PurchaseReq saved = purchaseReqRepository.save(existing);
        return toResponse(saved);
    }

    private void assertNotApproved(PurchaseReq entity) {
        if (entity != null && "Approved".equalsIgnoreCase(entity.getPrApprovalStatus())) {
            throw new BadRequestException("Approved Purchase Requisition cannot be edited, deleted, or status changed");
        }
    }

    @Override
    @Transactional
    public PurchaseReqResponseDto addPurchaseReqItem(Long purchaseReqId, PurchaseReqDtlsDto itemDto) {
        PurchaseReq parent = findPurchaseReq(purchaseReqId);
        assertNotApproved(parent);
        if (itemDto == null || itemDto.getItemId() == null) {
            throw new BadRequestException("Item is required");
        }
        saveItemsAndSpecs(parent, List.of(itemDto));
        return toResponse(parent);
    }

    @Override
    @Transactional
    public PurchaseReqResponseDto updatePurchaseReqItem(Long purchaseReqId, Long dtlsId, PurchaseReqDtlsDto itemDto) {
        PurchaseReq parent = findPurchaseReq(purchaseReqId);
        assertNotApproved(parent);
        PurchaseReqDtls existingDtls = purchaseReqDtlsRepository.findById(dtlsId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase Requisition Item not found with id: " + dtlsId));
        if (!existingDtls.getPurchaseReqId().equals(parent.getId())) {
            throw new BadRequestException("Item does not belong to Purchase Requisition " + purchaseReqId);
        }
        if (itemDto == null || itemDto.getItemId() == null) {
            throw new BadRequestException("Item is required");
        }
        if (!itemMasterRepository.existsById(itemDto.getItemId())) {
            throw new ResourceNotFoundException("Item not found with id: " + itemDto.getItemId());
        }

        String specSummary = itemDto.getItemSpecification() != null && !itemDto.getItemSpecification().trim().isEmpty()
                ? itemDto.getItemSpecification().trim()
                : null;
        if (specSummary != null && specSummary.length() > 1000) {
            specSummary = specSummary.substring(0, 1000);
        }
        String priority = itemDto.getPriority() != null && !itemDto.getPriority().trim().isEmpty()
                ? itemDto.getPriority().trim()
                : null;

        validateItemRequiredDate(itemDto.getRequiredDate(), parent.getPrDate(), null);

        existingDtls.setItemId(itemDto.getItemId());
        existingDtls.setItemSpecification(specSummary);
        existingDtls.setItemUomId(itemDto.getItemUomId());
        existingDtls.setQty(itemDto.getQty());
        existingDtls.setRequiredDate(itemDto.getRequiredDate());
        existingDtls.setPriority(priority);
        if (itemDto.getStatus() != null) {
            existingDtls.setStatus(itemDto.getStatus());
        }
        existingDtls.setUpdatedApp(AppConstants.APP_NAME);
        PurchaseReqDtls savedDtls = purchaseReqDtlsRepository.save(existingDtls);

        purchaseReqSpecDtlsRepository.deleteByPurchaseReqDtlsId(savedDtls.getId());
        List<PurchaseReqSpecDtlsDto> specDtos = itemDto.getSpecDtls();
        if (specDtos != null && !specDtos.isEmpty()) {
            int sl = 1;
            for (PurchaseReqSpecDtlsDto sDto : specDtos) {
                if (sDto == null) continue;
                String specVal = sDto.getItemSpecValue() != null ? sDto.getItemSpecValue().trim() : null;
                if (specVal != null && specVal.isEmpty()) {
                    specVal = null;
                }
                PurchaseReqSpecDtls specEntity = PurchaseReqSpecDtls.builder()
                        .bgId(parent.getBgId())
                        .buId(parent.getBuId())
                        .purchaseReqDtlsId(savedDtls.getId())
                        .slNo(sDto.getSlNo() != null ? sDto.getSlNo() : sl)
                        .itemId(sDto.getItemId() != null ? sDto.getItemId() : itemDto.getItemId())
                        .itemSpecId(sDto.getItemSpecId())
                        .itemSpecValue(specVal)
                        .build();
                specEntity.setStatus(sDto.getStatus() != null ? sDto.getStatus() : 1);
                specEntity.setCreatedApp(AppConstants.APP_NAME);
                purchaseReqSpecDtlsRepository.save(specEntity);
                sl++;
            }
        }

        return toResponse(parent);
    }

    @Override
    @Transactional
    public PurchaseReqResponseDto deletePurchaseReqItem(Long purchaseReqId, Long dtlsId) {
        PurchaseReq parent = findPurchaseReq(purchaseReqId);
        assertNotApproved(parent);
        PurchaseReqDtls existingDtls = purchaseReqDtlsRepository.findById(dtlsId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase Requisition Item not found with id: " + dtlsId));
        if (!existingDtls.getPurchaseReqId().equals(parent.getId())) {
            throw new BadRequestException("Item does not belong to Purchase Requisition " + purchaseReqId);
        }
        purchaseReqSpecDtlsRepository.deleteByPurchaseReqDtlsId(existingDtls.getId());
        purchaseReqDtlsRepository.delete(existingDtls);
        return toResponse(parent);
    }

    private void deleteItemsAndSpecs(Long purchaseReqId) {
        List<PurchaseReqDtls> existingDtls = purchaseReqDtlsRepository.findByPurchaseReqIdOrderByIdAsc(purchaseReqId);
        if (!existingDtls.isEmpty()) {
            List<Long> dtlsIds = existingDtls.stream().map(PurchaseReqDtls::getId).toList();
            purchaseReqSpecDtlsRepository.deleteByPurchaseReqDtlsIdIn(dtlsIds);
            purchaseReqDtlsRepository.deleteByPurchaseReqId(purchaseReqId);
        }
    }

    private void validateItemRequiredDate(LocalDate requiredDate, LocalDate prDate, LocalDate previousRequiredDate) {
        if (requiredDate == null) {
            return;
        }
        if (prDate != null && requiredDate.isBefore(prDate)) {
            throw new BadRequestException("Required Date cannot be earlier than Requisition Date");
        }
        boolean isUnchanged = previousRequiredDate != null && previousRequiredDate.equals(requiredDate);
        if (!isUnchanged && requiredDate.isBefore(LocalDate.now())) {
            throw new BadRequestException("Required Date cannot be earlier than current date");
        }
    }

    private void saveItemsAndSpecs(PurchaseReq parent, List<PurchaseReqDtlsDto> itemDtos) {
        saveItemsAndSpecs(parent, itemDtos, Collections.emptyMap());
    }

    private void saveItemsAndSpecs(
            PurchaseReq parent,
            List<PurchaseReqDtlsDto> itemDtos,
            Map<Long, LocalDate> existingRequiredDates) {
        if (itemDtos == null || itemDtos.isEmpty()) {
            return;
        }
        for (PurchaseReqDtlsDto dto : itemDtos) {
            if (dto == null || dto.getItemId() == null) {
                continue;
            }
            if (!itemMasterRepository.existsById(dto.getItemId())) {
                throw new ResourceNotFoundException("Item not found with id: " + dto.getItemId());
            }

            LocalDate previousRequiredDate = dto.getId() != null ? existingRequiredDates.get(dto.getId()) : null;
            validateItemRequiredDate(dto.getRequiredDate(), parent.getPrDate(), previousRequiredDate);

            String specSummary = dto.getItemSpecification() != null && !dto.getItemSpecification().trim().isEmpty()
                    ? dto.getItemSpecification().trim()
                    : null;
            if (specSummary != null && specSummary.length() > 1000) {
                specSummary = specSummary.substring(0, 1000);
            }

            String priority = dto.getPriority() != null && !dto.getPriority().trim().isEmpty()
                    ? dto.getPriority().trim()
                    : null;

            PurchaseReqDtls dtls = PurchaseReqDtls.builder()
                    .bgId(parent.getBgId())
                    .buId(parent.getBuId())
                    .purchaseReqId(parent.getId())
                    .itemId(dto.getItemId())
                    .itemSpecification(specSummary)
                    .itemUomId(dto.getItemUomId())
                    .qty(dto.getQty())
                    .requiredDate(dto.getRequiredDate())
                    .priority(priority)
                    .build();
            dtls.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
            dtls.setCreatedApp(AppConstants.APP_NAME);

            PurchaseReqDtls savedDtls = purchaseReqDtlsRepository.save(dtls);

            List<PurchaseReqSpecDtlsDto> specDtos = dto.getSpecDtls();
            if (specDtos != null && !specDtos.isEmpty()) {
                int sl = 1;
                for (PurchaseReqSpecDtlsDto sDto : specDtos) {
                    if (sDto == null) continue;
                    String specVal = sDto.getItemSpecValue() != null ? sDto.getItemSpecValue().trim() : null;
                    if (specVal != null && specVal.isEmpty()) {
                        specVal = null;
                    }
                    PurchaseReqSpecDtls specEntity = PurchaseReqSpecDtls.builder()
                            .bgId(parent.getBgId())
                            .buId(parent.getBuId())
                            .purchaseReqDtlsId(savedDtls.getId())
                            .slNo(sDto.getSlNo() != null ? sDto.getSlNo() : sl)
                            .itemId(sDto.getItemId() != null ? sDto.getItemId() : dto.getItemId())
                            .itemSpecId(sDto.getItemSpecId())
                            .itemSpecValue(specVal)
                            .build();
                    specEntity.setStatus(sDto.getStatus() != null ? sDto.getStatus() : 1);
                    specEntity.setCreatedApp(AppConstants.APP_NAME);
                    purchaseReqSpecDtlsRepository.save(specEntity);
                    sl++;
                }
            }
        }
    }

    private PurchaseReq findPurchaseReq(Long id) {
        return purchaseReqRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase Requisition not found with id: " + id));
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
        if (!bu.getBgId().equals(bgId)) {
            throw new BadRequestException("Business Unit " + buId + " does not belong to Business Group " + bgId);
        }
    }

    private void validateReferences(Long prBy, Long itemStoreId) {
        if (prBy != null && !employeeRepository.existsById(prBy)) {
            throw new ResourceNotFoundException("Employee not found with id: " + prBy);
        }
        if (itemStoreId != null && !itemStoreRepository.existsById(itemStoreId)) {
            throw new ResourceNotFoundException("Item Store not found with id: " + itemStoreId);
        }
    }

    private String formatEmployee(Employee e) {
        String code = e.getEmployeeCode() != null ? e.getEmployeeCode().trim() : "";
        String name = e.getEmployeeName() != null ? e.getEmployeeName().trim() : "";
        if (!code.isEmpty() && !name.isEmpty()) {
            return code + ": " + name;
        }
        return !name.isEmpty() ? name : code;
    }

    private String formatStore(ItemStore s) {
        String code = s.getStoreCode() != null ? s.getStoreCode().trim() : "";
        String name = s.getStoreName() != null ? s.getStoreName().trim() : "";
        if (!code.isEmpty() && !name.isEmpty()) {
            return name + " (" + code + ")";
        }
        return !name.isEmpty() ? name : code;
    }

    private String formatItem(ItemMaster item) {
        String name = item.getItemName() != null ? item.getItemName().trim() : "";
        String code = item.getItemCode() != null ? item.getItemCode().trim() : "";
        if (!name.isEmpty() && !code.isEmpty()) {
            return name + " (" + code + ")";
        }
        return !name.isEmpty() ? name : code;
    }

    private List<PurchaseReqDtlsDto> mapItemsToDto(Long purchaseReqId) {
        List<PurchaseReqDtls> dtlsList = purchaseReqDtlsRepository.findByPurchaseReqIdOrderByIdAsc(purchaseReqId);
        List<PurchaseReqDtlsDto> result = new ArrayList<>();
        for (PurchaseReqDtls d : dtlsList) {
            String itemName = d.getItemId() != null
                    ? itemMasterRepository.findById(d.getItemId()).map(this::formatItem).orElse(null)
                    : null;
            String uomName = d.getItemUomId() != null
                    ? itemUomRepository.findById(d.getItemUomId()).map(ItemUom::getUnitName).orElse(null)
                    : null;

            List<PurchaseReqSpecDtls> specs =
                    purchaseReqSpecDtlsRepository.findByPurchaseReqDtlsIdOrderBySlNoAscIdAsc(d.getId());
            List<PurchaseReqSpecDtlsDto> specDtos = specs.stream().map(s -> {
                String specItemName = s.getItemId() != null
                        ? itemMasterRepository.findById(s.getItemId()).map(ItemMaster::getItemName).orElse(null)
                        : null;
                String specName = s.getItemSpecId() != null
                        ? itemSpecificationRepository.findById(s.getItemSpecId()).map(ItemSpecification::getSpecName).orElse(null)
                        : null;
                return PurchaseReqSpecDtlsDto.builder()
                        .id(s.getId())
                        .purchaseReqDtlsId(s.getPurchaseReqDtlsId())
                        .slNo(s.getSlNo())
                        .itemId(s.getItemId())
                        .itemName(specItemName)
                        .itemSpecId(s.getItemSpecId())
                        .itemSpecName(specName)
                        .itemSpecValue(s.getItemSpecValue())
                        .status(s.getStatus())
                        .build();
            }).collect(Collectors.toList());

            BigDecimal reqQty = d.getQty() != null ? d.getQty() : BigDecimal.ZERO;
            BigDecimal orderedQty = purchaseOrderDtlsRepository.sumOrderedQtyByPurchaseReqDtlsId(d.getId());
            if (orderedQty == null) orderedQty = BigDecimal.ZERO;
            BigDecimal remainingQty = reqQty.subtract(orderedQty);
            if (remainingQty.compareTo(BigDecimal.ZERO) < 0) {
                remainingQty = BigDecimal.ZERO;
            }

            result.add(PurchaseReqDtlsDto.builder()
                    .id(d.getId())
                    .purchaseReqId(d.getPurchaseReqId())
                    .itemId(d.getItemId())
                    .itemName(itemName)
                    .itemSpecification(d.getItemSpecification())
                    .itemUomId(d.getItemUomId())
                    .itemUomName(uomName)
                    .qty(d.getQty())
                    .orderedQty(orderedQty)
                    .remainingQty(remainingQty)
                    .requiredDate(d.getRequiredDate())
                    .priority(d.getPriority())
                    .status(d.getStatus())
                    .specDtls(specDtos)
                    .build());
        }
        return result;
    }

    private PurchaseReqResponseDto toResponse(PurchaseReq entity) {
        String groupName = businessGroupRepository.findById(entity.getBgId())
                .map(BusinessGroup::getGroupName)
                .orElse(null);

        String businessUnitName = businessUnitRepository.findById(entity.getBuId())
                .map(BusinessUnit::getBusinessUnit)
                .orElse(null);

        String prByName = entity.getPrBy() != null
                ? employeeRepository.findById(entity.getPrBy()).map(this::formatEmployee).orElse(null)
                : null;

        String itemStoreName = entity.getItemStoreId() != null
                ? itemStoreRepository.findById(entity.getItemStoreId()).map(this::formatStore).orElse(null)
                : null;

        String createdUserName = entity.getCreatedUserId() != null
                ? userRepository.findById(entity.getCreatedUserId()).map(User::getUserName).orElse(null)
                : null;

        String createdEmpName = entity.getCreatedEmpId() != null
                ? employeeRepository.findById(entity.getCreatedEmpId()).map(this::formatEmployee).orElse(null)
                : null;

        String updatedUserName = entity.getUpdatedUserId() != null
                ? userRepository.findById(entity.getUpdatedUserId()).map(User::getUserName).orElse(null)
                : null;

        String updatedEmpName = entity.getUpdatedEmpId() != null
                ? employeeRepository.findById(entity.getUpdatedEmpId()).map(this::formatEmployee).orElse(null)
                : null;

        return PurchaseReqResponseDto.builder()
                .id(entity.getId())
                .bgId(entity.getBgId())
                .groupName(groupName)
                .buId(entity.getBuId())
                .businessUnitName(businessUnitName)
                .prDate(entity.getPrDate())
                .prNo(entity.getPrNo())
                .prBy(entity.getPrBy())
                .prByName(prByName)
                .itemStoreId(entity.getItemStoreId())
                .itemStoreName(itemStoreName)
                .remarks(entity.getRemarks())
                .prApprovalStatus(entity.getPrApprovalStatus() != null ? entity.getPrApprovalStatus() : "Draft")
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
                .items(mapItemsToDto(entity.getId()))
                .build();
    }
}
