/** Admin CSV import that wires catalogue, pricing, and inventory. */
@org.springframework.modulith.ApplicationModule(
        allowedDependencies = {"shared", "catalogue :: api", "pricing :: api", "inventory :: api"}
)
package com.littleindiaexpress.bulkimport;
