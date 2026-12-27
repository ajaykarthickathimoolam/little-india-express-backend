package com.littleindiaexpress.combo.application;

import com.littleindiaexpress.catalogue.application.port.in.ComboCatalogueUseCase;
import com.littleindiaexpress.catalogue.application.port.in.ComboPack;
import com.littleindiaexpress.combo.api.request.CreateComboRequest;
import com.littleindiaexpress.inventory.application.port.in.EnsureStockUseCase;
import com.littleindiaexpress.pricing.application.port.in.SetPriceUseCase;
import com.littleindiaexpress.shared.kernel.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ComboApplicationService {

    private final ComboCatalogueUseCase combos;
    private final SetPriceUseCase pricing;
    private final EnsureStockUseCase inventory;

    public ComboApplicationService(
            ComboCatalogueUseCase combos,
            SetPriceUseCase pricing,
            EnsureStockUseCase inventory
    ) {
        this.combos = combos;
        this.pricing = pricing;
        this.inventory = inventory;
    }

    @Transactional(readOnly = true)
    public List<ComboPack> list() {
        return combos.comboProducts();
    }

    @Transactional
    public ComboPack create(CreateComboRequest request) {
        if (request.compareAtMinor() != null && request.compareAtMinor() <= request.amountMinor()) {
            throw new BusinessException("INVALID_PRICE", "Compare-at price must be higher than the selling price");
        }
        ComboPack draft = combos.createComboDraft(
                request.name(),
                request.sku(),
                request.packLabel(),
                request.items().stream()
                        .map(item -> new ComboCatalogueUseCase.ComboLineInput(item.variantId(), item.quantity()))
                        .toList()
        );
        pricing.setPrice(draft.variantId(), request.amountMinor(), request.compareAtMinor());
        inventory.ensureStock(draft.variantId(), request.stockOnHand(), request.safetyStock() == null ? 0 : request.safetyStock());
        return combos.publishCombo(draft.productId());
    }
}
