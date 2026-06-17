package com.ifsp.users.controllers;

import com.ifsp.users.dtos.RecoveryJwtTokenDto;
import com.ifsp.users.dtos.RequestCodeDto;
import com.ifsp.users.dtos.VerifyCodeDto;
import com.ifsp.users.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    @PostMapping("/request-code")
    public ResponseEntity<Map<String, String>> requestCode(@RequestBody RequestCodeDto dto) {
        userService.requestCode(dto.email());
        return ResponseEntity.ok(Map.of("message", "Código enviado para o e-mail informado."));
    }

    @PostMapping("/verify-code")
    public ResponseEntity<Map<String, String>> verifyCode(@RequestBody VerifyCodeDto dto) {
        boolean valido = userService.verifyCode(dto.email(), dto.codigo());
        if (valido) {
            RecoveryJwtTokenDto token = userService.generateTokenForEmail(dto.email());
            return ResponseEntity.ok(Map.of("token", token.token()));
        }
        return ResponseEntity.status(401).body(Map.of("message", "Código inválido ou expirado."));
    }
}