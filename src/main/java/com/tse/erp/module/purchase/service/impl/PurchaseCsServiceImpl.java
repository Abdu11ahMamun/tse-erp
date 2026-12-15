package com.tse.erp.module.purchase.service.impl;

import com.tse.erp.common.AppConstants;
import com.tse.erp.common.StatusUtil;
import com.tse.erp.exception.BadRequestException;
import com.tse.erp.exception.DuplicateResourceException;
import com.tse.erp.exception.ResourceNotFoundException;
import com.tse.erp.module.accounting.entity.AfmSupplierInfo;
import com.tse.erp.module.accounting.repository.AfmSupplierInfoRepository;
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
import com.tse.erp.module.purchase.dto.PurchaseCsItemDtlsDto;
import com.tse.erp.module.purchase.dto.PurchaseCsItemSpecDtlsDto;
import com.tse.erp.module.purchase.dto.PurchaseCsItemSuppMapDto;
import com.tse.erp.module.purchase.dto.PurchaseCsRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseCsResponseDto;
import com.tse.erp.module.purchase.entity.PurchaseCs;
import com.tse.erp.module.purchase.entity.PurchaseCsItemDtls;
import com.tse.erp.module.purchase.entity.PurchaseCsItemSpecDtls;
import com.tse.erp.module.purchase.entity.PurchaseCsItemSuppMap;
import com.tse.erp.module.purchase.entity.PurchaseReq;
import com.tse.erp.module.purchase.entity.PurchaseReqDtls;
import com.tse.erp.module.purchase.repository.PurchaseCsItemDtlsRepository;
import com.tse.erp.module.purchase.repository.PurchaseCsItemSpecDtlsRepository;
import com.tse.erp.module.purchase.repository.PurchaseCsItemSuppMapRepository;
import com.tse.erp.module.purchase.repository.PurchaseCsRepository;
import com.tse.erp.module.purchase.repository.PurchaseReqDtlsRepository;
import com.tse.erp.module.purchase.repository.PurchaseReqRepository;
import com.tse.erp.module.purchase.service.PurchaseCsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PurchaseCsServiceImpl implements PurchaseCsService {

    private final PurchaseCsRepository purchaseCsRepository;
    private final PurchaseCsItemDtlsRepository purchaseCsItemDtlsRepository;
    private final PurchaseCsItemSpecDtlsRepository purchaseCsItemSpecDtlsRepository;
    private final PurchaseCsItemSuppMapRepository purchaseCsItemSuppMapRepository;
    private final PurchaseReqRepository purchaseReqRepository;
    private final PurchaseReqDtlsRepository purchaseReqDtlsRepository;
    private final BusinessGroupRepository businessGroupRepository;
    private final BusinessUnitRepository businessUnitRepository;
    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final ItemStoreRepository itemStoreRepository;
    private final ItemMasterRepository itemMasterRepository;
    private final ItemUomRepository itemUomRepository;
    private final ItemSpecificationRepository itemSpecificationRepository;
    private final AfmSupplierInfoRepository afmSupplierInfoRepository;

    @Override
    public List<PurchaseCsResponseDto> getAllPurchaseCs(
            Long bgId,
            Long buId,
            String csNo,
            Long itemStoreId,
            String referenceType,
            Integer status) {
        String cleanCsNo = (csNo != null && !csNo.trim().isEmpty()) ? csNo.trim() : null;
        String cleanRefType = (referenceType != null && !referenceType.trim().isEmpty()) ? referenceType.trim() : null;
        return purchaseCsRepository
                .searchPurchaseCs(bgId, buId, cleanCsNo, itemStoreId, cleanRefType, status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public PurchaseCsResponseDto getPurchaseCsById(Long id) {
        return toResponse(findPurchaseCs(id));
    }

    @Override
    public String generateNextCsNo(Long buId) {
        if (buId == null) {
            throw new BadRequestException("Business Unit ID is required to generate next CS No");
        }
        long count = purchaseCsRepository.countByBuId(buId);
        long next = count + 1;
        String code = String.format("CS-%05d", next);
        while (purchaseCsRepository.existsByBuIdAndCsNoIgnoreCase(buId, code)) {
            next++;
            code = String.format("CS-%05d", next);
        }
        return code;
    }

    @Override
    @Transactional
    public PurchaseCsResponseDto createPurchaseCs(PurchaseCsRequestDto request) {
        validateParents(request.getBgId(), request.getBuId());

        LocalDate csDate = request.getCsDate();
        if (csDate == null) {
            throw new BadRequestException("CS Date is required");
        }

        if (request.getCsNo() == null || request.getCsNo().trim().isEmpty()) {
            throw new BadRequestException("CS No is required");
        }
        String csNo = request.getCsNo().trim();
        if (csNo.length() > 50) {
            throw new BadRequestException("CS No cannot exceed 50 characters");
        }
        if (purchaseCsRepository.existsByBuIdAndCsNoIgnoreCase(request.getBuId(), csNo)) {
            throw new DuplicateResourceException("CS No '" + csNo + "' already exists for this Business Unit");
        }
        if (request.getItemStoreId() == null) {
            throw new BadRequestException("Item Store is required");
        }

        String referenceType = trimOrNull(request.getReferenceType(), 50, "Reference Type");
        if (referenceType == null) {
            throw new BadRequestException("Reference Type is required");
        }
        String purchaseReqId = "Purchase Requisition".equalsIgnoreCase(referenceType)
                ? cleanCommaIds(request.getPurchaseReqId())
                : null;
        if ("Purchase Requisition".equalsIgnoreCase(referenceType) && purchaseReqId == null) {
            throw new BadRequestException("Requisition No is required");
        }

        validateReferences(request.getItemStoreId(), purchaseReqId);
        StatusUtil.validate(request.getStatus());

        String csApprovalStatus = (request.getCsApprovalStatus() != null && !request.getCsApprovalStatus().trim().isEmpty())
                ? request.getCsApprovalStatus().trim()
                : "Draft";
        String currency = trimOrNull(request.getCurrency(), 50, "Currency");
        if (currency == null) {
            currency = "BDT";
        }

        PurchaseCs entity = PurchaseCs.builder()
                .bgId(request.getBgId())
                .buId(request.getBuId())
                .csDate(csDate)
                .csNo(csNo)
                .itemStoreId(request.getItemStoreId())
                .referenceType(referenceType)
                .purchaseReqId(purchaseReqId)
                .purchaseType(trimOrNull(request.getPurchaseType(), 50, "Purchase Type"))
                .modeOfPayment(trimOrNull(request.getModeOfPayment(), 100, "Mode of Payment"))
                .currency(currency)
                .rate(request.getRate())
                .ttlAmountBeforeDiscount(request.getTtlAmountBeforeDiscount())
                .discountPer(request.getDiscountPer())
                .discountAmount(request.getDiscountAmount())
                .vatPer(request.getVatPer())
                .vatAmount(request.getVatAmount())
                .deliveryCharge(request.getDeliveryCharge())
                .othersAmount(request.getOthersAmount())
                .netAmount(request.getNetAmount())
                .remarks(trimOrNull(request.getRemarks(), 1000, "Remarks"))
                .csApprovalStatus(csApprovalStatus)
                .build();

        entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        entity.setCreatedApp(AppConstants.APP_NAME);

        PurchaseCs saved = purchaseCsRepository.save(entity);
        List<PurchaseCsItemDtls> savedItems = new ArrayList<>();
        if (request.getItems() != null && !request.getItems().isEmpty()) {
            savedItems = saveItemsAndSpecs(saved, request.getItems());
            recalculateCsTotals(saved);
        }
        if (request.getSupplierQuotations() != null && !request.getSupplierQuotations().isEmpty()) {
            for (PurchaseCsItemSuppMapDto sq : request.getSupplierQuotations()) {
                if (sq != null && sq.getPurchaseCsItemDtlsId() == null && sq.getItemId() != null) {
                    savedItems.stream()
                            .filter(it -> sq.getItemId().equals(it.getItemId()))
                            .findFirst()
                            .ifPresent(it -> sq.setPurchaseCsItemDtlsId(it.getId()));
                }
            }
            saveSupplierQuotations(saved, request.getSupplierQuotations());
        }
        return toResponse(saved);
    }

    @Override
    @Transactional
    public PurchaseCsResponseDto updatePurchaseCs(Long id, PurchaseCsRequestDto request) {
        PurchaseCs existing = findPurchaseCs(id);
        assertNotApproved(existing);
        validateParents(request.getBgId(), request.getBuId());

        LocalDate csDate = request.getCsDate();
        if (csDate == null) {
            throw new BadRequestException("CS Date is required");
        }

        if (request.getCsNo() == null || request.getCsNo().trim().isEmpty()) {
            throw new BadRequestException("CS No is required");
        }
        String csNo = request.getCsNo().trim();
        if (csNo.length() > 50) {
            throw new BadRequestException("CS No cannot exceed 50 characters");
        }

        Optional<PurchaseCs> byNo = purchaseCsRepository.findByBuIdAndCsNoIgnoreCase(request.getBuId(), csNo);
        if (byNo.isPresent() && !byNo.get().getId().equals(id)) {
            throw new DuplicateResourceException("CS No '" + csNo + "' already exists for this Business Unit");
        }
        if (request.getItemStoreId() == null) {
            throw new BadRequestException("Item Store is required");
        }

        String referenceType = trimOrNull(request.getReferenceType(), 50, "Reference Type");
        if (referenceType == null) {
            throw new BadRequestException("Reference Type is required");
        }
        String purchaseReqId = "Purchase Requisition".equalsIgnoreCase(referenceType)
                ? cleanCommaIds(request.getPurchaseReqId())
                : null;
        if ("Purchase Requisition".equalsIgnoreCase(referenceType) && purchaseReqId == null) {
            throw new BadRequestException("Requisition No is required");
        }
        validateLockedHeaderFields(existing, request.getItemStoreId(), referenceType, purchaseReqId, request.getItems());

        validateReferences(request.getItemStoreId(), purchaseReqId);
        StatusUtil.validate(request.getStatus());

        String currency = trimOrNull(request.getCurrency(), 50, "Currency");
        if (currency == null) {
            currency = existing.getCurrency() != null && !existing.getCurrency().isBlank()
                    ? existing.getCurrency()
                    : "BDT";
        }

        existing.setBgId(request.getBgId());
        existing.setBuId(request.getBuId());
        existing.setCsDate(csDate);
        existing.setCsNo(csNo);
        existing.setItemStoreId(request.getItemStoreId());
        existing.setReferenceType(referenceType);
        existing.setPurchaseReqId(purchaseReqId);
        existing.setPurchaseType(trimOrNull(request.getPurchaseType(), 50, "Purchase Type"));
        existing.setModeOfPayment(trimOrNull(request.getModeOfPayment(), 100, "Mode of Payment"));
        existing.setCurrency(currency);
        existing.setRate(request.getRate());
        existing.setTtlAmountBeforeDiscount(request.getTtlAmountBeforeDiscount());
        existing.setDiscountPer(request.getDiscountPer());
        existing.setDiscountAmount(request.getDiscountAmount());
        existing.setVatPer(request.getVatPer());
        existing.setVatAmount(request.getVatAmount());
        existing.setDeliveryCharge(request.getDeliveryCharge());
        existing.setOthersAmount(request.getOthersAmount());
        existing.setNetAmount(request.getNetAmount());
        existing.setRemarks(trimOrNull(request.getRemarks(), 1000, "Remarks"));
        if (request.getCsApprovalStatus() != null && !request.getCsApprovalStatus().trim().isEmpty()) {
            existing.setCsApprovalStatus(request.getCsApprovalStatus().trim());
        } else if (existing.getCsApprovalStatus() == null || existing.getCsApprovalStatus().trim().isEmpty()) {
            existing.setCsApprovalStatus("Draft");
        }
        existing.setStatus(request.getStatus() != null ? request.getStatus() : existing.getStatus());
        existing.setUpdatedApp(AppConstants.APP_NAME);

        PurchaseCs updated = purchaseCsRepository.save(existing);
        if (request.getItems() != null) {
            syncItemsAndSpecs(updated, request.getItems());
            recalculateCsTotals(updated);
        }
        if (request.getSupplierQuotations() != null) {
            List<PurchaseCsItemDtls> currentDtls = purchaseCsItemDtlsRepository.findByPurchaseCsIdOrderByIdAsc(updated.getId());
            for (PurchaseCsItemSuppMapDto sq : request.getSupplierQuotations()) {
                if (sq != null && sq.getPurchaseCsItemDtlsId() == null && sq.getItemId() != null) {
                    currentDtls.stream()
                            .filter(it -> sq.getItemId().equals(it.getItemId()))
                            .findFirst()
                            .ifPresent(it -> sq.setPurchaseCsItemDtlsId(it.getId()));
                }
            }
            purchaseCsItemSuppMapRepository.deleteByPurchaseCsId(updated.getId());
            purchaseCsItemSuppMapRepository.flush();
            saveSupplierQuotations(updated, request.getSupplierQuotations());
        } else {
            syncExistingQuotationsHeader(updated);
        }
        return toResponse(updated);
    }

    @Override
    @Transactional
    public void deletePurchaseCs(Long id) {
        PurchaseCs existing = findPurchaseCs(id);
        assertNotApproved(existing);
        purchaseCsItemSuppMapRepository.deleteByPurchaseCsId(id);
        deleteItemsAndSpecs(id);
        purchaseCsRepository.delete(existing);
    }

    @Override
    @Transactional
    public PurchaseCsResponseDto approvePurchaseCs(Long id) {
        PurchaseCs existing = findPurchaseCs(id);
        if ("Approved".equalsIgnoreCase(existing.getCsApprovalStatus())) {
            throw new BadRequestException("CS is already approved");
        }
        existing.setCsApprovalStatus("Approved");
        existing.setUpdatedApp(AppConstants.APP_NAME);
        PurchaseCs saved = purchaseCsRepository.save(existing);
        return toResponse(saved);
    }

    private void assertNotApproved(PurchaseCs entity) {
        if (entity != null && "Approved".equalsIgnoreCase(entity.getCsApprovalStatus())) {
            throw new BadRequestException("Approved CS cannot be edited, deleted, or status changed");
        }
    }

    @Override
    @Transactional
    public PurchaseCsResponseDto addPurchaseCsItem(Long purchaseCsId, PurchaseCsItemDtlsDto itemDto) {
        PurchaseCs parent = findPurchaseCs(purchaseCsId);
        assertNotApproved(parent);
        if (itemDto == null || itemDto.getItemId() == null) {
            throw new BadRequestException("Item is required");
        }
        if (itemDto.getQty() == null || itemDto.getQty().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Qty must be greater than 0");
        }
        saveSingleItemAndSpecs(parent, itemDto);
        recalculateCsTotals(parent);
        return toResponse(parent);
    }

    @Override
    @Transactional
    public PurchaseCsResponseDto updatePurchaseCsItem(Long purchaseCsId, Long dtlsId, PurchaseCsItemDtlsDto itemDto) {
        PurchaseCs parent = findPurchaseCs(purchaseCsId);
        assertNotApproved(parent);
        PurchaseCsItemDtls existing = purchaseCsItemDtlsRepository.findById(dtlsId)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseCsItemDtls not found with id: " + dtlsId));
        if (!existing.getPurchaseCsId().equals(purchaseCsId)) {
            throw new BadRequestException("Item does not belong to this CS");
        }
        if (itemDto == null || itemDto.getItemId() == null) {
            throw new BadRequestException("Item is required");
        }
        if (itemDto.getQty() == null || itemDto.getQty().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Qty must be greater than 0");
        }

        BigDecimal qty = itemDto.getQty();
        BigDecimal price = itemDto.getPrice() != null ? itemDto.getPrice() : BigDecimal.ZERO;
        BigDecimal totalPrice = itemDto.getTotalPrice() != null
                ? itemDto.getTotalPrice()
                : qty.multiply(price).setScale(2, RoundingMode.HALF_UP);

        if (itemDto.getPurchaseReqDtlsId() != null) {
            PurchaseReqDtls prDtls = purchaseReqDtlsRepository.findById(itemDto.getPurchaseReqDtlsId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "PurchaseReqDtls not found with id: " + itemDto.getPurchaseReqDtlsId()));
            BigDecimal reqQty = prDtls.getQty() != null ? prDtls.getQty() : BigDecimal.ZERO;
            BigDecimal alreadyUsed = purchaseCsItemDtlsRepository
                    .sumCsQtyByPurchaseReqDtlsIdExcluding(prDtls.getId(), existing.getId());
            if (alreadyUsed == null) alreadyUsed = BigDecimal.ZERO;
            BigDecimal remaining = reqQty.subtract(alreadyUsed);
            if (qty.compareTo(remaining) > 0) {
                throw new BadRequestException("Qty (" + qty.stripTrailingZeros().toPlainString()
                        + ") exceeds remaining requisition qty (" + remaining.max(BigDecimal.ZERO).stripTrailingZeros().toPlainString() + ")");
            }
        }

        existing.setPurchaseReqDtlsId(itemDto.getPurchaseReqDtlsId());
        existing.setItemId(itemDto.getItemId());
        existing.setItemSpecification(trimOrNull(itemDto.getItemSpecification(), 1000, "Item Specification"));
        existing.setItemUomId(itemDto.getItemUomId());
        existing.setQty(qty);
        existing.setPrice(price);
        existing.setTotalPrice(totalPrice);
        if (itemDto.getStatus() != null) {
            existing.setStatus(itemDto.getStatus());
        }
        existing.setUpdatedApp(AppConstants.APP_NAME);
        purchaseCsItemDtlsRepository.save(existing);

        purchaseCsItemSpecDtlsRepository.deleteByPurchaseCsItemDtlsId(existing.getId());
        saveSpecsForDtls(parent, existing, itemDto.getSpecDtls());

        recalculateCsTotals(parent);
        return toResponse(parent);
    }

    @Override
    @Transactional
    public PurchaseCsResponseDto deletePurchaseCsItem(Long purchaseCsId, Long dtlsId) {
        PurchaseCs parent = findPurchaseCs(purchaseCsId);
        assertNotApproved(parent);
        PurchaseCsItemDtls existing = purchaseCsItemDtlsRepository.findById(dtlsId)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseCsItemDtls not found with id: " + dtlsId));
        if (!existing.getPurchaseCsId().equals(purchaseCsId)) {
            throw new BadRequestException("Item does not belong to this CS");
        }
        purchaseCsItemSuppMapRepository.deleteByPurchaseCsItemDtlsId(dtlsId);
        purchaseCsItemSpecDtlsRepository.deleteByPurchaseCsItemDtlsId(dtlsId);
        purchaseCsItemDtlsRepository.delete(existing);

        recalculateCsTotals(parent);
        return toResponse(parent);
    }

    @Override
    @Transactional
    public PurchaseCsResponseDto addSupplierQuotation(Long purchaseCsId, PurchaseCsItemSuppMapDto dto) {
        PurchaseCs parent = findPurchaseCs(purchaseCsId);
        assertNotApproved(parent);
        saveSingleSupplierQuotation(parent, dto, null);
        return toResponse(parent);
    }

    @Override
    @Transactional
    public PurchaseCsResponseDto updateSupplierQuotation(
            Long purchaseCsId, Long mapId, PurchaseCsItemSuppMapDto dto) {
        PurchaseCs parent = findPurchaseCs(purchaseCsId);
        assertNotApproved(parent);
        PurchaseCsItemSuppMap existing = purchaseCsItemSuppMapRepository.findById(mapId)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseCsItemSuppMap not found with id: " + mapId));
        if (!existing.getPurchaseCsId().equals(purchaseCsId)) {
            throw new BadRequestException("Supplier quotation does not belong to this CS");
        }
        saveSingleSupplierQuotation(parent, dto, existing);
        return toResponse(parent);
    }

    @Override
    @Transactional
    public PurchaseCsResponseDto deleteSupplierQuotation(Long purchaseCsId, Long mapId) {
        PurchaseCs parent = findPurchaseCs(purchaseCsId);
        assertNotApproved(parent);
        PurchaseCsItemSuppMap existing = purchaseCsItemSuppMapRepository.findById(mapId)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseCsItemSuppMap not found with id: " + mapId));
        if (!existing.getPurchaseCsId().equals(purchaseCsId)) {
            throw new BadRequestException("Supplier quotation does not belong to this CS");
        }
        purchaseCsItemSuppMapRepository.delete(existing);
        return toResponse(parent);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PurchaseCsItemSuppMapDto> getSupplierQuotationsByItem(Long purchaseCsId, Long dtlsId) {
        findPurchaseCs(purchaseCsId);
        PurchaseCsItemDtls dtls = purchaseCsItemDtlsRepository.findById(dtlsId)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseCsItemDtls not found with id: " + dtlsId));
        if (!dtls.getPurchaseCsId().equals(purchaseCsId)) {
            throw new BadRequestException("Item does not belong to this CS");
        }
        return purchaseCsItemSuppMapRepository
                .findByPurchaseCsIdAndPurchaseCsItemDtlsIdOrderByIdAsc(purchaseCsId, dtlsId)
                .stream()
                .map(this::toSupplierQuotationDto)
                .toList();
    }

    @Override
    @Transactional
    public PurchaseCsResponseDto saveSupplierQuotationsForItem(
            Long purchaseCsId, Long dtlsId, List<PurchaseCsItemSuppMapDto> quotations) {
        PurchaseCs parent = findPurchaseCs(purchaseCsId);
        assertNotApproved(parent);
        PurchaseCsItemDtls dtls = purchaseCsItemDtlsRepository.findById(dtlsId)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseCsItemDtls not found with id: " + dtlsId));
        if (!dtls.getPurchaseCsId().equals(purchaseCsId)) {
            throw new BadRequestException("Item does not belong to this CS");
        }

        List<PurchaseCsItemSuppMapDto> incoming = quotations != null ? quotations : List.of();
        java.util.Set<Long> seenSuppliers = new java.util.HashSet<>();
        java.util.Set<Long> keepIds = new java.util.HashSet<>();
        for (PurchaseCsItemSuppMapDto dto : incoming) {
            if (dto == null) continue;
            if (dto.getSupplierId() == null) {
                throw new BadRequestException("Supplier is required for every supplier quotation");
            }
            if (!seenSuppliers.add(dto.getSupplierId())) {
                throw new DuplicateResourceException("Duplicate supplier selected for this item");
            }
            if (dto.getId() != null) {
                keepIds.add(dto.getId());
            }
        }

        List<PurchaseCsItemSuppMap> existingRows = purchaseCsItemSuppMapRepository
                .findByPurchaseCsIdAndPurchaseCsItemDtlsIdOrderByIdAsc(purchaseCsId, dtlsId);
        java.util.Map<Long, PurchaseCsItemSuppMap> existingById = new java.util.HashMap<>();
        for (PurchaseCsItemSuppMap row : existingRows) {
            if (keepIds.contains(row.getId())) {
                existingById.put(row.getId(), row);
            } else {
                purchaseCsItemSuppMapRepository.delete(row);
            }
        }
        purchaseCsItemSuppMapRepository.flush();

        for (PurchaseCsItemSuppMapDto dto : incoming) {
            if (dto == null) continue;
            dto.setPurchaseCsItemDtlsId(dtls.getId());
            dto.setItemId(dtls.getItemId());
            PurchaseCsItemSuppMap target = dto.getId() != null ? existingById.get(dto.getId()) : null;
            saveSingleSupplierQuotation(parent, dto, target);
        }
        return toResponse(parent);
    }

    private void syncExistingQuotationsHeader(PurchaseCs parent) {
        List<PurchaseCsItemSuppMap> list = purchaseCsItemSuppMapRepository.findByPurchaseCsIdOrderByIdAsc(parent.getId());
        for (PurchaseCsItemSuppMap q : list) {
            q.setCsDate(parent.getCsDate());
            q.setCsNo(parent.getCsNo());
            q.setReferenceType(parent.getReferenceType());
            q.setPurchaseReqId(parent.getPurchaseReqId());
            q.setUpdatedApp(AppConstants.APP_NAME);
            purchaseCsItemSuppMapRepository.save(q);
        }
    }

    private void saveSupplierQuotations(PurchaseCs parent, List<PurchaseCsItemSuppMapDto> list) {
        if (list == null || list.isEmpty()) return;
        for (PurchaseCsItemSuppMapDto dto : list) {
            if (dto == null || dto.getItemId() == null) continue;
            saveSingleSupplierQuotation(parent, dto, null);
        }
    }

    private void saveSingleSupplierQuotation(
            PurchaseCs parent, PurchaseCsItemSuppMapDto dto, PurchaseCsItemSuppMap target) {
        if (dto == null) {
            throw new BadRequestException("Supplier quotation payload is required");
        }
        if (dto.getItemId() == null) {
            throw new BadRequestException("Item is required for supplier quotation");
        }
        if (!itemMasterRepository.existsById(dto.getItemId())) {
            throw new ResourceNotFoundException("Item not found with id: " + dto.getItemId());
        }
        if (dto.getSupplierId() == null) {
            throw new BadRequestException("Supplier is required for supplier quotation");
        }
        if (!afmSupplierInfoRepository.existsById(dto.getSupplierId())) {
            throw new ResourceNotFoundException("Supplier not found with id: " + dto.getSupplierId());
        }

        Optional<PurchaseCsItemSuppMap> dup = dto.getPurchaseCsItemDtlsId() != null
                ? purchaseCsItemSuppMapRepository.findByPurchaseCsIdAndPurchaseCsItemDtlsIdAndSupplierId(
                        parent.getId(), dto.getPurchaseCsItemDtlsId(), dto.getSupplierId())
                : purchaseCsItemSuppMapRepository.findByPurchaseCsIdAndItemIdAndSupplierId(
                        parent.getId(), dto.getItemId(), dto.getSupplierId());
        if (dup.isPresent() && (target == null || !dup.get().getId().equals(target.getId()))) {
            throw new DuplicateResourceException("This supplier quotation is already added for the selected item in this CS");
        }

        BigDecimal itemQty = null;
        if (dto.getPurchaseCsItemDtlsId() != null) {
            itemQty = purchaseCsItemDtlsRepository.findById(dto.getPurchaseCsItemDtlsId())
                    .map(PurchaseCsItemDtls::getQty)
                    .orElse(null);
        }

        BigDecimal unitPrice = dto.getUnitPrice() != null
                ? dto.getUnitPrice().setScale(4, RoundingMode.HALF_UP)
                : null;

        BigDecimal ttlBeforeDisc;
        if (unitPrice != null && itemQty != null && itemQty.compareTo(BigDecimal.ZERO) > 0) {
            ttlBeforeDisc = unitPrice.multiply(itemQty).setScale(2, RoundingMode.HALF_UP);
        } else if (dto.getTtlAmountBeforeDiscount() != null) {
            ttlBeforeDisc = dto.getTtlAmountBeforeDiscount().setScale(2, RoundingMode.HALF_UP);
        } else {
            ttlBeforeDisc = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal discPer = dto.getDiscountPer();
        BigDecimal discAmt = discPer != null
                ? ttlBeforeDisc.multiply(discPer).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : (dto.getDiscountAmount() != null ? dto.getDiscountAmount().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        BigDecimal afterDisc = ttlBeforeDisc.subtract(discAmt);
        BigDecimal vatPer = dto.getVatPer();
        BigDecimal vatAmt = vatPer != null
                ? afterDisc.multiply(vatPer).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : (dto.getVatAmount() != null ? dto.getVatAmount().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        BigDecimal delivery = dto.getDeliveryCharge() != null ? dto.getDeliveryCharge().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal others = dto.getOthersAmount() != null ? dto.getOthersAmount().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal netAmount = dto.getNetAmount() != null
                ? dto.getNetAmount().setScale(2, RoundingMode.HALF_UP)
                : afterDisc.add(vatAmt).add(delivery).add(others).setScale(2, RoundingMode.HALF_UP);

        String currency = trimOrNull(dto.getCurrency(), 50, "Currency");
        if (currency == null) currency = "BDT";

        PurchaseCsItemSuppMap entity = target != null ? target : new PurchaseCsItemSuppMap();
        entity.setBgId(parent.getBgId());
        entity.setBuId(parent.getBuId());
        entity.setCsDate(parent.getCsDate());
        entity.setCsNo(parent.getCsNo());
        entity.setPurchaseCsId(parent.getId());
        entity.setPurchaseCsItemDtlsId(dto.getPurchaseCsItemDtlsId());
        entity.setReferenceType(parent.getReferenceType());
        entity.setPurchaseReqId(
                dto.getPurchaseReqId() != null && !dto.getPurchaseReqId().isBlank()
                        ? cleanCommaIds(dto.getPurchaseReqId())
                        : parent.getPurchaseReqId());
        entity.setItemId(dto.getItemId());
        entity.setSupplierId(dto.getSupplierId());
        entity.setPurchaseType(trimOrNull(dto.getPurchaseType(), 50, "Purchase Type"));
        entity.setModeOfPayment(trimOrNull(dto.getModeOfPayment(), 100, "Mode of Payment"));
        entity.setCurrency(currency);
        entity.setRate(dto.getRate());
        entity.setUnitPrice(unitPrice);
        entity.setTtlAmountBeforeDiscount(ttlBeforeDisc);
        entity.setDiscountPer(discPer);
        entity.setDiscountAmount(discAmt);
        entity.setVatPer(vatPer);
        entity.setVatAmount(vatAmt);
        entity.setDeliveryCharge(delivery);
        entity.setOthersAmount(others);
        entity.setNetAmount(netAmount);
        entity.setRemarks(trimOrNull(dto.getRemarks(), 1000, "Remarks"));
        entity.setStatus(dto.getStatus() != null ? dto.getStatus() : (target != null ? target.getStatus() : 1));
        if (target == null) {
            entity.setCreatedApp(AppConstants.APP_NAME);
        } else {
            entity.setUpdatedApp(AppConstants.APP_NAME);
        }
        purchaseCsItemSuppMapRepository.save(entity);
    }

    private List<PurchaseCsItemSuppMapDto> mapSupplierQuotationsToDto(Long purchaseCsId) {
        return purchaseCsItemSuppMapRepository.findByPurchaseCsIdOrderByIdAsc(purchaseCsId)
                .stream()
                .map(this::toSupplierQuotationDto)
                .toList();
    }

    private PurchaseCsItemSuppMapDto toSupplierQuotationDto(PurchaseCsItemSuppMap q) {
        String itemName = q.getItemId() != null
                ? itemMasterRepository.findById(q.getItemId()).map(this::formatItem).orElse(null)
                : null;
        Optional<AfmSupplierInfo> supOpt = q.getSupplierId() != null
                ? afmSupplierInfoRepository.findById(q.getSupplierId())
                : Optional.empty();
        String supplierName = supOpt.map(AfmSupplierInfo::getSupplierName).orElse(null);
        String supplierAddress = supOpt.map(AfmSupplierInfo::getAddress).orElse(null);
        String prNo = resolvePurchaseReqNos(q.getPurchaseReqId());
        return PurchaseCsItemSuppMapDto.builder()
                .id(q.getId())
                .bgId(q.getBgId())
                .buId(q.getBuId())
                .csDate(q.getCsDate())
                .csNo(q.getCsNo())
                .purchaseCsId(q.getPurchaseCsId())
                .purchaseCsItemDtlsId(q.getPurchaseCsItemDtlsId())
                .referenceType(q.getReferenceType())
                .purchaseReqId(q.getPurchaseReqId())
                .purchaseReqNo(prNo)
                .itemId(q.getItemId())
                .itemName(itemName)
                .supplierId(q.getSupplierId())
                .supplierName(supplierName)
                .supplierAddress(supplierAddress)
                .purchaseType(q.getPurchaseType())
                .modeOfPayment(q.getModeOfPayment())
                .currency(q.getCurrency())
                .rate(q.getRate())
                .unitPrice(q.getUnitPrice())
                .ttlAmountBeforeDiscount(q.getTtlAmountBeforeDiscount())
                .discountPer(q.getDiscountPer())
                .discountAmount(q.getDiscountAmount())
                .vatPer(q.getVatPer())
                .vatAmount(q.getVatAmount())
                .deliveryCharge(q.getDeliveryCharge())
                .othersAmount(q.getOthersAmount())
                .netAmount(q.getNetAmount())
                .remarks(q.getRemarks())
                .status(q.getStatus())
                .build();
    }

    private void syncItemsAndSpecs(PurchaseCs parent, List<PurchaseCsItemDtlsDto> items) {
        List<PurchaseCsItemDtls> existingList =
                purchaseCsItemDtlsRepository.findByPurchaseCsIdOrderByIdAsc(parent.getId());
        java.util.Map<Long, PurchaseCsItemDtls> existingById = new java.util.HashMap<>();
        for (PurchaseCsItemDtls d : existingList) {
            existingById.put(d.getId(), d);
        }
        java.util.Set<Long> keptIds = new java.util.HashSet<>();

        if (items != null) {
            for (PurchaseCsItemDtlsDto dto : items) {
                if (dto == null || dto.getItemId() == null) continue;
                if (dto.getId() != null && existingById.containsKey(dto.getId())) {
                    keptIds.add(dto.getId());
                    PurchaseCsItemDtls target = existingById.get(dto.getId());
                    updateExistingItemInPlace(parent, target, dto);
                } else {
                    saveSingleItemAndSpecs(parent, dto);
                }
            }
        }

        for (PurchaseCsItemDtls old : existingList) {
            if (!keptIds.contains(old.getId())) {
                purchaseCsItemSuppMapRepository.deleteByPurchaseCsItemDtlsId(old.getId());
                purchaseCsItemSpecDtlsRepository.deleteByPurchaseCsItemDtlsId(old.getId());
                purchaseCsItemDtlsRepository.delete(old);
            }
        }
    }

    private void updateExistingItemInPlace(
            PurchaseCs parent, PurchaseCsItemDtls existing, PurchaseCsItemDtlsDto itemDto) {
        if (itemDto.getQty() == null || itemDto.getQty().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Qty must be greater than 0");
        }
        BigDecimal qty = itemDto.getQty();
        BigDecimal price = itemDto.getPrice() != null ? itemDto.getPrice() : BigDecimal.ZERO;
        BigDecimal totalPrice = itemDto.getTotalPrice() != null
                ? itemDto.getTotalPrice()
                : qty.multiply(price).setScale(2, RoundingMode.HALF_UP);

        if (itemDto.getPurchaseReqDtlsId() != null) {
            PurchaseReqDtls prDtls = purchaseReqDtlsRepository.findById(itemDto.getPurchaseReqDtlsId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "PurchaseReqDtls not found with id: " + itemDto.getPurchaseReqDtlsId()));
            BigDecimal reqQty = prDtls.getQty() != null ? prDtls.getQty() : BigDecimal.ZERO;
            BigDecimal alreadyUsed = purchaseCsItemDtlsRepository
                    .sumCsQtyByPurchaseReqDtlsIdExcluding(prDtls.getId(), existing.getId());
            if (alreadyUsed == null) alreadyUsed = BigDecimal.ZERO;
            BigDecimal remaining = reqQty.subtract(alreadyUsed);
            if (qty.compareTo(remaining) > 0) {
                throw new BadRequestException("Qty (" + qty.stripTrailingZeros().toPlainString()
                        + ") exceeds remaining requisition qty ("
                        + remaining.max(BigDecimal.ZERO).stripTrailingZeros().toPlainString() + ")");
            }
        }

        existing.setPurchaseReqDtlsId(itemDto.getPurchaseReqDtlsId());
        existing.setItemId(itemDto.getItemId());
        existing.setItemSpecification(trimOrNull(itemDto.getItemSpecification(), 1000, "Item Specification"));
        existing.setItemUomId(itemDto.getItemUomId());
        existing.setQty(qty);
        existing.setPrice(price);
        existing.setTotalPrice(totalPrice);
        if (itemDto.getStatus() != null) {
            existing.setStatus(itemDto.getStatus());
        }
        existing.setUpdatedApp(AppConstants.APP_NAME);
        purchaseCsItemDtlsRepository.save(existing);

        purchaseCsItemSpecDtlsRepository.deleteByPurchaseCsItemDtlsId(existing.getId());
        purchaseCsItemSpecDtlsRepository.flush();
        saveSpecsForDtls(parent, existing, itemDto.getSpecDtls());
    }

    private void deleteItemsAndSpecs(Long purchaseCsId) {
        List<PurchaseCsItemDtls> existingDtls = purchaseCsItemDtlsRepository.findByPurchaseCsIdOrderByIdAsc(purchaseCsId);
        for (PurchaseCsItemDtls d : existingDtls) {
            purchaseCsItemSpecDtlsRepository.deleteByPurchaseCsItemDtlsId(d.getId());
        }
        purchaseCsItemDtlsRepository.deleteByPurchaseCsId(purchaseCsId);
    }

    private List<PurchaseCsItemDtls> saveItemsAndSpecs(PurchaseCs parent, List<PurchaseCsItemDtlsDto> items) {
        List<PurchaseCsItemDtls> savedList = new ArrayList<>();
        if (items == null || items.isEmpty()) {
            return savedList;
        }
        for (PurchaseCsItemDtlsDto dto : items) {
            if (dto == null || dto.getItemId() == null) {
                continue;
            }
            savedList.add(saveSingleItemAndSpecs(parent, dto));
        }
        return savedList;
    }

    private PurchaseCsItemDtls saveSingleItemAndSpecs(PurchaseCs parent, PurchaseCsItemDtlsDto dto) {
        BigDecimal qty = dto.getQty() != null ? dto.getQty() : BigDecimal.ZERO;
        BigDecimal price = dto.getPrice() != null ? dto.getPrice() : BigDecimal.ZERO;
        BigDecimal totalPrice = dto.getTotalPrice() != null
                ? dto.getTotalPrice()
                : qty.multiply(price).setScale(2, RoundingMode.HALF_UP);

        if (dto.getPurchaseReqDtlsId() != null) {
            PurchaseReqDtls prDtls = purchaseReqDtlsRepository.findById(dto.getPurchaseReqDtlsId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "PurchaseReqDtls not found with id: " + dto.getPurchaseReqDtlsId()));
            BigDecimal reqQty = prDtls.getQty() != null ? prDtls.getQty() : BigDecimal.ZERO;
            BigDecimal alreadyUsed = purchaseCsItemDtlsRepository.sumCsQtyByPurchaseReqDtlsId(prDtls.getId());
            if (alreadyUsed == null) alreadyUsed = BigDecimal.ZERO;
            BigDecimal remaining = reqQty.subtract(alreadyUsed);
            if (qty.compareTo(remaining) > 0) {
                throw new BadRequestException("Qty (" + qty.stripTrailingZeros().toPlainString()
                        + ") exceeds remaining requisition qty (" + remaining.max(BigDecimal.ZERO).stripTrailingZeros().toPlainString() + ")");
            }
        }

        PurchaseCsItemDtls dtls = PurchaseCsItemDtls.builder()
                .bgId(parent.getBgId())
                .buId(parent.getBuId())
                .purchaseCsId(parent.getId())
                .purchaseReqDtlsId(dto.getPurchaseReqDtlsId())
                .itemId(dto.getItemId())
                .itemSpecification(trimOrNull(dto.getItemSpecification(), 1000, "Item Specification"))
                .itemUomId(dto.getItemUomId())
                .qty(qty)
                .price(price)
                .totalPrice(totalPrice)
                .build();
        dtls.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        dtls.setCreatedApp(AppConstants.APP_NAME);
        PurchaseCsItemDtls savedDtls = purchaseCsItemDtlsRepository.save(dtls);

        saveSpecsForDtls(parent, savedDtls, dto.getSpecDtls());
        return savedDtls;
    }

    private void saveSpecsForDtls(PurchaseCs parent, PurchaseCsItemDtls dtls, List<PurchaseCsItemSpecDtlsDto> specs) {
        if (specs == null || specs.isEmpty()) {
            return;
        }
        int sl = 1;
        for (PurchaseCsItemSpecDtlsDto sDto : specs) {
            if (sDto == null || sDto.getItemSpecId() == null) {
                continue;
            }
            String val = sDto.getItemSpecValue() != null ? sDto.getItemSpecValue().trim() : null;
            if (val != null && val.length() > 500) {
                val = val.substring(0, 500);
            }
            String isWarGuarApplicable = normalizeWarGuarApplicable(sDto.getIsWarGuarApplicable());
            boolean isApplicable = !"None".equals(isWarGuarApplicable);
            String warGuarDetails = isApplicable && sDto.getWarGuarDetails() != null
                    && !sDto.getWarGuarDetails().isBlank()
                    ? sDto.getWarGuarDetails().trim()
                    : null;
            Integer warGuarNoOfDays = isApplicable ? sDto.getWarGuarNoOfDays() : null;
            PurchaseCsItemSpecDtls spec = PurchaseCsItemSpecDtls.builder()
                    .bgId(parent.getBgId())
                    .buId(parent.getBuId())
                    .purchaseCsItemDtlsId(dtls.getId())
                    .slNo(sDto.getSlNo() != null ? sDto.getSlNo() : sl)
                    .itemId(sDto.getItemId() != null ? sDto.getItemId() : dtls.getItemId())
                    .itemSpecId(sDto.getItemSpecId())
                    .itemSpecValue(val)
                    .isWarGuarApplicable(isWarGuarApplicable)
                    .warGuarDetails(warGuarDetails)
                    .warGuarNoOfDays(warGuarNoOfDays)
                    .build();
            spec.setStatus(sDto.getStatus() != null ? sDto.getStatus() : 1);
            spec.setCreatedApp(AppConstants.APP_NAME);
            purchaseCsItemSpecDtlsRepository.save(spec);
            sl++;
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

    private void recalculateCsTotals(PurchaseCs parent) {
        List<PurchaseCsItemDtls> allItems = purchaseCsItemDtlsRepository.findByPurchaseCsIdOrderByIdAsc(parent.getId());
        BigDecimal totalBeforeDiscount = BigDecimal.ZERO;
        for (PurchaseCsItemDtls item : allItems) {
            if (item.getTotalPrice() != null) {
                totalBeforeDiscount = totalBeforeDiscount.add(item.getTotalPrice());
            }
        }
        totalBeforeDiscount = totalBeforeDiscount.setScale(2, RoundingMode.HALF_UP);
        parent.setTtlAmountBeforeDiscount(totalBeforeDiscount);

        BigDecimal discAmt = parent.getDiscountPer() != null
                ? totalBeforeDiscount.multiply(parent.getDiscountPer()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : (parent.getDiscountAmount() != null ? parent.getDiscountAmount() : BigDecimal.ZERO);
        if (parent.getDiscountPer() != null) {
            parent.setDiscountAmount(discAmt);
        }

        BigDecimal afterDiscount = totalBeforeDiscount.subtract(discAmt);
        BigDecimal vatAmt = parent.getVatPer() != null
                ? afterDiscount.multiply(parent.getVatPer()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : (parent.getVatAmount() != null ? parent.getVatAmount() : BigDecimal.ZERO);
        if (parent.getVatPer() != null) {
            parent.setVatAmount(vatAmt);
        }

        BigDecimal delivery = parent.getDeliveryCharge() != null ? parent.getDeliveryCharge() : BigDecimal.ZERO;
        BigDecimal others = parent.getOthersAmount() != null ? parent.getOthersAmount() : BigDecimal.ZERO;
        BigDecimal netAmount = afterDiscount.add(vatAmt).add(delivery).add(others).setScale(2, RoundingMode.HALF_UP);
        parent.setNetAmount(netAmount);
        parent.setUpdatedApp(AppConstants.APP_NAME);
        purchaseCsRepository.save(parent);
    }

    private PurchaseCs findPurchaseCs(Long id) {
        return purchaseCsRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseCs not found with id: " + id));
    }

    private void validateParents(Long bgId, Long buId) {
        if (bgId == null) {
            throw new BadRequestException("Business Group ID is required");
        }
        if (buId == null) {
            throw new BadRequestException("Business Unit ID is required");
        }
        if (!businessGroupRepository.existsById(bgId)) {
            throw new ResourceNotFoundException("BusinessGroup not found with id: " + bgId);
        }
        if (!businessUnitRepository.existsById(buId)) {
            throw new ResourceNotFoundException("BusinessUnit not found with id: " + buId);
        }
    }

    private void validateReferences(Long itemStoreId, String purchaseReqIds) {
        if (itemStoreId != null && !itemStoreRepository.existsById(itemStoreId)) {
            throw new ResourceNotFoundException("ItemStore not found with id: " + itemStoreId);
        }
        if (purchaseReqIds != null && !purchaseReqIds.isBlank()) {
            for (String token : purchaseReqIds.split(",")) {
                String clean = token.trim();
                if (clean.isEmpty()) continue;
                try {
                    Long prId = Long.parseLong(clean);
                    if (!purchaseReqRepository.existsById(prId)) {
                        throw new ResourceNotFoundException("PurchaseReq not found with id: " + prId);
                    }
                } catch (NumberFormatException ex) {
                    throw new BadRequestException("Invalid Requisition ID: " + clean);
                }
            }
        }
    }

    private String cleanCommaIds(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        List<String> ids = new ArrayList<>();
        for (String token : raw.split(",")) {
            String trimmed = token.trim();
            if (!trimmed.isEmpty() && !ids.contains(trimmed)) {
                ids.add(trimmed);
            }
        }
        return ids.isEmpty() ? null : String.join(",", ids);
    }

    private String resolvePurchaseReqNos(String csvIds) {
        if (csvIds == null || csvIds.isBlank()) {
            return null;
        }
        List<String> nos = new ArrayList<>();
        for (String token : csvIds.split(",")) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) continue;
            try {
                Long prId = Long.parseLong(trimmed);
                purchaseReqRepository.findById(prId)
                        .map(PurchaseReq::getPrNo)
                        .filter(s -> s != null && !s.isBlank())
                        .ifPresent(nos::add);
            } catch (NumberFormatException ignored) {
                nos.add(trimmed);
            }
        }
        return nos.isEmpty() ? null : String.join(", ", nos);
    }

    private void validateLockedHeaderFields(
            PurchaseCs existing,
            Long newItemStoreId,
            String newReferenceType,
            String purchaseReqIdCsv,
            List<PurchaseCsItemDtlsDto> requestItems) {
        List<Long> referencedPrDtlsIds = new ArrayList<>();
        boolean hasAnyItems = false;
        if (requestItems != null) {
            for (PurchaseCsItemDtlsDto dto : requestItems) {
                if (dto != null && dto.getItemId() != null) {
                    hasAnyItems = true;
                    if (dto.getPurchaseReqDtlsId() != null) {
                        referencedPrDtlsIds.add(dto.getPurchaseReqDtlsId());
                    }
                }
            }
        } else {
            List<PurchaseCsItemDtls> existingDtls =
                    purchaseCsItemDtlsRepository.findByPurchaseCsIdOrderByIdAsc(existing.getId());
            hasAnyItems = !existingDtls.isEmpty();
            for (PurchaseCsItemDtls dtls : existingDtls) {
                if (dtls.getPurchaseReqDtlsId() != null) {
                    referencedPrDtlsIds.add(dtls.getPurchaseReqDtlsId());
                }
            }
        }

        if (!hasAnyItems) {
            return;
        }

        if (existing.getItemStoreId() != null && !existing.getItemStoreId().equals(newItemStoreId)) {
            throw new BadRequestException("Item Store cannot be changed while items exist in CS Item Details");
        }
        if (existing.getReferenceType() != null && !existing.getReferenceType().equalsIgnoreCase(newReferenceType)) {
            throw new BadRequestException("Reference Type cannot be changed while items exist in CS Item Details");
        }

        if (!"Purchase Requisition".equalsIgnoreCase(newReferenceType)) {
            return;
        }
        java.util.Set<Long> selectedPrIds = new java.util.HashSet<>();
        if (purchaseReqIdCsv != null) {
            for (String token : purchaseReqIdCsv.split(",")) {
                String trimmed = token.trim();
                if (trimmed.isEmpty()) continue;
                try {
                    selectedPrIds.add(Long.valueOf(trimmed));
                } catch (NumberFormatException ignored) {
                }
            }
        }

        for (Long prDtlsId : referencedPrDtlsIds) {
            purchaseReqDtlsRepository.findById(prDtlsId).ifPresent(prDtls -> {
                Long parentPrId = prDtls.getPurchaseReqId();
                if (parentPrId != null && !selectedPrIds.contains(parentPrId)) {
                    String prNo = purchaseReqRepository.findById(parentPrId)
                            .map(PurchaseReq::getPrNo)
                            .orElse(String.valueOf(parentPrId));
                    throw new BadRequestException(
                            "Requisition No '" + prNo + "' cannot be removed while items from it exist in CS Item Details");
                }
            });
        }
    }

    private String trimOrNull(String value, int maxLen, String label) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLen) {
            throw new BadRequestException(label + " cannot exceed " + maxLen + " characters");
        }
        return trimmed;
    }

    private String formatEmployeeName(Employee e) {
        if (e == null) return null;
        String code = e.getEmployeeCode() != null ? e.getEmployeeCode().trim() : "";
        String name = e.getEmployeeName() != null ? e.getEmployeeName().trim() : "";
        if (!code.isEmpty() && !name.isEmpty()) return code + ": " + name;
        return !name.isEmpty() ? name : (!code.isEmpty() ? code : String.valueOf(e.getId()));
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
        if (!code.isEmpty() && !name.isEmpty()) {
            return name + " (" + code + ")";
        }
        return !name.isEmpty() ? name : code;
    }

    private List<PurchaseCsItemDtlsDto> mapItemsToDto(Long purchaseCsId) {
        List<PurchaseCsItemDtls> dtlsList = purchaseCsItemDtlsRepository.findByPurchaseCsIdOrderByIdAsc(purchaseCsId);
        List<PurchaseCsItemDtlsDto> result = new ArrayList<>();
        for (PurchaseCsItemDtls d : dtlsList) {
            Optional<ItemMaster> itemOpt = d.getItemId() != null
                    ? itemMasterRepository.findById(d.getItemId())
                    : Optional.empty();
            String itemName = itemOpt.map(this::formatItem).orElse(null);
            Integer isAssetItem = itemOpt.map(ItemMaster::getIsAssetItem).orElse(null);
            String uomName = d.getItemUomId() != null
                    ? itemUomRepository.findById(d.getItemUomId()).map(ItemUom::getUnitName).orElse(null)
                    : null;

            List<PurchaseCsItemSpecDtls> specs =
                    purchaseCsItemSpecDtlsRepository.findByPurchaseCsItemDtlsIdOrderBySlNoAscIdAsc(d.getId());
            List<PurchaseCsItemSpecDtlsDto> specDtos = specs.stream().map(s -> {
                String specItemName = s.getItemId() != null
                        ? itemMasterRepository.findById(s.getItemId()).map(ItemMaster::getItemName).orElse(null)
                        : null;
                String specName = s.getItemSpecId() != null
                        ? itemSpecificationRepository.findById(s.getItemSpecId()).map(ItemSpecification::getSpecName).orElse(null)
                        : null;
                return PurchaseCsItemSpecDtlsDto.builder()
                        .id(s.getId())
                        .purchaseCsItemDtlsId(s.getPurchaseCsItemDtlsId())
                        .slNo(s.getSlNo())
                        .itemId(s.getItemId())
                        .itemName(specItemName)
                        .itemSpecId(s.getItemSpecId())
                        .itemSpecName(specName)
                        .itemSpecValue(s.getItemSpecValue())
                        .isWarGuarApplicable(
                                s.getIsWarGuarApplicable() == null || s.getIsWarGuarApplicable().isBlank()
                                        ? "None"
                                        : s.getIsWarGuarApplicable())
                        .warGuarDetails(s.getWarGuarDetails())
                        .warGuarNoOfDays(s.getWarGuarNoOfDays())
                        .status(s.getStatus())
                        .build();
            }).toList();

            PurchaseReq linkedPr = d.getPurchaseReqDtlsId() != null
                    ? purchaseReqDtlsRepository.findById(d.getPurchaseReqDtlsId())
                        .map(PurchaseReqDtls::getPurchaseReqId)
                        .flatMap(purchaseReqRepository::findById)
                        .orElse(null)
                    : null;
            Long prIdForDtls = linkedPr != null ? linkedPr.getId() : null;
            String prNoForDtls = linkedPr != null ? linkedPr.getPrNo() : null;

            result.add(PurchaseCsItemDtlsDto.builder()
                    .id(d.getId())
                    .purchaseCsId(d.getPurchaseCsId())
                    .purchaseReqId(prIdForDtls)
                    .purchaseReqDtlsId(d.getPurchaseReqDtlsId())
                    .purchaseReqNo(prNoForDtls)
                    .itemId(d.getItemId())
                    .itemName(itemName)
                    .isAssetItem(isAssetItem)
                    .itemSpecification(d.getItemSpecification())
                    .itemUomId(d.getItemUomId())
                    .itemUomName(uomName)
                    .qty(d.getQty())
                    .price(d.getPrice())
                    .totalPrice(d.getTotalPrice())
                    .status(d.getStatus())
                    .specDtls(specDtos)
                    .build());
        }
        return result;
    }

    private PurchaseCsResponseDto toResponse(PurchaseCs entity) {
        String groupName = entity.getBgId() != null
                ? businessGroupRepository.findById(entity.getBgId()).map(BusinessGroup::getGroupName).orElse(null)
                : null;
        String buName = entity.getBuId() != null
                ? businessUnitRepository.findById(entity.getBuId()).map(BusinessUnit::getBusinessUnit).orElse(null)
                : null;
        String storeName = entity.getItemStoreId() != null
                ? itemStoreRepository.findById(entity.getItemStoreId()).map(this::formatStore).orElse(null)
                : null;
        String prNo = resolvePurchaseReqNos(entity.getPurchaseReqId());

        String createdUserName = entity.getCreatedUserId() != null
                ? userRepository.findById(entity.getCreatedUserId()).map(User::getUserName).orElse(null)
                : null;
        String updatedUserName = entity.getUpdatedUserId() != null
                ? userRepository.findById(entity.getUpdatedUserId()).map(User::getUserName).orElse(null)
                : null;
        String createdEmpName = entity.getCreatedEmpId() != null
                ? employeeRepository.findById(entity.getCreatedEmpId()).map(this::formatEmployeeName).orElse(null)
                : null;
        String updatedEmpName = entity.getUpdatedEmpId() != null
                ? employeeRepository.findById(entity.getUpdatedEmpId()).map(this::formatEmployeeName).orElse(null)
                : null;

        return PurchaseCsResponseDto.builder()
                .id(entity.getId())
                .bgId(entity.getBgId())
                .groupName(groupName)
                .buId(entity.getBuId())
                .businessUnitName(buName)
                .csDate(entity.getCsDate())
                .csNo(entity.getCsNo())
                .itemStoreId(entity.getItemStoreId())
                .itemStoreName(storeName)
                .referenceType(entity.getReferenceType())
                .purchaseReqId(entity.getPurchaseReqId())
                .purchaseReqNo(prNo)
                .purchaseType(entity.getPurchaseType())
                .modeOfPayment(entity.getModeOfPayment())
                .currency(entity.getCurrency())
                .rate(entity.getRate())
                .ttlAmountBeforeDiscount(entity.getTtlAmountBeforeDiscount())
                .discountPer(entity.getDiscountPer())
                .discountAmount(entity.getDiscountAmount())
                .vatPer(entity.getVatPer())
                .vatAmount(entity.getVatAmount())
                .deliveryCharge(entity.getDeliveryCharge())
                .othersAmount(entity.getOthersAmount())
                .netAmount(entity.getNetAmount())
                .remarks(entity.getRemarks())
                .csApprovalStatus(entity.getCsApprovalStatus() != null ? entity.getCsApprovalStatus() : "Draft")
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
                .supplierQuotations(mapSupplierQuotationsToDto(entity.getId()))
                .build();
    }
}
