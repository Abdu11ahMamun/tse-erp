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
import com.tse.erp.module.purchase.dto.PurchaseMrrDtlsDto;
import com.tse.erp.module.purchase.dto.PurchaseMrrRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseMrrResponseDto;
import com.tse.erp.module.purchase.dto.PurchaseMrrSpecDtlsDto;
import com.tse.erp.module.purchase.entity.PurchaseMrr;
import com.tse.erp.module.purchase.entity.PurchaseMrrDtls;
import com.tse.erp.module.purchase.entity.PurchaseMrrSpecDtls;
import com.tse.erp.module.purchase.entity.PurchaseOrder;
import com.tse.erp.module.purchase.entity.PurchaseOrderDtls;
import com.tse.erp.module.purchase.entity.PurchaseOrderSpecDtls;
import com.tse.erp.module.purchase.repository.PurchaseMrrDtlsRepository;
import com.tse.erp.module.purchase.repository.PurchaseMrrRepository;
import com.tse.erp.module.purchase.repository.PurchaseMrrSpecDtlsRepository;
import com.tse.erp.module.purchase.repository.PurchaseOrderDtlsRepository;
import com.tse.erp.module.purchase.repository.PurchaseOrderRepository;
import com.tse.erp.module.purchase.repository.PurchaseOrderSpecDtlsRepository;
import com.tse.erp.module.purchase.service.PurchaseMrrService;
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
public class PurchaseMrrServiceImpl implements PurchaseMrrService {

    private final PurchaseMrrRepository purchaseMrrRepository;
    private final PurchaseMrrDtlsRepository purchaseMrrDtlsRepository;
    private final PurchaseMrrSpecDtlsRepository purchaseMrrSpecDtlsRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderDtlsRepository purchaseOrderDtlsRepository;
    private final PurchaseOrderSpecDtlsRepository purchaseOrderSpecDtlsRepository;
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
    public List<PurchaseMrrResponseDto> getAllPurchaseMrrs(
            Long bgId,
            Long buId,
            String mrNo,
            Long mrBy,
            Long itemStoreId,
            Long supplierId,
            String referenceType,
            Integer status) {
        String cleanMrNo = (mrNo != null && !mrNo.trim().isEmpty()) ? mrNo.trim() : null;
        String cleanRefType = (referenceType != null && !referenceType.trim().isEmpty()) ? referenceType.trim() : null;
        return purchaseMrrRepository
                .searchPurchaseMrrs(bgId, buId, cleanMrNo, mrBy, itemStoreId, supplierId, cleanRefType, status)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public PurchaseMrrResponseDto getPurchaseMrrById(Long id) {
        return toResponse(findPurchaseMrr(id));
    }

    @Override
    public String generateNextMrNo(Long buId) {
        if (buId == null) {
            throw new BadRequestException("Business Unit ID is required to generate next Material Received No");
        }
        long count = purchaseMrrRepository.countByBuId(buId);
        long next = count + 1;
        String code = String.format("MR-%05d", next);
        while (purchaseMrrRepository.existsByBuIdAndMrNoIgnoreCase(buId, code)) {
            next++;
            code = String.format("MR-%05d", next);
        }
        return code;
    }

    @Override
    @Transactional
    public PurchaseMrrResponseDto createPurchaseMrr(PurchaseMrrRequestDto request) {
        validateParents(request.getBgId(), request.getBuId());

        LocalDate mrDate = request.getMrDate();
        if (mrDate == null) {
            throw new BadRequestException("Material Received Date is required");
        }

        if (request.getMrNo() == null || request.getMrNo().trim().isEmpty()) {
            throw new BadRequestException("Material Received No is required");
        }
        String mrNo = request.getMrNo().trim();
        if (mrNo.length() > 50) {
            throw new BadRequestException("Material Received No cannot exceed 50 characters");
        }
        if (purchaseMrrRepository.existsByBuIdAndMrNoIgnoreCase(request.getBuId(), mrNo)) {
            throw new DuplicateResourceException(
                    "Material Received No '" + mrNo + "' already exists for this Business Unit");
        }
        if (request.getMrBy() == null) {
            throw new BadRequestException("Received By is required");
        }

        String referenceType = trimOrNull(request.getReferenceType(), 50, "Reference Type");
        if (referenceType == null) {
            throw new BadRequestException("Reference Type is required");
        }

        Long purchaseOrderId = null;
        String poNo = trimOrNull(request.getPoNo(), 100, "Reference No");
        Long resolvedItemStoreId = request.getItemStoreId();
        Long resolvedSupplierId = request.getSupplierId();
        String resolvedSupplierAddress = trimOrNull(request.getSupplierAddress(), 500, "Supplier Address");
        if ("Purchase Order".equalsIgnoreCase(referenceType)) {
            final Long reqPoId = request.getPurchaseOrderId();
            if (reqPoId == null) {
                throw new BadRequestException("Purchase Order No is required");
            }
            PurchaseOrder po = purchaseOrderRepository.findById(reqPoId)
                    .orElseThrow(() -> new ResourceNotFoundException("Purchase Order not found with id: " + reqPoId));
            if (po.getStatus() == null || po.getStatus() != 1) {
                throw new BadRequestException("Selected Purchase Order must be Active");
            }
            if (!"Approved".equalsIgnoreCase(po.getPoApprovalStatus())) {
                throw new BadRequestException("Selected Purchase Order must be Approved");
            }
            purchaseOrderId = reqPoId;
            if (poNo == null) {
                poNo = po.getPoNo();
            }
            resolvedItemStoreId = po.getItemStoreId();
            resolvedSupplierId = po.getSupplierId();
            resolvedSupplierAddress = po.getSupplierAddress();
        } else if ("Direct".equalsIgnoreCase(referenceType)) {
            poNo = null;
        }

        if (resolvedItemStoreId == null) {
            throw new BadRequestException("Item Store is required");
        }

        validateReferences(request.getMrBy(), resolvedItemStoreId, resolvedSupplierId);
        StatusUtil.validate(request.getStatus());

        PurchaseMrr entity = PurchaseMrr.builder()
                .bgId(request.getBgId())
                .buId(request.getBuId())
                .mrDate(mrDate)
                .mrNo(mrNo)
                .mrBy(request.getMrBy())
                .referenceType(referenceType)
                .purchaseOrderId(purchaseOrderId)
                .poNo(poNo)
                .itemStoreId(resolvedItemStoreId)
                .rack(trimOrNull(request.getRack(), 100, "Rack"))
                .bin(trimOrNull(request.getBin(), 100, "BIN"))
                .supplierId(resolvedSupplierId)
                .supplierAddress(resolvedSupplierAddress)
                .challanNo(trimOrNull(request.getChallanNo(), 100, "Challan No"))
                .challanDate(request.getChallanDate())
                .gatePassNo(trimOrNull(request.getGatePassNo(), 100, "Gate Pass No"))
                .gatePassDate(request.getGatePassDate())
                .remarks(trimOrNull(request.getRemarks(), 1000, "Remarks"))
                .build();

        entity.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        entity.setCreatedApp(AppConstants.APP_NAME);

        PurchaseMrr saved = purchaseMrrRepository.save(entity);
        if ("Purchase Order".equalsIgnoreCase(referenceType)
                && (request.getItems() == null || request.getItems().isEmpty())) {
            throw new BadRequestException("Minimum one item must exist in Material Received Details");
        }
        if (request.getItems() != null) {
            saveItemsAndSpecs(saved, request.getItems());
        }
        return toResponse(saved);
    }

    @Override
    @Transactional
    public PurchaseMrrResponseDto updatePurchaseMrr(Long id, PurchaseMrrRequestDto request) {
        PurchaseMrr existing = findPurchaseMrr(id);
        validateParents(request.getBgId(), request.getBuId());

        LocalDate mrDate = request.getMrDate();
        if (mrDate == null) {
            throw new BadRequestException("Material Received Date is required");
        }

        if (request.getMrNo() == null || request.getMrNo().trim().isEmpty()) {
            throw new BadRequestException("Material Received No is required");
        }
        String mrNo = request.getMrNo().trim();
        if (mrNo.length() > 50) {
            throw new BadRequestException("Material Received No cannot exceed 50 characters");
        }

        Optional<PurchaseMrr> duplicate =
                purchaseMrrRepository.findByBuIdAndMrNoIgnoreCase(request.getBuId(), mrNo);
        if (duplicate.isPresent() && !duplicate.get().getId().equals(id)) {
            throw new DuplicateResourceException(
                    "Material Received No '" + mrNo + "' already exists for this Business Unit");
        }
        if (request.getMrBy() == null) {
            throw new BadRequestException("Received By is required");
        }

        String referenceType = trimOrNull(request.getReferenceType(), 50, "Reference Type");
        if (referenceType == null) {
            throw new BadRequestException("Reference Type is required");
        }

        Long purchaseOrderId = null;
        String poNo = trimOrNull(request.getPoNo(), 100, "Reference No");
        Long resolvedItemStoreId = request.getItemStoreId();
        Long resolvedSupplierId = request.getSupplierId();
        String resolvedSupplierAddress = trimOrNull(request.getSupplierAddress(), 500, "Supplier Address");
        if ("Purchase Order".equalsIgnoreCase(referenceType)) {
            final Long reqPoId = request.getPurchaseOrderId();
            if (reqPoId == null) {
                throw new BadRequestException("Purchase Order No is required");
            }
            PurchaseOrder po = purchaseOrderRepository.findById(reqPoId)
                    .orElseThrow(() -> new ResourceNotFoundException("Purchase Order not found with id: " + reqPoId));
            if (po.getStatus() == null || po.getStatus() != 1) {
                throw new BadRequestException("Selected Purchase Order must be Active");
            }
            if (!"Approved".equalsIgnoreCase(po.getPoApprovalStatus())) {
                throw new BadRequestException("Selected Purchase Order must be Approved");
            }
            purchaseOrderId = reqPoId;
            if (poNo == null) {
                poNo = po.getPoNo();
            }
            resolvedItemStoreId = po.getItemStoreId();
            resolvedSupplierId = po.getSupplierId();
            resolvedSupplierAddress = po.getSupplierAddress();
        } else if ("Direct".equalsIgnoreCase(referenceType)) {
            poNo = null;
        }

        if (resolvedItemStoreId == null) {
            throw new BadRequestException("Item Store is required");
        }

        List<PurchaseMrrDtls> existingSavedDtls =
                purchaseMrrDtlsRepository.findByPurchaseMrrIdOrderByIdAsc(id);
        boolean hasSavedPoItems = existingSavedDtls.stream()
                .anyMatch(d -> d.getPurchaseOrderDtlsId() != null);
        if (hasSavedPoItems) {
            if (existing.getReferenceType() != null
                    && !existing.getReferenceType().equalsIgnoreCase(referenceType)) {
                throw new BadRequestException(
                        "Reference Type cannot be changed while Purchase Order items exist in Material Received Details");
            }
            if (existing.getPurchaseOrderId() != null
                    && !existing.getPurchaseOrderId().equals(purchaseOrderId)) {
                throw new BadRequestException(
                        "Purchase Order No cannot be changed or removed while Purchase Order items exist in Material Received Details");
            }
        }

        validateReferences(request.getMrBy(), resolvedItemStoreId, resolvedSupplierId);
        StatusUtil.validate(request.getStatus());

        existing.setBgId(request.getBgId());
        existing.setBuId(request.getBuId());
        existing.setMrDate(mrDate);
        existing.setMrNo(mrNo);
        existing.setMrBy(request.getMrBy());
        existing.setReferenceType(referenceType);
        existing.setPurchaseOrderId(purchaseOrderId);
        existing.setPoNo(poNo);
        existing.setItemStoreId(resolvedItemStoreId);
        existing.setRack(trimOrNull(request.getRack(), 100, "Rack"));
        existing.setBin(trimOrNull(request.getBin(), 100, "BIN"));
        existing.setSupplierId(resolvedSupplierId);
        existing.setSupplierAddress(resolvedSupplierAddress);
        existing.setChallanNo(trimOrNull(request.getChallanNo(), 100, "Challan No"));
        existing.setChallanDate(request.getChallanDate());
        existing.setGatePassNo(trimOrNull(request.getGatePassNo(), 100, "Gate Pass No"));
        existing.setGatePassDate(request.getGatePassDate());
        existing.setRemarks(trimOrNull(request.getRemarks(), 1000, "Remarks"));
        if (request.getStatus() != null) {
            existing.setStatus(request.getStatus());
        }
        existing.setUpdatedApp(AppConstants.APP_NAME);

        PurchaseMrr saved = purchaseMrrRepository.save(existing);
        if ("Purchase Order".equalsIgnoreCase(referenceType)
                && request.getItems() != null && request.getItems().isEmpty()) {
            throw new BadRequestException("Minimum one item must exist in Material Received Details");
        }
        if (request.getItems() != null) {
            deleteItemsAndSpecs(saved.getId());
            saveItemsAndSpecs(saved, request.getItems());
        }
        return toResponse(saved);
    }

    @Override
    @Transactional
    public void deletePurchaseMrr(Long id) {
        PurchaseMrr existing = findPurchaseMrr(id);
        deleteItemsAndSpecs(existing.getId());
        purchaseMrrRepository.delete(existing);
    }

    @Override
    @Transactional
    public PurchaseMrrResponseDto updatePurchaseMrrItem(
            Long purchaseMrrId, Long dtlsId, PurchaseMrrDtlsDto itemDto) {
        PurchaseMrr parent = findPurchaseMrr(purchaseMrrId);
        PurchaseMrrDtls existing = purchaseMrrDtlsRepository.findById(dtlsId)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseMrrDtls not found with id: " + dtlsId));
        if (!existing.getPurchaseMrrId().equals(purchaseMrrId)) {
            throw new BadRequestException("Item does not belong to this Material Received record");
        }
        if (itemDto == null || itemDto.getQty() == null || itemDto.getQty().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Qty must be greater than 0");
        }

        BigDecimal qty = itemDto.getQty();
        BigDecimal balanceQty = itemDto.getBalanceQty() != null ? itemDto.getBalanceQty() : BigDecimal.ZERO;
        BigDecimal price = existing.getPrice() != null
                ? existing.getPrice()
                : (itemDto.getPrice() != null ? itemDto.getPrice() : BigDecimal.ZERO);

        if (existing.getPurchaseOrderDtlsId() != null) {
            PurchaseOrderDtls poDtls = purchaseOrderDtlsRepository.findById(existing.getPurchaseOrderDtlsId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "PurchaseOrderDtls not found with id: " + existing.getPurchaseOrderDtlsId()));
            BigDecimal poQty = poDtls.getQty() != null ? poDtls.getQty() : BigDecimal.ZERO;
            BigDecimal alreadyReceived = purchaseMrrDtlsRepository
                    .sumReceivedQtyByPurchaseOrderDtlsIdExcluding(poDtls.getId(), existing.getId());
            if (alreadyReceived == null) alreadyReceived = BigDecimal.ZERO;
            BigDecimal available = poQty.subtract(alreadyReceived);
            if (qty.compareTo(available) > 0) {
                throw new BadRequestException("Qty (" + qty.stripTrailingZeros().toPlainString()
                        + ") exceeds remaining Purchase Order qty (" + available.max(BigDecimal.ZERO).stripTrailingZeros().toPlainString() + ")");
            }
            balanceQty = available.subtract(qty).max(BigDecimal.ZERO);
            if (poDtls.getPrice() != null) {
                price = poDtls.getPrice();
            }
        }

        BigDecimal totalPrice = qty.multiply(price).setScale(2, RoundingMode.HALF_UP);
        if (price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Price must be greater than 0");
        }
        if (totalPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Total Price must be greater than 0");
        }
        if (itemDto.getItemSpecification() != null) {
            existing.setItemSpecification(trimOrNull(itemDto.getItemSpecification(), 1000, "Item Specification"));
        }
        existing.setQty(qty);
        existing.setBalanceQty(balanceQty);
        existing.setPrice(price);
        existing.setTotalPrice(totalPrice);
        existing.setUpdatedApp(AppConstants.APP_NAME);
        PurchaseMrrDtls savedDtls = purchaseMrrDtlsRepository.save(existing);

        if (itemDto.getSpecDtls() != null) {
            purchaseMrrSpecDtlsRepository.deleteByPurchaseMrrDtlsId(savedDtls.getId());
            saveSpecDtlsForItem(parent, savedDtls.getId(), existing.getItemId(), itemDto.getSpecDtls());
        }

        return toResponse(parent);
    }

    @Override
    @Transactional
    public PurchaseMrrResponseDto deletePurchaseMrrItem(Long purchaseMrrId, Long dtlsId) {
        PurchaseMrr parent = findPurchaseMrr(purchaseMrrId);
        PurchaseMrrDtls existing = purchaseMrrDtlsRepository.findById(dtlsId)
                .orElseThrow(() -> new ResourceNotFoundException("PurchaseMrrDtls not found with id: " + dtlsId));
        if (!existing.getPurchaseMrrId().equals(purchaseMrrId)) {
            throw new BadRequestException("Item does not belong to this Material Received record");
        }
        List<PurchaseMrrDtls> allDtls =
                purchaseMrrDtlsRepository.findByPurchaseMrrIdOrderByIdAsc(purchaseMrrId);
        if (allDtls.size() <= 1) {
            throw new BadRequestException("Minimum one item must remain in Material Received Details");
        }
        purchaseMrrSpecDtlsRepository.deleteByPurchaseMrrDtlsId(dtlsId);
        purchaseMrrDtlsRepository.delete(existing);
        return toResponse(parent);
    }

    private void deleteItemsAndSpecs(Long purchaseMrrId) {
        List<PurchaseMrrDtls> dtlsList =
                purchaseMrrDtlsRepository.findByPurchaseMrrIdOrderByIdAsc(purchaseMrrId);
        for (PurchaseMrrDtls dtls : dtlsList) {
            purchaseMrrSpecDtlsRepository.deleteByPurchaseMrrDtlsId(dtls.getId());
        }
        purchaseMrrDtlsRepository.deleteByPurchaseMrrId(purchaseMrrId);
    }

    private void saveItemsAndSpecs(PurchaseMrr parent, List<PurchaseMrrDtlsDto> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        for (PurchaseMrrDtlsDto itemDto : items) {
            if (itemDto == null || itemDto.getItemId() == null) continue;
            if (!itemMasterRepository.existsById(itemDto.getItemId())) {
                throw new ResourceNotFoundException("Item not found with id: " + itemDto.getItemId());
            }
            if (itemDto.getQty() == null || itemDto.getQty().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("Qty must be greater than 0");
            }

            BigDecimal qty = itemDto.getQty();
            BigDecimal price = itemDto.getPrice() != null ? itemDto.getPrice() : BigDecimal.ZERO;
            BigDecimal balanceQty = itemDto.getBalanceQty() != null ? itemDto.getBalanceQty() : BigDecimal.ZERO;
            Long itemUomId = itemDto.getItemUomId();
            String specSummary = trimOrNull(itemDto.getItemSpecification(), 1000, "Item Specification");

            PurchaseOrderDtls poDtls = null;
            if (itemDto.getPurchaseOrderDtlsId() != null) {
                poDtls = purchaseOrderDtlsRepository.findById(itemDto.getPurchaseOrderDtlsId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "PurchaseOrderDtls not found with id: " + itemDto.getPurchaseOrderDtlsId()));
                BigDecimal poQty = poDtls.getQty() != null ? poDtls.getQty() : BigDecimal.ZERO;
                BigDecimal alreadyReceived = purchaseMrrDtlsRepository
                        .sumReceivedQtyByPurchaseOrderDtlsIdExcludingMr(poDtls.getId(), parent.getId());
                if (alreadyReceived == null) alreadyReceived = BigDecimal.ZERO;
                BigDecimal available = poQty.subtract(alreadyReceived);
                if (qty.compareTo(available) > 0) {
                    throw new BadRequestException("Qty (" + qty.stripTrailingZeros().toPlainString()
                            + ") exceeds remaining Purchase Order qty (" + available.max(BigDecimal.ZERO).stripTrailingZeros().toPlainString() + ")");
                }
                balanceQty = available.subtract(qty).max(BigDecimal.ZERO);
                if (poDtls.getPrice() != null) {
                    price = poDtls.getPrice();
                }
                if (itemUomId == null) {
                    itemUomId = poDtls.getItemUomId();
                }
                if (specSummary == null) {
                    specSummary = poDtls.getItemSpecification();
                }
            }

            BigDecimal totalPrice = qty.multiply(price).setScale(2, RoundingMode.HALF_UP);
            if (price.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("Price must be greater than 0");
            }
            if (totalPrice.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("Total Price must be greater than 0");
            }

            PurchaseMrrDtls dtls = PurchaseMrrDtls.builder()
                    .bgId(parent.getBgId())
                    .buId(parent.getBuId())
                    .purchaseMrrId(parent.getId())
                    .purchaseOrderDtlsId(itemDto.getPurchaseOrderDtlsId())
                    .itemId(itemDto.getItemId())
                    .itemSpecification(specSummary)
                    .itemUomId(itemUomId)
                    .qty(qty)
                    .balanceQty(balanceQty)
                    .price(price)
                    .totalPrice(totalPrice)
                    .build();
            dtls.setStatus(itemDto.getStatus() != null ? itemDto.getStatus() : 1);
            dtls.setCreatedApp(AppConstants.APP_NAME);
            PurchaseMrrDtls savedDtls = purchaseMrrDtlsRepository.save(dtls);

            List<PurchaseMrrSpecDtlsDto> specDtos = itemDto.getSpecDtls();
            if ((specDtos == null || specDtos.isEmpty()) && poDtls != null) {
                List<PurchaseOrderSpecDtls> poSpecs =
                        purchaseOrderSpecDtlsRepository.findByPurchaseOrderDtlsIdOrderBySlNoAscIdAsc(poDtls.getId());
                int sl = 1;
                for (PurchaseOrderSpecDtls poSpec : poSpecs) {
                    String isWarGuarApplicable = normalizeWarGuarApplicable(poSpec.getIsWarGuarApplicable());
                    boolean isApplicable = !"None".equals(isWarGuarApplicable);
                    String warGuarDetails = isApplicable && poSpec.getWarGuarDetails() != null
                            && !poSpec.getWarGuarDetails().isBlank()
                            ? poSpec.getWarGuarDetails().trim()
                            : null;
                    Integer warGuarNoOfDays = isApplicable ? poSpec.getWarGuarNoOfDays() : null;
                    PurchaseMrrSpecDtls specEntity = PurchaseMrrSpecDtls.builder()
                            .bgId(parent.getBgId())
                            .buId(parent.getBuId())
                            .purchaseMrrDtlsId(savedDtls.getId())
                            .slNo(poSpec.getSlNo() != null ? poSpec.getSlNo() : sl)
                            .itemId(poSpec.getItemId() != null ? poSpec.getItemId() : itemDto.getItemId())
                            .itemSpecId(poSpec.getItemSpecId())
                            .itemSpecValue(poSpec.getItemSpecValue())
                            .isWarGuarApplicable(isWarGuarApplicable)
                            .warGuarDetails(warGuarDetails)
                            .warGuarNoOfDays(warGuarNoOfDays)
                            .build();
                    specEntity.setStatus(1);
                    specEntity.setCreatedApp(AppConstants.APP_NAME);
                    purchaseMrrSpecDtlsRepository.save(specEntity);
                    sl++;
                }
            } else if (specDtos != null && !specDtos.isEmpty()) {
                saveSpecDtlsForItem(parent, savedDtls.getId(), itemDto.getItemId(), specDtos);
            }
        }
    }

    private void saveSpecDtlsForItem(
            PurchaseMrr parent, Long mrrDtlsId, Long fallbackItemId, List<PurchaseMrrSpecDtlsDto> specDtos) {
        if (specDtos == null || specDtos.isEmpty()) {
            return;
        }
        int sl = 1;
        for (PurchaseMrrSpecDtlsDto sDto : specDtos) {
            if (sDto == null) continue;
            String isWarGuarApplicable = normalizeWarGuarApplicable(sDto.getIsWarGuarApplicable());
            boolean isApplicable = !"None".equals(isWarGuarApplicable);
            String warGuarDetails = isApplicable && sDto.getWarGuarDetails() != null
                    && !sDto.getWarGuarDetails().isBlank()
                    ? sDto.getWarGuarDetails().trim()
                    : null;
            Integer warGuarNoOfDays = isApplicable ? sDto.getWarGuarNoOfDays() : null;
            PurchaseMrrSpecDtls specEntity = PurchaseMrrSpecDtls.builder()
                    .bgId(parent.getBgId())
                    .buId(parent.getBuId())
                    .purchaseMrrDtlsId(mrrDtlsId)
                    .slNo(sDto.getSlNo() != null ? sDto.getSlNo() : sl)
                    .itemId(sDto.getItemId() != null ? sDto.getItemId() : fallbackItemId)
                    .itemSpecId(sDto.getItemSpecId())
                    .itemSpecValue(trimOrNull(sDto.getItemSpecValue(), 500, "Specification Value"))
                    .isWarGuarApplicable(isWarGuarApplicable)
                    .warGuarDetails(warGuarDetails)
                    .warGuarNoOfDays(warGuarNoOfDays)
                    .build();
            specEntity.setStatus(sDto.getStatus() != null ? sDto.getStatus() : 1);
            specEntity.setCreatedApp(AppConstants.APP_NAME);
            purchaseMrrSpecDtlsRepository.save(specEntity);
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

    private PurchaseMrr findPurchaseMrr(Long id) {
        return purchaseMrrRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Material Received record not found with id: " + id));
    }

    private void validateParents(Long bgId, Long buId) {
        if (bgId == null) {
            throw new BadRequestException("Business Group ID (bgId) is required");
        }
        if (buId == null) {
            throw new BadRequestException("Business Unit ID (buId) is required");
        }
        if (!businessGroupRepository.existsById(bgId)) {
            throw new ResourceNotFoundException("BusinessGroup not found with id: " + bgId);
        }
        if (!businessUnitRepository.existsById(buId)) {
            throw new ResourceNotFoundException("BusinessUnit not found with id: " + buId);
        }
    }

    private void validateReferences(Long mrBy, Long itemStoreId, Long supplierId) {
        if (mrBy != null && !employeeRepository.existsById(mrBy)) {
            throw new ResourceNotFoundException("Employee (Received By) not found with id: " + mrBy);
        }
        if (itemStoreId != null && !itemStoreRepository.existsById(itemStoreId)) {
            throw new ResourceNotFoundException("Item Store not found with id: " + itemStoreId);
        }
        if (supplierId != null && !afmSupplierInfoRepository.existsById(supplierId)) {
            throw new ResourceNotFoundException("Supplier not found with id: " + supplierId);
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

    private String formatEmployee(Employee e) {
        if (e == null) return null;
        String code = e.getEmployeeCode() != null ? e.getEmployeeCode().trim() : "";
        String name = e.getEmployeeName() != null ? e.getEmployeeName().trim() : "";
        if (!code.isEmpty() && !name.isEmpty()) {
            return code + ": " + name;
        }
        return !name.isEmpty() ? name : (!code.isEmpty() ? code : String.valueOf(e.getId()));
    }

    private String formatStore(ItemStore s) {
        if (s == null) return null;
        String code = s.getStoreCode() != null ? s.getStoreCode().trim() : "";
        String name = s.getStoreName() != null ? s.getStoreName().trim() : "";
        if (!code.isEmpty() && !name.isEmpty()) {
            return name + " (" + code + ")";
        }
        return !name.isEmpty() ? name : code;
    }

    private String formatSupplier(AfmSupplierInfo sup) {
        if (sup == null) return null;
        String name = sup.getSupplierName() != null ? sup.getSupplierName().trim() : "";
        String code = sup.getSupplierCode() != null ? sup.getSupplierCode().trim() : "";
        if (!name.isEmpty() && !code.isEmpty()) {
            return name + " (" + code + ")";
        }
        return !name.isEmpty() ? name : code;
    }

    private String formatItem(ItemMaster item) {
        if (item == null) return null;
        String name = item.getItemName() != null ? item.getItemName().trim() : "";
        String code = item.getItemCode() != null ? item.getItemCode().trim() : "";
        if (!name.isEmpty() && !code.isEmpty()) {
            return name + " (" + code + ")";
        }
        return !name.isEmpty() ? name : code;
    }

    private List<PurchaseMrrDtlsDto> mapItemsToDto(Long purchaseMrrId) {
        List<PurchaseMrrDtls> dtlsList =
                purchaseMrrDtlsRepository.findByPurchaseMrrIdOrderByIdAsc(purchaseMrrId);
        List<PurchaseMrrDtlsDto> result = new ArrayList<>();
        for (PurchaseMrrDtls d : dtlsList) {
            Optional<ItemMaster> itemOpt = d.getItemId() != null
                    ? itemMasterRepository.findById(d.getItemId())
                    : Optional.empty();
            String itemName = itemOpt.map(this::formatItem).orElse(null);
            Integer isAssetItem = itemOpt.map(ItemMaster::getIsAssetItem).orElse(null);
            String uomName = d.getItemUomId() != null
                    ? itemUomRepository.findById(d.getItemUomId()).map(ItemUom::getUnitName).orElse(null)
                    : null;

            BigDecimal poQty = null;
            BigDecimal availableQty = null;
            String itemPoNo = null;
            if (d.getPurchaseOrderDtlsId() != null) {
                Optional<PurchaseOrderDtls> poDtlsOpt = purchaseOrderDtlsRepository.findById(d.getPurchaseOrderDtlsId());
                if (poDtlsOpt.isPresent()) {
                    PurchaseOrderDtls poDtls = poDtlsOpt.get();
                    poQty = poDtls.getQty() != null ? poDtls.getQty() : BigDecimal.ZERO;
                    BigDecimal otherReceived = purchaseMrrDtlsRepository
                            .sumReceivedQtyByPurchaseOrderDtlsIdExcluding(poDtls.getId(), d.getId());
                    if (otherReceived == null) otherReceived = BigDecimal.ZERO;
                    availableQty = poQty.subtract(otherReceived).max(BigDecimal.ZERO);
                    if (poDtls.getPurchaseOrderId() != null) {
                        itemPoNo = purchaseOrderRepository.findById(poDtls.getPurchaseOrderId())
                                .map(PurchaseOrder::getPoNo)
                                .orElse(null);
                    }
                }
            }

            List<PurchaseMrrSpecDtls> specs =
                    purchaseMrrSpecDtlsRepository.findByPurchaseMrrDtlsIdOrderBySlNoAscIdAsc(d.getId());
            List<PurchaseMrrSpecDtlsDto> specDtos = specs.stream().map(s -> {
                String specItemName = s.getItemId() != null
                        ? itemMasterRepository.findById(s.getItemId()).map(ItemMaster::getItemName).orElse(null)
                        : null;
                String specName = s.getItemSpecId() != null
                        ? itemSpecificationRepository.findById(s.getItemSpecId()).map(ItemSpecification::getSpecName).orElse(null)
                        : null;
                return PurchaseMrrSpecDtlsDto.builder()
                        .id(s.getId())
                        .purchaseMrrDtlsId(s.getPurchaseMrrDtlsId())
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

            result.add(PurchaseMrrDtlsDto.builder()
                    .id(d.getId())
                    .purchaseMrrId(d.getPurchaseMrrId())
                    .purchaseOrderDtlsId(d.getPurchaseOrderDtlsId())
                    .purchaseOrderNo(itemPoNo)
                    .itemId(d.getItemId())
                    .itemName(itemName)
                    .isAssetItem(isAssetItem)
                    .itemSpecification(d.getItemSpecification())
                    .itemUomId(d.getItemUomId())
                    .itemUomName(uomName)
                    .qty(d.getQty())
                    .balanceQty(d.getBalanceQty())
                    .poQty(poQty)
                    .availableQty(availableQty)
                    .price(d.getPrice())
                    .totalPrice(d.getTotalPrice())
                    .status(d.getStatus())
                    .specDtls(specDtos)
                    .build());
        }
        return result;
    }

    private PurchaseMrrResponseDto toResponse(PurchaseMrr entity) {
        String groupName = entity.getBgId() != null
                ? businessGroupRepository.findById(entity.getBgId()).map(BusinessGroup::getGroupName).orElse(null)
                : null;
        String buName = entity.getBuId() != null
                ? businessUnitRepository.findById(entity.getBuId()).map(BusinessUnit::getBusinessUnit).orElse(null)
                : null;
        String mrByName = entity.getMrBy() != null
                ? employeeRepository.findById(entity.getMrBy()).map(this::formatEmployee).orElse(null)
                : null;
        String storeName = entity.getItemStoreId() != null
                ? itemStoreRepository.findById(entity.getItemStoreId()).map(this::formatStore).orElse(null)
                : null;
        String supplierName = entity.getSupplierId() != null
                ? afmSupplierInfoRepository.findById(entity.getSupplierId()).map(this::formatSupplier).orElse(null)
                : null;
        String poNo = entity.getPoNo();
        if ((poNo == null || poNo.isBlank()) && entity.getPurchaseOrderId() != null) {
            poNo = purchaseOrderRepository.findById(entity.getPurchaseOrderId())
                    .map(PurchaseOrder::getPoNo)
                    .orElse(null);
        }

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

        return PurchaseMrrResponseDto.builder()
                .id(entity.getId())
                .bgId(entity.getBgId())
                .groupName(groupName)
                .buId(entity.getBuId())
                .businessUnitName(buName)
                .mrDate(entity.getMrDate())
                .mrNo(entity.getMrNo())
                .mrBy(entity.getMrBy())
                .mrByName(mrByName)
                .referenceType(entity.getReferenceType())
                .purchaseOrderId(entity.getPurchaseOrderId())
                .poNo(poNo)
                .itemStoreId(entity.getItemStoreId())
                .itemStoreName(storeName)
                .rack(entity.getRack())
                .bin(entity.getBin())
                .supplierId(entity.getSupplierId())
                .supplierName(supplierName)
                .supplierAddress(entity.getSupplierAddress())
                .challanNo(entity.getChallanNo())
                .challanDate(entity.getChallanDate())
                .gatePassNo(entity.getGatePassNo())
                .gatePassDate(entity.getGatePassDate())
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
