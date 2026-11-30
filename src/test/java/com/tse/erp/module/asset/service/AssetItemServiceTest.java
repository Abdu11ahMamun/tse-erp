package com.tse.erp.module.asset.service;

import com.tse.erp.exception.BadRequestException;
import com.tse.erp.module.admin.entity.BusinessGroup;
import com.tse.erp.module.admin.entity.BusinessUnit;
import com.tse.erp.module.admin.repository.BusinessGroupRepository;
import com.tse.erp.module.admin.repository.BusinessUnitRepository;
import com.tse.erp.module.asset.entity.AssetGroup;
import com.tse.erp.module.asset.entity.AssetItem;
import com.tse.erp.module.asset.entity.AssetUom;
import com.tse.erp.module.asset.entity.DepriCategory;
import com.tse.erp.module.asset.repository.AssetGroupRepository;
import com.tse.erp.module.asset.repository.AssetItemRepository;
import com.tse.erp.module.asset.repository.AssetItemSetRepository;
import com.tse.erp.module.asset.repository.AssetItemSpecRepository;
import com.tse.erp.module.asset.repository.AssetUomRepository;
import com.tse.erp.module.asset.repository.DepriCategoryRepository;
import com.tse.erp.module.asset.service.impl.AssetItemServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AssetItemServiceTest {

    @Mock
    private AssetItemRepository assetItemRepository;
    @Mock
    private AssetItemSetRepository assetItemSetRepository;
    @Mock
    private AssetItemSpecRepository assetItemSpecRepository;
    @Mock
    private BusinessGroupRepository businessGroupRepository;
    @Mock
    private BusinessUnitRepository businessUnitRepository;
    @Mock
    private AssetGroupRepository assetGroupRepository;
    @Mock
    private DepriCategoryRepository depriCategoryRepository;
    @Mock
    private AssetUomRepository assetUomRepository;

    @InjectMocks
    private AssetItemServiceImpl assetItemService;

    private BusinessGroup bg;
    private BusinessUnit bu;
    private AssetGroup group;
    private DepriCategory category;
    private AssetUom uom;

    @BeforeEach
    void setUp() {
        bg = BusinessGroup.builder().id(1L).groupName("BG").build();
        bu = BusinessUnit.builder().id(10L).bgId(1L).businessUnit("BU").build();
        group = AssetGroup.builder().id(100L).buId(10L).build();
        group.setStatus(1);
        category = DepriCategory.builder().id(200L).buId(10L).build();
        category.setStatus(1);
        uom = AssetUom.builder().id(300L).buId(10L).build();
        uom.setStatus(1);
    }

    private void mockValidReferences() {
        when(businessGroupRepository.findById(1L)).thenReturn(Optional.of(bg));
        when(businessUnitRepository.findById(10L)).thenReturn(Optional.of(bu));
        when(assetGroupRepository.findById(100L)).thenReturn(Optional.of(group));
        when(depriCategoryRepository.findById(200L)).thenReturn(Optional.of(category));
        when(assetUomRepository.findById(300L)).thenReturn(Optional.of(uom));
    }

    @Test
    void createAssetItem_withPiece_savesSuccessfully() {
        mockValidReferences();
        when(assetItemRepository.findByItemGroupIdAndItemNameIgnoreCase(100L, "Laptop"))
                .thenReturn(Collections.emptyList());
        when(assetItemRepository.save(any(AssetItem.class))).thenAnswer(inv -> {
            AssetItem a = inv.getArgument(0);
            a.setId(77L);
            return a;
        });
        when(assetItemSetRepository.save(any(com.tse.erp.module.asset.entity.AssetItemSet.class))).thenAnswer(inv -> inv.getArgument(0));

        AssetItem item = AssetItem.builder()
                .bgId(1L)
                .buId(10L)
                .itemName("Laptop")
                .itemGroupId(100L)
                .assetDepriCatId(200L)
                .uomId(300L)
                .itemPieceOrSet("Piece")
                .build();
        item.setStatus(1);

        AssetItem result = assetItemService.createAssetItem(item);

        assertThat(result.getItemPieceOrSet()).isEqualTo("Piece");
        assertThat(result.getItemSets()).hasSize(1);
        com.tse.erp.module.asset.entity.AssetItemSet autoSet = result.getItemSets().get(0);
        assertThat(autoSet.getAssetItemId()).isEqualTo(77L);
        assertThat(autoSet.getItemId()).isEqualTo(77L);
        assertThat(autoSet.getBgId()).isEqualTo(1L);
        assertThat(autoSet.getBuId()).isEqualTo(10L);
        assertThat(autoSet.getSortOrder()).isEqualTo(java.math.BigDecimal.ONE);
        verify(assetItemRepository).save(any(AssetItem.class));
        verify(assetItemSetRepository).save(any(com.tse.erp.module.asset.entity.AssetItemSet.class));
    }

    @Test
    void createAssetItem_withSet_savesSuccessfully() {
        mockValidReferences();
        when(assetItemRepository.findByItemGroupIdAndItemNameIgnoreCase(100L, "Sofa Set"))
                .thenReturn(Collections.emptyList());
        when(assetItemRepository.save(any(AssetItem.class))).thenAnswer(inv -> inv.getArgument(0));

        AssetItem item = AssetItem.builder()
                .bgId(1L)
                .buId(10L)
                .itemName("Sofa Set")
                .itemGroupId(100L)
                .assetDepriCatId(200L)
                .uomId(300L)
                .itemPieceOrSet("Set")
                .build();
        item.setStatus(1);

        AssetItem result = assetItemService.createAssetItem(item);

        assertThat(result.getItemPieceOrSet()).isEqualTo("Set");
    }

    @Test
    void createAssetItem_withNullPieceOrSet_defaultsToPiece() {
        mockValidReferences();
        when(assetItemRepository.findByItemGroupIdAndItemNameIgnoreCase(100L, "Monitor"))
                .thenReturn(Collections.emptyList());
        when(assetItemRepository.save(any(AssetItem.class))).thenAnswer(inv -> inv.getArgument(0));
        when(assetItemSetRepository.save(any(com.tse.erp.module.asset.entity.AssetItemSet.class))).thenAnswer(inv -> inv.getArgument(0));

        AssetItem item = AssetItem.builder()
                .bgId(1L)
                .buId(10L)
                .itemName("Monitor")
                .itemGroupId(100L)
                .assetDepriCatId(200L)
                .uomId(300L)
                .itemPieceOrSet(null)
                .build();
        item.setStatus(1);

        AssetItem result = assetItemService.createAssetItem(item);

        assertThat(result.getItemPieceOrSet()).isEqualTo("Piece");
    }

    @Test
    void createAssetItem_withInvalidPieceOrSet_throwsBadRequestException() {
        mockValidReferences();

        AssetItem item = AssetItem.builder()
                .bgId(1L)
                .buId(10L)
                .itemName("Monitor")
                .itemGroupId(100L)
                .assetDepriCatId(200L)
                .uomId(300L)
                .itemPieceOrSet("InvalidValue")
                .build();

        assertThatThrownBy(() -> assetItemService.createAssetItem(item))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Item Piece or Set must be either 'Piece' or 'Set'");
    }

    @Test
    void updateAssetItem_updatesPieceOrSetSuccessfully() {
        mockValidReferences();
        AssetItem existing = AssetItem.builder()
                .id(50L)
                .bgId(1L)
                .buId(10L)
                .itemName("Dining Table")
                .itemGroupId(100L)
                .assetDepriCatId(200L)
                .uomId(300L)
                .itemPieceOrSet("Piece")
                .build();
        existing.setStatus(1);

        when(assetItemRepository.findById(50L)).thenReturn(Optional.of(existing));
        when(assetItemSetRepository.findByAssetItemIdOrderBySortOrderAscIdAsc(any())).thenReturn(Collections.emptyList());
        when(assetItemSetRepository.findByItemIdOrderBySortOrderAscIdAsc(any())).thenReturn(Collections.emptyList());
        when(assetItemRepository.findByItemGroupIdAndItemNameIgnoreCase(100L, "Dining Table"))
                .thenReturn(Collections.singletonList(existing));
        when(assetItemRepository.save(any(AssetItem.class))).thenAnswer(inv -> inv.getArgument(0));

        AssetItem updateReq = AssetItem.builder()
                .bgId(1L)
                .buId(10L)
                .itemName("Dining Table")
                .itemGroupId(100L)
                .assetDepriCatId(200L)
                .uomId(300L)
                .itemPieceOrSet("Set")
                .build();
        updateReq.setStatus(1);

        AssetItem updated = assetItemService.updateAssetItem(50L, updateReq);

        assertThat(updated.getItemPieceOrSet()).isEqualTo("Set");
    }

    @Test
    void createAssetItem_withSetAndSetItems_savesSetsSuccessfully() {
        mockValidReferences();
        when(assetItemRepository.findByItemGroupIdAndItemNameIgnoreCase(100L, "Dining Set"))
                .thenReturn(Collections.emptyList());
        when(assetItemRepository.save(any(AssetItem.class))).thenAnswer(inv -> {
            AssetItem a = inv.getArgument(0);
            a.setId(88L);
            return a;
        });

        com.tse.erp.module.asset.entity.AssetItemSet set1 = com.tse.erp.module.asset.entity.AssetItemSet.builder()
                .sortOrder(java.math.BigDecimal.ONE)
                .build();
        com.tse.erp.module.asset.entity.AssetItemSet set2 = com.tse.erp.module.asset.entity.AssetItemSet.builder()
                .sortOrder(java.math.BigDecimal.valueOf(2))
                .build();

        AssetItem item = AssetItem.builder()
                .bgId(1L)
                .buId(10L)
                .itemName("Dining Set")
                .itemGroupId(100L)
                .assetDepriCatId(200L)
                .uomId(300L)
                .itemPieceOrSet("Set")
                .itemSets(java.util.Arrays.asList(set1, set2))
                .build();
        item.setStatus(1);

        AssetItem result = assetItemService.createAssetItem(item);

        assertThat(result.getItemSets()).hasSize(2);
        assertThat(result.getItemSets().get(0).getAssetItemId()).isEqualTo(88L);
        assertThat(result.getItemSets().get(1).getAssetItemId()).isEqualTo(88L);
        verify(assetItemSetRepository).saveAll(any());
    }

    @Test
    void updateAssetItem_withPiece_preservesAssetItemSet() {
        mockValidReferences();
        AssetItem existing = AssetItem.builder()
                .id(60L)
                .bgId(1L)
                .buId(10L)
                .itemName("Office Chair")
                .itemGroupId(100L)
                .assetDepriCatId(200L)
                .uomId(300L)
                .itemPieceOrSet("Piece")
                .build();
        existing.setStatus(1);

        com.tse.erp.module.asset.entity.AssetItemSet existingSet = com.tse.erp.module.asset.entity.AssetItemSet.builder()
                .id(501L)
                .bgId(1L)
                .buId(10L)
                .assetItemId(60L)
                .itemId(60L)
                .sortOrder(java.math.BigDecimal.ONE)
                .build();
        existingSet.setStatus(1);

        when(assetItemRepository.findById(60L)).thenReturn(Optional.of(existing));
        when(assetItemSetRepository.findByAssetItemIdOrderBySortOrderAscIdAsc(60L))
                .thenReturn(java.util.Arrays.asList(existingSet));
        when(assetItemRepository.findByItemGroupIdAndItemNameIgnoreCase(100L, "Office Chair Updated"))
                .thenReturn(Collections.emptyList());
        when(assetItemRepository.save(any(AssetItem.class))).thenAnswer(inv -> inv.getArgument(0));

        AssetItem updateReq = AssetItem.builder()
                .bgId(1L)
                .buId(10L)
                .itemName("Office Chair Updated")
                .itemGroupId(100L)
                .assetDepriCatId(200L)
                .uomId(300L)
                .itemPieceOrSet("Piece")
                .itemSets(Collections.emptyList())
                .build();
        updateReq.setStatus(1);

        AssetItem updated = assetItemService.updateAssetItem(60L, updateReq);

        assertThat(updated.getItemPieceOrSet()).isEqualTo("Piece");
        // Verify deleteAll was NEVER called
        verify(assetItemSetRepository, never()).deleteAll(any());
        // Verify saveAll was called to sync references
        verify(assetItemSetRepository).saveAll(any());
        assertThat(updated.getItemSets()).hasSize(1);
        assertThat(updated.getItemSets().get(0).getId()).isEqualTo(501L);
    }

    @Test
    void updateAssetItem_withSet_updatesAndDeletesSetsCorrectly() {
        mockValidReferences();
        AssetItem existing = AssetItem.builder()
                .id(70L)
                .bgId(1L)
                .buId(10L)
                .itemName("Conference Set")
                .itemGroupId(100L)
                .assetDepriCatId(200L)
                .uomId(300L)
                .itemPieceOrSet("Set")
                .build();
        existing.setStatus(1);

        com.tse.erp.module.asset.entity.AssetItemSet setRow1 = com.tse.erp.module.asset.entity.AssetItemSet.builder()
                .id(601L)
                .bgId(1L)
                .buId(10L)
                .assetItemId(70L)
                .itemId(10L)
                .sortOrder(java.math.BigDecimal.ONE)
                .build();
        com.tse.erp.module.asset.entity.AssetItemSet setRow2 = com.tse.erp.module.asset.entity.AssetItemSet.builder()
                .id(602L)
                .bgId(1L)
                .buId(10L)
                .assetItemId(70L)
                .itemId(20L)
                .sortOrder(java.math.BigDecimal.valueOf(2))
                .build();

        when(assetItemRepository.findById(70L)).thenReturn(Optional.of(existing));
        when(assetItemSetRepository.findByAssetItemIdOrderBySortOrderAscIdAsc(70L))
                .thenReturn(new java.util.ArrayList<>(java.util.Arrays.asList(setRow1, setRow2)));
        when(assetItemRepository.findByItemGroupIdAndItemNameIgnoreCase(100L, "Conference Set"))
                .thenReturn(Collections.singletonList(existing));
        when(assetItemRepository.save(any(AssetItem.class))).thenAnswer(inv -> inv.getArgument(0));

        // Update request: keep setRow1, delete setRow2, add new setRow3
        com.tse.erp.module.asset.entity.AssetItemSet incomingRow1 = com.tse.erp.module.asset.entity.AssetItemSet.builder()
                .id(601L)
                .itemId(15L)
                .sortOrder(java.math.BigDecimal.ONE)
                .build();
        com.tse.erp.module.asset.entity.AssetItemSet incomingRow3 = com.tse.erp.module.asset.entity.AssetItemSet.builder()
                .id(null)
                .itemId(30L)
                .sortOrder(java.math.BigDecimal.valueOf(2))
                .build();

        AssetItem updateReq = AssetItem.builder()
                .bgId(1L)
                .buId(10L)
                .itemName("Conference Set")
                .itemGroupId(100L)
                .assetDepriCatId(200L)
                .uomId(300L)
                .itemPieceOrSet("Set")
                .itemSets(java.util.Arrays.asList(incomingRow1, incomingRow3))
                .build();
        updateReq.setStatus(1);

        AssetItem updated = assetItemService.updateAssetItem(70L, updateReq);

        assertThat(updated.getItemPieceOrSet()).isEqualTo("Set");
        // Verify delete was called specifically for row 602
        verify(assetItemSetRepository).deleteAll(argThat(iter -> {
            var it = iter.iterator();
            if (!it.hasNext()) return false;
            var first = it.next();
            return !it.hasNext() && Long.valueOf(602L).equals(first.getId());
        }));
        // Verify saveAll was called for the remaining updated row + the new row
        verify(assetItemSetRepository).saveAll(argThat(iter -> {
            var it = iter.iterator();
            int count = 0;
            while (it.hasNext()) {
                it.next();
                count++;
            }
            return count == 2;
        }));
    }

    @Test
    void createAssetItem_withNullDepriCategory_savesSuccessfully() {
        when(businessGroupRepository.findById(1L)).thenReturn(Optional.of(bg));
        when(businessUnitRepository.findById(10L)).thenReturn(Optional.of(bu));
        when(assetGroupRepository.findById(100L)).thenReturn(Optional.of(group));
        when(assetUomRepository.findById(300L)).thenReturn(Optional.of(uom));
        when(assetItemRepository.findByItemGroupIdAndItemNameIgnoreCase(100L, "Printer"))
                .thenReturn(Collections.emptyList());
        when(assetItemRepository.save(any(AssetItem.class))).thenAnswer(inv -> inv.getArgument(0));
        when(assetItemSetRepository.save(any(com.tse.erp.module.asset.entity.AssetItemSet.class))).thenAnswer(inv -> inv.getArgument(0));

        AssetItem item = AssetItem.builder()
                .bgId(1L)
                .buId(10L)
                .itemName("Printer")
                .itemGroupId(100L)
                .assetDepriCatId(null)
                .uomId(300L)
                .itemPieceOrSet("Piece")
                .build();
        item.setStatus(1);

        AssetItem result = assetItemService.createAssetItem(item);

        assertThat(result.getAssetDepriCatId()).isNull();
        verify(depriCategoryRepository, never()).findById(any());
        verify(assetItemRepository).save(any(AssetItem.class));
    }

    @Test
    void updateAssetItem_withNullDepriCategory_savesSuccessfully() {
        when(businessGroupRepository.findById(1L)).thenReturn(Optional.of(bg));
        when(businessUnitRepository.findById(10L)).thenReturn(Optional.of(bu));
        when(assetGroupRepository.findById(100L)).thenReturn(Optional.of(group));
        when(assetUomRepository.findById(300L)).thenReturn(Optional.of(uom));

        AssetItem existing = AssetItem.builder()
                .id(80L)
                .bgId(1L)
                .buId(10L)
                .itemName("Projector")
                .itemGroupId(100L)
                .assetDepriCatId(200L)
                .uomId(300L)
                .itemPieceOrSet("Piece")
                .build();
        existing.setStatus(1);

        when(assetItemRepository.findById(80L)).thenReturn(Optional.of(existing));
        when(assetItemSetRepository.findByAssetItemIdOrderBySortOrderAscIdAsc(80L)).thenReturn(Collections.emptyList());
        when(assetItemSetRepository.findByItemIdOrderBySortOrderAscIdAsc(80L)).thenReturn(Collections.emptyList());
        when(assetItemRepository.findByItemGroupIdAndItemNameIgnoreCase(100L, "Projector"))
                .thenReturn(Collections.singletonList(existing));
        when(assetItemRepository.save(any(AssetItem.class))).thenAnswer(inv -> inv.getArgument(0));

        AssetItem updateReq = AssetItem.builder()
                .bgId(1L)
                .buId(10L)
                .itemName("Projector")
                .itemGroupId(100L)
                .assetDepriCatId(null)
                .uomId(300L)
                .itemPieceOrSet("Piece")
                .build();
        updateReq.setStatus(1);

        AssetItem updated = assetItemService.updateAssetItem(80L, updateReq);

        assertThat(updated.getAssetDepriCatId()).isNull();
        verify(depriCategoryRepository, never()).findById(any());
    }
}
