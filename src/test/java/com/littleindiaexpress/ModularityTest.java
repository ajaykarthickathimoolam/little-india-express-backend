package com.littleindiaexpress;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ModularityTest {

    @Test
    void verifiesModuleBoundaries() {
        ApplicationModules modules = ApplicationModules.of(LittleIndiaExpressApplication.class);

        modules.verify();

        List<String> names = new ArrayList<>();
        for (ApplicationModule module : modules) {
            names.add(module.getIdentifier().toString());
        }

        assertThat(names).contains(
                "shared",
                "identity",
                "customer",
                "catalogue",
                "pricing",
                "cart",
                "inventory",
                "ordering",
                "payment",
                "fulfilment",
                "delivery",
                "notification",
                "reporting",
                "audit"
        );
    }
}
