/** Orders, order lines, and immutable purchase snapshots. */
@org.springframework.modulith.ApplicationModule(
        allowedDependencies = {
                "shared",
                "cart :: api",
                "customer :: api",
                "catalogue :: api",
                "pricing :: api",
                "inventory :: api",
                "payment :: api"
        }
)
package com.littleindiaexpress.ordering;
