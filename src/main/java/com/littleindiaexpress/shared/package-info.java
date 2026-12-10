/**
 * Technical kernel shared by every module: money, identifiers, events, and errors.
 * Business rules for products, carts, orders, stock, and cash stay in the owning module.
 */
@org.springframework.modulith.ApplicationModule(
        type = org.springframework.modulith.ApplicationModule.Type.OPEN
)
package com.littleindiaexpress.shared;
