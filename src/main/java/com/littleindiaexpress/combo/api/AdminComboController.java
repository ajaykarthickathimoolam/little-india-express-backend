package com.littleindiaexpress.combo.api;

import com.littleindiaexpress.catalogue.application.port.in.ComboPack;
import com.littleindiaexpress.combo.api.request.CreateComboRequest;
import com.littleindiaexpress.combo.application.ComboApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/combos")
public class AdminComboController {

    private final ComboApplicationService combos;

    public AdminComboController(ComboApplicationService combos) {
        this.combos = combos;
    }

    @GetMapping
    public List<ComboPack> list() {
        return combos.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ComboPack create(@Valid @RequestBody CreateComboRequest request) {
        return combos.create(request);
    }
}
