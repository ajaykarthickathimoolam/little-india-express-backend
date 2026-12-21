package com.littleindiaexpress.catalogue.application.port.in;

import java.util.List;
import java.util.UUID;

public interface ComboCatalogueUseCase {

    ComboPack createComboDraft(String name, String sku, String packLabel, List<ComboLineInput> items);

    ComboPack publishCombo(UUID productId);

    List<ComboPack> comboProducts();

    record ComboLineInput(UUID variantId, int quantity) {
    }
}
