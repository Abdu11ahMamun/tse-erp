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
import com.tse.erp.module.purchase.dto.PurchaseOrderDtlsDto;
import com.tse.erp.module.purchase.dto.PurchaseOrderRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseOrderResponseDto;
import com.tse.erp.module.purchase.dto.PurchaseOrderSpecDtlsDto;
import com.tse.erp.module.purchase.entity.PurchaseOrder;
import com.tse.erp.module.purchase.entity.PurchaseOrderDtls;
import com.tse.erp.module.purchase.entity.PurchaseOrderSpecDtls;
import com.tse.erp.module.purchase.entity.PurchaseReq;
import com.tse.erp.module.purchase.entity.PurchaseReqDtls;
import com.tse.erp.module.purchase.repository.PurchaseOrderDtlsRepository;
import com.tse.erp.module.purchase.repository.PurchaseOrderRepository;
import com.tse.erp.module.purchase.repository.PurchaseOrderSpecDtlsRepository;
import com.tse.erp.module.purchase.repository.PurchaseOrderTermsCondMapRepository;
import com.tse.erp.module.purchase.repository.PurchaseReqDtlsRepository;
import com.tse.erp.module.purchase.repository.PurchaseReqRepository;
import com.tse.erp.module.purchase.service.PurchaseOrderService;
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
public class PurchaseOrderServiceImpl implements PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderDtlsRepository purchaseOrderDtlsRepository;
    private final PurchaseOrderSpecDtlsRepository purchaseOrderSpecDtlsRepository;
    private final PurchaseOrderTermsCondMapRepository purchaseOrderTermsCondMapRepository;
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
    public List<PurchaseOrderResponseDto> getAllPurchaseOrders(
            Long bgId,
            Long buId,
            String poNo,
            Long itemStoreId,
            Long supplierId,
            String referenceType,
            Integer status) {
        String cleanPoNo = (poNo != null && !poNo.trim().isEmpty()) ? poNo.trim() : null;
        String cleanRefType = (referenceType != null && !referenceType.trim().isEmpty()) ? referenceType.trim() : null;
        return purchaseOrderRepository
                .searchPurchaseOrders(bgId, buId, cleanPoNo, itemStoreId, supplierId, cleanRefType, status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public PurchaseOrderResponseDto getPurchaseOrderById(Long id) {
        return toResponse(findPurchaseOrder(id));
    }

    @Override
    public String generateNextPoNo(Long buId) {
        if (buId == null) {
            throw new BadRequestException("Business Unit ID is required to generate next PO No");
        }
        long count = purchaseOrderRepository.countByBuId(buId);
        long next = count + 1;
        String code = String.format("PO-%05d", next);
        while (purchaseOrderRepository.existsByBuIdAndPoNoIgnoreCase(buId, code)) {
            next++;
            code = String.format("PO-%05d", next);
        }
        return code;
    }

    @Override
    @Transactional
    public PurchaseOrderResponseDto createPurchaseOrder(PurchaseOrderRequestDto request) {
        validateParents(request.getBgId(), request.getBuId());

        LocalDate poDate = request.getPoDate();
        if (poDate == null) {
            throw new BadRequestException("PO Date is required");
        }

        if (request.getPoNo() == null || request.getPoNo().trim().isEmpty()) {
            throw new BadRequestException("PO No is required");
        }
        String poNo = request.getPoNo().trim();
        if (poNo.length() > 50) {
            throw new BadRequestException("PO No cannot exceed 50 characters");
        }
        if (purchaseOrderRepository.existsByBuIdAndPoNoIgnoreCase(request.getBuId(), poNo)) {
            throw new DuplicateResourceException("PO No '" + poNo + "' already exists for this Business Unit");
        }
        if (request.getItemStoreId() == null) {
            throw new BadRequestException("Item Store is required");
        }
        if (request.getDeliveryDate() != null) {
            if (request.getDeliveryDate().isBefore(poDate)) {
                throw new BadRequestException("Delivery Date cannot be earlier than PO Date");
            }
            if (request.getDeliveryDate().isBefore(LocalDate.now())) {
                throw new BadRequestException("Delivery Date cannot be earlier than current date");
            }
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

        validateReferences(request.getItemStoreId(), purchaseReqId, request.getSupplierId());
        StatusUtil.validate(request.getStatus());

        PurchaseOrder entity = PurchaseOrder.builder()
                .bgId(request.getBgId())
                .buId(request.getBuId())
                .poDate(poDate)
                .poNo(poNo)
                .itemStoreId(request.getItemStoreId())
                .referenceType(referenceType)
                .purchaseReqId(purchaseReqId)
                .supplierId(request.getSupplierId())
                .supplierAddress(trimOrNull(request.getSupplierAddress(), 500, "Supplier Address"))
                .subject(trimOrNull(request.getSubject(), 500, "Subject"))
                .deliveryDate(request.getDeliveryDate())
                .purchaseType(trimOrNull(request.getPurchaseType(), 50, "Purchase Type"))
                .modeOfPayment(trimOrNull(request.getModeOfPayment(), 100, "Mode of Payment"))
                .currency(trimOrNull(request.getCurrency(), 50, "Currency"))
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
                .build();

        entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        entity.setCreatedApp(AppConstants.APP_NAME);

        PurchaseOrder saved = purchaseOrderRepository.save(entity);
        if (request.getItems() != null && !request.getItems().isEmpty()) {
            saveItemsAndSpecs(saved, request.getItems());
            recalculateOrderTotals(saved);
        }
        return toResponse(saved);
    }

    @Override
    @Transactional
    public PurchaseOrderResponseDto updatePurchaseOrder(Long id, PurchaseOrderRequestDto request) {
        PurchaseOrder existing = findPurchaseOrder(id);
        validateParents(request.getBgId(), request.getBuId());

        LocalDate poDate = request.getPoDate();
        if (poDate == null) {
            throw new BadRequestException("PO Date is required");
        }

        if (request.getPoNo() == null || request.getPoNo().trim().isEmpty()) {
            throw new BadRequestException("PO No is required");
        }
        String poNo = request.getPoNo().trim();
        if (poNo.length() > 50) {
            throw new BadRequestException("PO No cannot exceed 50 characters");
        }

        Optional<PurchaseOrder> byNo = purchaseOrderRepository
                .findByBuIdAndPoNoIgnoreCase(request.getBuId(), poNo);
        if (byNo.isPresent() && !byNo.get().getId().equals(id)) {
            throw new DuplicateResourceException("PO No '" + poNo + "' already exists for this Business Unit");
        }
        if (request.getItemStoreId() == null) {
            throw new BadRequestException("Item Store is required");
        }
        if (request.getDeliveryDate() != null) {
            if (request.getDeliveryDate().isBefore(poDate)) {
                throw new BadRequestException("Delivery Date cannot be earlier than PO Date");
            }
            boolean deliveryDateChanged = !request.getDeliveryDate().equals(existing.getDeliveryDate());
            if (deliveryDateChanged && request.getDeliveryDate().isBefore(LocalDate.now())) {
                throw new BadRequestException("Delivery Date cannot be earlier than current date");
            }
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

        validateReferences(request.getItemStoreId(), purchaseReqId, request.getSupplierId());
        StatusUtil.validate(request.getStatus());

        existing.setBgId(request.getBgId());
        existing.setBuId(request.getBuId());
        existing.setPoDate(poDate);
        existing.setPoNo(poNo);
        existing.setItemStoreId(request.getItemStoreId());
        existing.setReferenceType(referenceType);
        existing.setPurchaseReqId(purchaseReqId);
        existing.setSupplierId(request.getSupplierId());
        existing.setSupplierAddress(trimOrNull(request.getSupplierAddress(), 500, "Supplier Address"));
        existing.setSubject(trimOrNull(request.getSubject(), 500, "Subject"));
        existing.setDeliveryDate(request.getDeliveryDate());
        existing.setPurchaseType(trimOrNull(request.getPurchaseType(), 50, "Purchase Type"));
        existing.setModeOfPayment(trimOrNull(request.getModeOfPayment(), 100, "Mode of Payment"));
        existing.setCurrency(trimOrNull(request.getCurrency(), 50, "Currency"));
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
        existing.setStatus(request.getStatus() != null ? request.getStatus() : existing.getStatus());
        existing.setUpdatedApp(AppConstants.APP_NAME);

        PurchaseOrder updated = purchaseOrderRepository.save(existing);
        if (request.getItems() != null) {
            deleteItemsAndSpecs(updated.getId());
            saveItemsAndSpecs(updated, request.getItems());
            recalculateOrderTotals(updated);
        }
        return toResponse(updated);
    }

    @Override
    @Transactional
    public void deletePurchaseOrder(Long id) {
        PurchaseOrder existing = findPurchaseOrder(id);
        deleteItemsAndSpecs(id);
        purchaseOrderTermsCondMapRepository.deleteByPurchaseOrderId(id);
        purchaseOrderRepository.delete(existing);
    }

    @Override
    @Transactional
    public PurchaseOrderResponseDto addPurchaseOrderItem(Long purchaseOrderId, PurchaseOrderDtlsDto itemDto) {
        PurchaseOrder parent = findPurchaseOrder(purchaseOrderId);
        if (itemDto == null || itemDto.getItemId() == null) {
            throw new BadRequestException("Item is required");
        }
        if (itemDto.getQty() == null || itemDto.getQty().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Qty must be greater than 0");
        }
        saveSingleItemAndSpecs(parent, itemDto);
        recalculateOrderTotals(parent);
        return toResponse(parent);
    }

    @Override
    @Transactional
    public PurchaseOrderResponseDto updatePurchaseOrderItem(Long purchaseOrderId, Long dtlsId, PurchaseOrderDtlsDto itemDto) {
        PurchaseOrder parent = findPurchaseOrder(purchaseOrderId);
        PurchaseOrderDtls existing = purchaseOrderDtlsRepository.findById(dtlsId)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrderDtls not found with id: " + dtlsId));
        if (!existing.getPurchaseOrderId().equals(purchaseOrderId)) {
            throw new BadRequestException("Item does not belong to this Purchase Order");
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
                    .orElseThrow(() -> new ResourceNotFoundException("PurchaseReqDtls not found with id: " + itemDto.getPurchaseReqDtlsId()));
            BigDecimal reqQty = prDtls.getQty() != null ? prDtls.getQty() : BigDecimal.ZERO;
            BigDecimal alreadyOrdered = purchaseOrderDtlsRepository
                    .sumOrderedQtyByPurchaseReqDtlsIdExcluding(prDtls.getId(), existing.getId());
            if (alreadyOrdered == null) alreadyOrdered = BigDecimal.ZERO;
            BigDecimal remaining = reqQty.subtract(alreadyOrdered);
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
        purchaseOrderDtlsRepository.save(existing);

        purchaseOrderSpecDtlsRepository.deleteByPurchaseOrderDtlsId(existing.getId());
        saveSpecsForDtls(parent, existing, itemDto.getSpecDtls());

        recalculateOrderTotals(parent);
        return toResponse(parent);
    }

    @Override
    @Transactional
    public PurchaseOrderResponseDto deletePurchaseOrderItem(Long purchaseOrderId, Long dtlsId) {
        PurchaseOrder parent = findPurchaseOrder(purchaseOrderId);
        PurchaseOrderDtls existing = purchaseOrderDtlsRepository.findById(dtlsId)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrderDtls not found with id: " + dtlsId));
        if (!existing.getPurchaseOrderId().equals(purchaseOrderId)) {
            throw new BadRequestException("Item does not belong to this Purchase Order");
        }
        purchaseOrderSpecDtlsRepository.deleteByPurchaseOrderDtlsId(dtlsId);
        purchaseOrderDtlsRepository.delete(existing);

        recalculateOrderTotals(parent);
        return toResponse(parent);
    }

    private void deleteItemsAndSpecs(Long purchaseOrderId) {
        List<PurchaseOrderDtls> existingDtls = purchaseOrderDtlsRepository.findByPurchaseOrderIdOrderByIdAsc(purchaseOrderId);
        for (PurchaseOrderDtls d : existingDtls) {
            purchaseOrderSpecDtlsRepository.deleteByPurchaseOrderDtlsId(d.getId());
        }
        purchaseOrderDtlsRepository.deleteByPurchaseOrderId(purchaseOrderId);
    }

    private void saveItemsAndSpecs(PurchaseOrder parent, List<PurchaseOrderDtlsDto> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        for (PurchaseOrderDtlsDto dto : items) {
            if (dto == null || dto.getItemId() == null) {
                continue;
            }
            saveSingleItemAndSpecs(parent, dto);
        }
    }

    private void saveSingleItemAndSpecs(PurchaseOrder parent, PurchaseOrderDtlsDto dto) {
        BigDecimal qty = dto.getQty() != null ? dto.getQty() : BigDecimal.ZERO;
        BigDecimal price = dto.getPrice() != null ? dto.getPrice() : BigDecimal.ZERO;
        BigDecimal totalPrice = dto.getTotalPrice() != null
                ? dto.getTotalPrice()
                : qty.multiply(price).setScale(2, RoundingMode.HALF_UP);

        if (dto.getPurchaseReqDtlsId() != null) {
            PurchaseReqDtls prDtls = purchaseReqDtlsRepository.findById(dto.getPurchaseReqDtlsId())
                    .orElseThrow(() -> new ResourceNotFoundException("PurchaseReqDtls not found with id: " + dto.getPurchaseReqDtlsId()));
            BigDecimal reqQty = prDtls.getQty() != null ? prDtls.getQty() : BigDecimal.ZERO;
            BigDecimal alreadyOrdered = purchaseOrderDtlsRepository
                    .sumOrderedQtyByPurchaseReqDtlsId(prDtls.getId());
            if (alreadyOrdered == null) alreadyOrdered = BigDecimal.ZERO;
            BigDecimal remaining = reqQty.subtract(alreadyOrdered);
            if (qty.compareTo(remaining) > 0) {
                throw new BadRequestException("Qty (" + qty.stripTrailingZeros().toPlainString()
                        + ") exceeds remaining requisition qty (" + remaining.max(BigDecimal.ZERO).stripTrailingZeros().toPlainString() + ")");
            }
        }

        PurchaseOrderDtls dtls = PurchaseOrderDtls.builder()
                .bgId(parent.getBgId())
                .buId(parent.getBuId())
                .purchaseOrderId(parent.getId())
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
        PurchaseOrderDtls savedDtls = purchaseOrderDtlsRepository.save(dtls);

        saveSpecsForDtls(parent, savedDtls, dto.getSpecDtls());
    }

    private void saveSpecsForDtls(PurchaseOrder parent, PurchaseOrderDtls dtls, List<PurchaseOrderSpecDtlsDto> specs) {
        if (specs == null || specs.isEmpty()) {
            return;
        }
        int sl = 1;
        for (PurchaseOrderSpecDtlsDto sDto : specs) {
            if (sDto == null || sDto.getItemSpecId() == null) {
                continue;
            }
            String val = sDto.getItemSpecValue() != null ? sDto.getItemSpecValue().trim() : null;
            if (val != null && val.length() > 500) {
                val = val.substring(0, 500);
            }
            PurchaseOrderSpecDtls spec = PurchaseOrderSpecDtls.builder()
                    .bgId(parent.getBgId())
                    .buId(parent.getBuId())
                    .purchaseOrderDtlsId(dtls.getId())
                    .slNo(sDto.getSlNo() != null ? sDto.getSlNo() : sl)
                    .itemId(sDto.getItemId() != null ? sDto.getItemId() : dtls.getItemId())
                    .itemSpecId(sDto.getItemSpecId())
                    .itemSpecValue(val)
                    .build();
            spec.setStatus(sDto.getStatus() != null ? sDto.getStatus() : 1);
            spec.setCreatedApp(AppConstants.APP_NAME);
            purchaseOrderSpecDtlsRepository.save(spec);
            sl++;
        }
    }

    private void recalculateOrderTotals(PurchaseOrder parent) {
        List<PurchaseOrderDtls> allItems = purchaseOrderDtlsRepository.findByPurchaseOrderIdOrderByIdAsc(parent.getId());
        BigDecimal totalBeforeDiscount = BigDecimal.ZERO;
        for (PurchaseOrderDtls item : allItems) {
            if (item.getTotalPrice() != null) {
                totalBeforeDiscount = totalBeforeDiscount.add(item.getTotalPrice());
            }
        }
        totalBeforeDiscount = totalBeforeDiscount.setScale(2, RoundingMode.HALF_UP);
        parent.setTtlAmountBeforeDiscount(totalBeforeDiscount);

        BigDecimal discAmt;
        if (parent.getDiscountPer() != null) {
            discAmt = totalBeforeDiscount
                    .multiply(parent.getDiscountPer())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            parent.setDiscountAmount(discAmt);
        } else {
            discAmt = parent.getDiscountAmount() != null ? parent.getDiscountAmount() : BigDecimal.ZERO;
        }

        BigDecimal afterDiscount = totalBeforeDiscount.subtract(discAmt);
        BigDecimal vatAmt;
        if (parent.getVatPer() != null) {
            vatAmt = afterDiscount
                    .multiply(parent.getVatPer())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            parent.setVatAmount(vatAmt);
        } else {
            vatAmt = parent.getVatAmount() != null ? parent.getVatAmount() : BigDecimal.ZERO;
        }

        BigDecimal delivery = parent.getDeliveryCharge() != null ? parent.getDeliveryCharge() : BigDecimal.ZERO;
        BigDecimal others = parent.getOthersAmount() != null ? parent.getOthersAmount() : BigDecimal.ZERO;
        BigDecimal netAmount = afterDiscount.add(vatAmt).add(delivery).add(others).setScale(2, RoundingMode.HALF_UP);
        parent.setNetAmount(netAmount);
        parent.setUpdatedApp(AppConstants.APP_NAME);
        purchaseOrderRepository.save(parent);
    }

    private PurchaseOrder findPurchaseOrder(Long id) {
        return purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseOrder not found with id: " + id));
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

    private void validateReferences(Long itemStoreId, String purchaseReqIds, Long supplierId) {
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
        if (supplierId != null && !afmSupplierInfoRepository.existsById(supplierId)) {
            throw new ResourceNotFoundException("Supplier not found with id: " + supplierId);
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

    private String formatItem(ItemMaster item) {
        String name = item.getItemName() != null ? item.getItemName().trim() : "";
        String code = item.getItemCode() != null ? item.getItemCode().trim() : "";
        if (!code.isEmpty() && !name.isEmpty()) {
            return name + " (" + code + ")";
        }
        return !name.isEmpty() ? name : code;
    }

    private List<PurchaseOrderDtlsDto> mapItemsToDto(Long purchaseOrderId) {
        List<PurchaseOrderDtls> dtlsList = purchaseOrderDtlsRepository.findByPurchaseOrderIdOrderByIdAsc(purchaseOrderId);
        List<PurchaseOrderDtlsDto> result = new ArrayList<>();
        for (PurchaseOrderDtls d : dtlsList) {
            String itemName = d.getItemId() != null
                    ? itemMasterRepository.findById(d.getItemId()).map(this::formatItem).orElse(null)
                    : null;
            String uomName = d.getItemUomId() != null
                    ? itemUomRepository.findById(d.getItemUomId()).map(ItemUom::getUnitName).orElse(null)
                    : null;

            List<PurchaseOrderSpecDtls> specs =
                    purchaseOrderSpecDtlsRepository.findByPurchaseOrderDtlsIdOrderBySlNoAscIdAsc(d.getId());
            List<PurchaseOrderSpecDtlsDto> specDtos = specs.stream().map(s -> {
                String specItemName = s.getItemId() != null
                        ? itemMasterRepository.findById(s.getItemId()).map(ItemMaster::getItemName).orElse(null)
                        : null;
                String specName = s.getItemSpecId() != null
                        ? itemSpecificationRepository.findById(s.getItemSpecId()).map(ItemSpecification::getSpecName).orElse(null)
                        : null;
                return PurchaseOrderSpecDtlsDto.builder()
                        .id(s.getId())
                        .purchaseOrderDtlsId(s.getPurchaseOrderDtlsId())
                        .slNo(s.getSlNo())
                        .itemId(s.getItemId())
                        .itemName(specItemName)
                        .itemSpecId(s.getItemSpecId())
                        .itemSpecName(specName)
                        .itemSpecValue(s.getItemSpecValue())
                        .status(s.getStatus())
                        .build();
            }).toList();

            String prNoForDtls = d.getPurchaseReqDtlsId() != null
                    ? purchaseReqDtlsRepository.findById(d.getPurchaseReqDtlsId())
                        .map(PurchaseReqDtls::getPurchaseReqId)
                        .flatMap(purchaseReqRepository::findById)
                        .map(PurchaseReq::getPrNo)
                        .orElse(null)
                    : null;

            result.add(PurchaseOrderDtlsDto.builder()
                    .id(d.getId())
                    .purchaseOrderId(d.getPurchaseOrderId())
                    .purchaseReqDtlsId(d.getPurchaseReqDtlsId())
                    .purchaseReqNo(prNoForDtls)
                    .itemId(d.getItemId())
                    .itemName(itemName)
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

    private PurchaseOrderResponseDto toResponse(PurchaseOrder entity) {
        String groupName = entity.getBgId() != null
                ? businessGroupRepository.findById(entity.getBgId()).map(BusinessGroup::getGroupName).orElse(null)
                : null;
        String buName = entity.getBuId() != null
                ? businessUnitRepository.findById(entity.getBuId()).map(BusinessUnit::getBusinessUnit).orElse(null)
                : null;
        String storeName = entity.getItemStoreId() != null
                ? itemStoreRepository.findById(entity.getItemStoreId()).map(ItemStore::getStoreName).orElse(null)
                : null;
        String prNo = resolvePurchaseReqNos(entity.getPurchaseReqId());
        String supplierName = entity.getSupplierId() != null
                ? afmSupplierInfoRepository.findById(entity.getSupplierId()).map(AfmSupplierInfo::getSupplierName).orElse(null)
                : null;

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

        return PurchaseOrderResponseDto.builder()
                .id(entity.getId())
                .bgId(entity.getBgId())
                .groupName(groupName)
                .buId(entity.getBuId())
                .businessUnitName(buName)
                .poDate(entity.getPoDate())
                .poNo(entity.getPoNo())
                .itemStoreId(entity.getItemStoreId())
                .itemStoreName(storeName)
                .referenceType(entity.getReferenceType())
                .purchaseReqId(entity.getPurchaseReqId())
                .purchaseReqNo(prNo)
                .supplierId(entity.getSupplierId())
                .supplierName(supplierName)
                .supplierAddress(entity.getSupplierAddress())
                .subject(entity.getSubject())
                .deliveryDate(entity.getDeliveryDate())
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
