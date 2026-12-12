/** Driver assignment, delivery attempts, and shopper tracking. Cash collection stays in payment. */
@org.springframework.modulith.ApplicationModule(
        allowedDependencies = {
                "shared",
                "ordering :: api",
                "fulfilment :: api",
                "payment :: api",
                "inventory :: api",
                "customer :: api",
                "identity :: api"
        }
)
package com.littleindiaexpress.delivery;
