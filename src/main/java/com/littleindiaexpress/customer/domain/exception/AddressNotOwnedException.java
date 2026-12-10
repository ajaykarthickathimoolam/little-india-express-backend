package com.littleindiaexpress.customer.domain.exception;

import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class AddressNotOwnedException extends BusinessException {

    public AddressNotOwnedException() {
        super("ADDRESS_NOT_OWNED", "That address belongs to another customer");
    }
}
