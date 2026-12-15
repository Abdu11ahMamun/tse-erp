package com.tse.erp.module.asset.service;

import com.tse.erp.module.accounting.repository.AfmSupplierInfoRepository;
import com.tse.erp.module.admin.entity.BusinessGroup;
import com.tse.erp.module.admin.entity.BusinessUnit;
import com.tse.erp.module.admin.repository.BusinessGroupRepository;
import com.tse.erp.module.admin.repository.BusinessUnitRepository;
import com.tse.erp.module.asset.dto.AssetBookItemSpecDto;
import com.tse.erp.module.asset.dto.AssetBookRegisterDto;
import com.tse.erp.module.asset.entity.AssetBookItemSpec;
import com.tse.erp.module.asset.entity.AssetBookRegister;
import com.tse.erp.module.asset.entity.AssetItem;
import com.tse.erp.module.asset.entity.AssetLookupValue;
import com.tse.erp.module.asset.repository.AssetAllocationHistoryRepository;
import com.tse.erp.module.asset.repository.AssetBookItemSpecRepository;
import com.tse.erp.module.asset.repository.AssetBookRegisterRepository;
import com.tse.erp.module.asset.repository.AssetItemRepository;
import com.tse.erp.module.asset.repository.AssetLocationRepository;
import com.tse.erp.module.asset.repository.AssetLookupValueRepository;
import com.tse.erp.module.asset.repository.AssetRemarksHistoryRepository;
import com.tse.erp.module.asset.repository.DepriCategoryRepository;
import com.tse.erp.exception.DuplicateResourceException;
import com.tse.erp.module.item.entity.ItemMaster;
import com.tse.erp.module.item.repository.ItemMasterRepository;
import com.tse.erp.module.item.repository.ItemSpecificationRepository;
import com.tse.erp.module.asset.service.impl.AssetBookRegisterServiceImpl;
import com.tse.erp.module.hr.repository.DepartmentRepository;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.item.repository.ItemStoreRepository;
import com.tse.erp.module.purchase.entity.PurchaseMrr;
import com.tse.erp.module.purchase.entity.PurchaseMrrDtls;
import com.tse.erp.module.purchase.entity.PurchaseMrrSpecDtls;
import com.tse.erp.module.purchase.repository.PurchaseMrrDtlsRepository;
import com.tse.erp.module.purchase.repository.PurchaseMrrRepository;
import com.tse.erp.module.purchase.repository.PurchaseMrrSpecDtlsRepository;
import com.tse.erp.module.purchase.repository.PurchaseOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssetBookRegisterServiceTest {

    @Mock
    private AssetBookRegisterRepository repository;
    @Mock
    private BusinessGroupRepository businessGroupRepository;
    @Mock
    private BusinessUnitRepository businessUnitRepository;
    @Mock
    private AssetItemRepository assetItemRepository;
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private AfmSupplierInfoRepository afmSupplierInfoRepository;
    @Mock
    private DepriCategoryRepository depriCategoryRepository;
    @Mock
    private AssetBookItemSpecRepository assetBookItemSpecRepository;
    @Mock
    private AssetLookupValueRepository assetLookupValueRepository;
    @Mock
    private ItemMasterRepository itemMasterRepository;
    @Mock
    private ItemSpecificationRepository itemSpecificationRepository;
    @Mock
    private AssetAllocationHistoryRepository assetAllocationHistoryRepository;
    @Mock
    private AssetRemarksHistoryRepository assetRemarksHistoryRepository;
    @Mock
    private AssetLocationRepository assetLocationRepository;
    @Mock
    private ItemStoreRepository itemStoreRepository;
    @Mock
    private PurchaseMrrRepository purchaseMrrRepository;
    @Mock
    private PurchaseMrrDtlsRepository purchaseMrrDtlsRepository;
    @Mock
    private PurchaseMrrSpecDtlsRepository purchaseMrrSpecDtlsRepository;
    @Mock
    private PurchaseOrderRepository purchaseOrderRepository;

    @InjectMocks
    private AssetBookRegisterServiceImpl service;

    private BusinessUnit bu;
    private BusinessGroup bg;

    @BeforeEach
    void setUp() {
        bg = BusinessGroup.builder().id(1L).groupName("TSE Group").build();
        bu = BusinessUnit.builder().id(1L).bgId(1L).businessUnit("BU 1").build();
    }

    @Test
    void createAssetBookRegister_withItemSpecifications_savesSpecsCorrectly() {
        when(businessUnitRepository.findById(1L)).thenReturn(Optional.of(bu));
        when(businessGroupRepository.existsById(1L)).thenReturn(true);
        when(assetItemRepository.existsById(5L)).thenReturn(true);
        when(repository.findByBuIdAndAssetNoIgnoreCase(1L, "AST-001")).thenReturn(Collections.emptyList());

        AssetBookRegister savedRegister = AssetBookRegister.builder()
                .id(100L)
                .bgId(1L)
                .buId(1L)
                .assetItemId(5L)
                .assetNo("AST-001")
                .isSetItem(1)
                .build();
        when(repository.save(any(AssetBookRegister.class))).thenReturn(savedRegister);

        AssetBookItemSpecDto spec1 = AssetBookItemSpecDto.builder()
                .slNo(1)
                .assetItemId(11L)
                .itemSpecId(17L)
                .itemSpecValue("Apple")
                .isRequired(1)
                .build();

        AssetBookItemSpecDto spec2 = AssetBookItemSpecDto.builder()
                .slNo(2)
                .assetItemId(12L)
                .itemSpecId(16L)
                .itemSpecValue("Sony")
                .isRequired(1)
                .build();

        AssetBookRegisterDto dto = AssetBookRegisterDto.builder()
                .bgId(1L)
                .buId(1L)
                .assetItemId(5L)
                .assetNo("AST-001")
                .isSetItem(1)
                .itemSpecifications(List.of(spec1, spec2))
                .build();

        service.createAssetBookRegister(dto);

        verify(assetBookItemSpecRepository).deleteByAssetBookId(100L);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<AssetBookItemSpec>> captor = ArgumentCaptor.forClass(List.class);
        verify(assetBookItemSpecRepository).saveAll(captor.capture());

        List<AssetBookItemSpec> savedSpecs = captor.getValue();
        assertThat(savedSpecs).hasSize(2);

        AssetBookItemSpec saved1 = savedSpecs.get(0);
        assertThat(saved1.getAssetBookId()).isEqualTo(100L);
        assertThat(saved1.getSlNo()).isEqualTo(1);
        assertThat(saved1.getAssetItemId()).isEqualTo(11L);
        assertThat(saved1.getItemSpecId()).isEqualTo(17L);
        assertThat(saved1.getItemSpecValue()).isEqualTo("Apple");
        assertThat(saved1.getIsRequired()).isEqualTo(1);

        AssetBookItemSpec saved2 = savedSpecs.get(1);
        assertThat(saved2.getAssetBookId()).isEqualTo(100L);
        assertThat(saved2.getSlNo()).isEqualTo(2);
        assertThat(saved2.getAssetItemId()).isEqualTo(12L);
        assertThat(saved2.getItemSpecId()).isEqualTo(16L);
        assertThat(saved2.getItemSpecValue()).isEqualTo("Sony");
        assertThat(saved2.getIsRequired()).isEqualTo(1);
    }

    @Test
    void getAssetBookRegisterById_retrievesItemSpecifications() {
        AssetBookRegister register = AssetBookRegister.builder()
                .id(100L)
                .bgId(1L)
                .buId(1L)
                .assetItemId(5L)
                .assetNo("AST-001")
                .isSetItem(1)
                .build();
        when(repository.findById(100L)).thenReturn(Optional.of(register));

        AssetBookItemSpec specRow = AssetBookItemSpec.builder()
                .id(1L)
                .assetBookId(100L)
                .slNo(1)
                .assetItemId(11L)
                .itemSpecId(17L)
                .itemSpecValue("Apple")
                .isRequired(1)
                .build();
        when(assetBookItemSpecRepository.findByAssetBookIdOrderBySlNoAscIdAsc(100L))
                .thenReturn(List.of(specRow));

        AssetItem childItem = AssetItem.builder().id(11L).itemName("Charger").build();
        when(assetItemRepository.findById(11L)).thenReturn(Optional.of(childItem));

        AssetLookupValue lookupVal = AssetLookupValue.builder().id(17L).value("Brand").build();
        when(assetLookupValueRepository.findById(17L)).thenReturn(Optional.of(lookupVal));

        AssetBookRegisterDto result = service.getAssetBookRegisterById(100L);

        assertThat(result).isNotNull();
        assertThat(result.getItemSpecifications()).hasSize(1);
        AssetBookItemSpecDto resSpec = result.getItemSpecifications().get(0);
        assertThat(resSpec.getAssetItemId()).isEqualTo(11L);
        assertThat(resSpec.getAssetItemName()).isEqualTo("Charger");
        assertThat(resSpec.getItemSpecId()).isEqualTo(17L);
        assertThat(resSpec.getItemSpecName()).isEqualTo("Brand");
        assertThat(resSpec.getItemSpecValue()).isEqualTo("Apple");
        assertThat(resSpec.getIsRequired()).isEqualTo(1);
    }

    @Test
    void createAssetBookRegistersFromMrr_populatesAllocationWarrantyGuaranteeAndSpecs() {
        LocalDate mrDate = LocalDate.of(2026, 12, 12);
        PurchaseMrr mrr = PurchaseMrr.builder()
                .id(3L)
                .bgId(1L)
                .buId(1L)
                .mrNo("MR-00003")
                .mrDate(mrDate)
                .purchaseOrderId(8L)
                .poNo("PO-00002")
                .itemStoreId(2L)
                .supplierId(1L)
                .challanNo("CH001")
                .build();
        when(purchaseMrrRepository.findById(3L)).thenReturn(Optional.of(mrr));
        when(repository.existsByPurchaseMrrId(3L)).thenReturn(false);

        PurchaseMrrDtls assetLine = PurchaseMrrDtls.builder()
                .id(5L)
                .bgId(1L)
                .buId(1L)
                .purchaseMrrId(3L)
                .itemId(5L)
                .qty(new BigDecimal("2.0000"))
                .price(new BigDecimal("85000.0000"))
                .build();
        PurchaseMrrDtls nonAssetLine = PurchaseMrrDtls.builder()
                .id(6L)
                .bgId(1L)
                .buId(1L)
                .purchaseMrrId(3L)
                .itemId(12L)
                .qty(new BigDecimal("1.0000"))
                .price(new BigDecimal("90.0000"))
                .build();
        when(purchaseMrrDtlsRepository.findByPurchaseMrrIdOrderByIdAsc(3L))
                .thenReturn(List.of(assetLine, nonAssetLine));

        ItemMaster laptop = ItemMaster.builder()
                .id(5L)
                .itemName("Laptop")
                .isAssetItem(1)
                .isSetItem(0)
                .assetNoPreFix("LTP")
                .assetOwnerId(3L)
                .depriciationMethodId(1L)
                .depreciationFrequency("Yearly")
                .usefulLife(15)
                .build();
        ItemMaster tissue = ItemMaster.builder()
                .id(12L)
                .itemName("Tissue Box")
                .isAssetItem(0)
                .build();
        when(itemMasterRepository.findById(5L)).thenReturn(Optional.of(laptop));
        when(itemMasterRepository.findById(12L)).thenReturn(Optional.of(tissue));
        when(depriCategoryRepository.existsById(1L)).thenReturn(true);
        when(departmentRepository.existsById(3L)).thenReturn(true);

        PurchaseMrrSpecDtls warSpec = PurchaseMrrSpecDtls.builder()
                .id(67L)
                .purchaseMrrDtlsId(5L)
                .slNo(1)
                .itemId(2L)
                .itemSpecId(3L)
                .itemSpecValue("15 Gb")
                .isWarGuarApplicable("Warranty")
                .warGuarDetails("2 years")
                .warGuarNoOfDays(730)
                .build();
        PurchaseMrrSpecDtls guarSpec = PurchaseMrrSpecDtls.builder()
                .id(69L)
                .purchaseMrrDtlsId(5L)
                .slNo(2)
                .itemId(2L)
                .itemSpecId(4L)
                .itemSpecValue("2TB")
                .isWarGuarApplicable("Guarantee")
                .warGuarDetails("Replaceable")
                .warGuarNoOfDays(90)
                .build();
        when(purchaseMrrSpecDtlsRepository.findByPurchaseMrrDtlsIdOrderBySlNoAscIdAsc(5L))
                .thenReturn(List.of(warSpec, guarSpec));
        when(repository.findByBuIdOrderByIdDesc(1L)).thenReturn(List.of(
                AssetBookRegister.builder().id(10L).buId(1L).assetItemId(5L).assetNo("LTP001").build(),
                AssetBookRegister.builder().id(11L).buId(1L).assetItemId(5L).assetNo("LTP002").build()
        ));
        when(repository.findByBuIdAndAssetNoIgnoreCase(eq(1L), any())).thenReturn(Collections.emptyList());

        final long[] nextId = {100L};
        when(repository.save(any(AssetBookRegister.class))).thenAnswer(inv -> {
            AssetBookRegister arg = inv.getArgument(0);
            arg.setId(nextId[0]++);
            return arg;
        });

        List<AssetBookRegisterDto> created = service.createAssetBookRegistersFromMrr(3L);

        assertThat(created).hasSize(2);
        assertThat(created.get(0).getAssetNo()).isEqualTo("LTP003");
        assertThat(created.get(1).getAssetNo()).isEqualTo("LTP004");

        ArgumentCaptor<AssetBookRegister> captor = ArgumentCaptor.forClass(AssetBookRegister.class);
        verify(repository, times(2)).save(captor.capture());
        AssetBookRegister savedFirst = captor.getAllValues().get(0);
        assertThat(savedFirst.getAllocationType()).isEqualTo("Store Based");
        assertThat(savedFirst.getAllocationRefId()).isEqualTo(2L);
        assertThat(savedFirst.getUsageStatus()).isEqualTo("Idle");
        assertThat(savedFirst.getAssetCondition()).isEqualTo("New");
        assertThat(savedFirst.getAssetStatus()).isEqualTo("In Stock");
        assertThat(savedFirst.getAllocationDate()).isEqualTo(mrDate);

        assertThat(savedFirst.getWarCoverage()).isEqualTo("Yes");
        assertThat(savedFirst.getWarProviderType()).isEqualTo("Supplier");
        assertThat(savedFirst.getWarProviderSupplierId()).isEqualTo(1L);
        assertThat(savedFirst.getWarRefNo()).isEqualTo("CH001");
        assertThat(savedFirst.getWarStatus()).isEqualTo("Active");

        assertThat(savedFirst.getGuarCoverage()).isEqualTo("Yes");
        assertThat(savedFirst.getGuarProviderType()).isEqualTo("Supplier");
        assertThat(savedFirst.getGuarProviderSupplierId()).isEqualTo(1L);
        assertThat(savedFirst.getGuarRefNo()).isEqualTo("CH001");
        assertThat(savedFirst.getGuarStatus()).isEqualTo("Active");

        verify(assetBookItemSpecRepository, times(2)).saveAll(any());
    }

    @Test
    void createAssetBookRegistersFromMrr_throwsWhenAlreadyRegistered() {
        PurchaseMrr mrr = PurchaseMrr.builder().id(3L).mrNo("MR-00003").build();
        when(purchaseMrrRepository.findById(3L)).thenReturn(Optional.of(mrr));
        when(repository.existsByPurchaseMrrId(3L)).thenReturn(true);

        assertThatThrownBy(() -> service.createAssetBookRegistersFromMrr(3L))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("MR-00003");
    }
}
