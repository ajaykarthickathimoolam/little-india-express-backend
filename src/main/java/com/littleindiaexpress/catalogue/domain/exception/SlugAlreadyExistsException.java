package com.littleindiaexpress.catalogue.domain.exception;

import com.littleindiaexpress.catalogue.domain.model.Slug;
import com.littleindiaexpress.shared.kernel.exception.BusinessException;

public class SlugAlreadyExistsException extends BusinessException {

    public SlugAlreadyExistsException(String kind, Slug slug) {
        super("SLUG_EXISTS", "A " + kind + " named like " + slug.value() + " already exists");
    }
}
