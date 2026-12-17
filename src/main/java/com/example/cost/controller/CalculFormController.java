package com.example.cost.controller;

import com.example.cost.entity.CalculForm;
import com.example.cost.entity.User;
import com.example.cost.service.CalculFormService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/forms")
public class CalculFormController {

    @Autowired
    private CalculFormService calculFormService;

    //POST : créer un formulaire de calcul
    @PostMapping
    public CalculForm createForm(@AuthenticationPrincipal User user, @RequestBody CalculForm form) {
        return calculFormService.saveForm(form, user);
    }

    //GET : afficher les formulaires de l’utilisateur
    @GetMapping
    public List<CalculForm> getUserForms(@AuthenticationPrincipal User user) {
        return calculFormService.getFormsByUser(user);
    }
}
