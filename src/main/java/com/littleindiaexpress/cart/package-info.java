/** Active baskets. Price, tax, and stock are decided by other modules at quote time. */
@org.springframework.modulith.ApplicationModule(
        allowedDependencies = {"shared", "catalogue :: api", "pricing :: api", "inventory :: api"}
)
package com.littleindiaexpress.cart;
