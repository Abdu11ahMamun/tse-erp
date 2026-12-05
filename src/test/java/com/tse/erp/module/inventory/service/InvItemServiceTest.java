package com.tse.erp.module.inventory.service;

import com.tse.erp.exception.DuplicateResourceException;
import com.tse.erp.exception.ResourceNotFoundException;
import com.tse.erp.module.admin.entity.BusinessGroup;
import com.tse.erp.module.admin.entity.BusinessUnit;
import com.tse.erp.module.admin.repository.BusinessGroupRepository;
import com.tse.erp.module.admin.repository.BusinessUnitRepository;
import com.tse.erp.module.admin.repository.UserRepository;
import com.tse.erp.module.item.entity.ItemBrand;
import com.tse.erp.module.item.entity.ItemCategory;
import com.tse.erp.module.item.entity.ItemStore;
import com.tse.erp.module.item.entity.ItemUom;
import com.tse.erp.module.item.repository.ItemBrandRepository;
import com.tse.erp.module.item.repository.ItemCategoryRepository;
import com.tse.erp.module.item.repository.ItemStoreRepository;
import com.tse.erp.module.item.repository.ItemUomRepository;
import com.tse.erp.module.hr.repository.EmployeeRepository;
import com.tse.erp.module.inventory.dto.InvItemRequestDto;
import com.tse.erp.module.inventory.dto.InvItemResponseDto;
import com.tse.erp.module.inventory.entity.*;
import com.tse.erp.module.inventory.repository.*;
import com.tse.erp.module.inventory.service.impl.InvItemServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InvItemServiceTest {

    @Mock
    private InvItemRepository itemRepository;
    @Mock
    private ItemCategoryRepository itemCategoryRepository;
    @Mock
    private ItemBrandRepository itemBrandRepository;
    @Mock
    private ItemUomRepository itemUomRepository;
    @Mock
    private ItemStoreRepository itemStoreRepository;
    @Mock
    private BusinessGroupRepository businessGroupRepository;
    @Mock
    private BusinessUnitRepository businessUnitRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private InvItemServiceImpl itemService;

    private BusinessGroup businessGroup;
    private BusinessUnit businessUnit;
    private ItemCategory category;
    private ItemBrand brand;
    private ItemUom uom;
    private ItemStore store;

    @BeforeEach
    void setUp() {
        businessGroup = BusinessGroup.builder().id(1L).groupName("TSE Group").build();
        businessGroup.setStatus(1);

        businessUnit = BusinessUnit.builder().id(10L).bgId(1L).businessUnit("TSE Textiles").build();
        businessUnit.setStatus(1);

        category = ItemCategory.builder().id(20L).buId(10L).categoryName("Fabrics").categoryCode("CAT-00001").build();
        brand = ItemBrand.builder().id(30L).buId(10L).brandName("CottonCo").brandCode("BRD-00001").build();
        uom = ItemUom.builder().id(40L).buId(10L).unitName("Meter").build();
        store = ItemStore.builder().id(50L).buId(10L).storeName("Central Store").storeCode("STR-00001").build();
    }

    @Test
    void createItem_success_withGeneratedCode() {
        when(businessGroupRepository.findById(1L)).thenReturn(Optional.of(businessGroup));
        when(businessUnitRepository.findById(10L)).thenReturn(Optional.of(businessUnit));
        when(itemRepository.existsByBuIdAndItemNameIgnoreCase(10L, "Cotton Fabric")).thenReturn(false);
        when(itemRepository.countByBuId(10L)).thenReturn(0L);
        when(itemRepository.existsByBuIdAndItemCodeIgnoreCase(10L, "ITEM-00001")).thenReturn(false);

        when(itemCategoryRepository.findById(20L)).thenReturn(Optional.of(category));
        when(itemBrandRepository.findById(30L)).thenReturn(Optional.of(brand));
        when(itemUomRepository.findById(40L)).thenReturn(Optional.of(uom));
        when(itemStoreRepository.findById(50L)).thenReturn(Optional.of(store));

        InvItem saved = InvItem.builder()
                .id(100L)
                .bgId(1L)
                .buId(10L)
                .itemName("Cotton Fabric")
                .itemCode("ITEM-00001")
                .categoryId(20L)
                .brandId(30L)
                .uomId(40L)
                .storeId("50")
                .isWarrantyApplicable(0)
                .build();
        saved.setStatus(1);
        when(itemRepository.save(any(InvItem.class))).thenReturn(saved);

        InvItemRequestDto request = InvItemRequestDto.builder()
                .bgId(1L)
                .buId(10L)
                .itemName("Cotton Fabric")
                .categoryId(20L)
                .brandId(30L)
                .uomId(40L)
                .storeId("50")
                .isWarrantyApplicable(0)
                .status(1)
                .build();

        InvItemResponseDto response = itemService.createItem(request);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getItemName()).isEqualTo("Cotton Fabric");
        assertThat(response.getItemCode()).isEqualTo("ITEM-00001");
        assertThat(response.getCategoryName()).isEqualTo("Fabrics");
        assertThat(response.getBrandName()).isEqualTo("CottonCo");
        assertThat(response.getUomName()).isEqualTo("Meter");
        assertThat(response.getStoreName()).isEqualTo("Central Store");
    }

    @Test
    void createItem_duplicateName_throwsException() {
        when(businessGroupRepository.findById(1L)).thenReturn(Optional.of(businessGroup));
        when(businessUnitRepository.findById(10L)).thenReturn(Optional.of(businessUnit));
        when(itemRepository.existsByBuIdAndItemNameIgnoreCase(10L, "Cotton Fabric")).thenReturn(true);

        InvItemRequestDto request = InvItemRequestDto.builder()
                .bgId(1L)
                .buId(10L)
                .itemName("Cotton Fabric")
                .build();

        assertThatThrownBy(() -> itemService.createItem(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void createItem_duplicateCode_throwsException() {
        when(businessGroupRepository.findById(1L)).thenReturn(Optional.of(businessGroup));
        when(businessUnitRepository.findById(10L)).thenReturn(Optional.of(businessUnit));
        when(itemRepository.existsByBuIdAndItemNameIgnoreCase(10L, "Linen Fabric")).thenReturn(false);
        when(itemRepository.existsByBuIdAndItemCodeIgnoreCase(10L, "CUSTOM-01")).thenReturn(true);

        InvItemRequestDto request = InvItemRequestDto.builder()
                .bgId(1L)
                .buId(10L)
                .itemName("Linen Fabric")
                .itemCode("CUSTOM-01")
                .build();

        assertThatThrownBy(() -> itemService.createItem(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void updateItem_success() {
        InvItem existing = InvItem.builder()
                .id(100L)
                .bgId(1L)
                .buId(10L)
                .itemName("Old Fabric")
                .itemCode("ITEM-00001")
                .build();
        existing.setStatus(1);

        when(itemRepository.findById(100L)).thenReturn(Optional.of(existing));
        when(businessGroupRepository.findById(1L)).thenReturn(Optional.of(businessGroup));
        when(businessUnitRepository.findById(10L)).thenReturn(Optional.of(businessUnit));
        when(itemRepository.findByBuIdAndItemNameIgnoreCase(10L, "Updated Fabric")).thenReturn(Optional.empty());
        when(itemRepository.findByBuIdAndItemCodeIgnoreCase(10L, "ITEM-00001")).thenReturn(Optional.of(existing));
        when(itemRepository.save(any(InvItem.class))).thenReturn(existing);

        InvItemRequestDto request = InvItemRequestDto.builder()
                .bgId(1L)
                .buId(10L)
                .itemName("Updated Fabric")
                .itemCode("ITEM-00001")
                .status(1)
                .build();

        InvItemResponseDto response = itemService.updateItem(100L, request);

        assertThat(response.getItemName()).isEqualTo("Updated Fabric");
        verify(itemRepository).save(existing);
    }

    @Test
    void deleteItem_success() {
        InvItem existing = InvItem.builder().id(100L).build();
        when(itemRepository.findById(100L)).thenReturn(Optional.of(existing));

        itemService.deleteItem(100L);

        verify(itemRepository).delete(existing);
    }

    @Test
    void getItemById_notFound_throwsException() {
        when(itemRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> itemService.getItemById(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

