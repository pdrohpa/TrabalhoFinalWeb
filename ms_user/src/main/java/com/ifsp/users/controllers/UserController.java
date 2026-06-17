package com.ifsp.users.controllers;

import com.ifsp.users.dtos.CreateUserDto;
import com.ifsp.users.dtos.LoginUserDto;
import com.ifsp.users.dtos.RecoveryJwtTokenDto;
import com.ifsp.users.dtos.UserProfileDto;
import com.ifsp.users.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.ifsp.users.dtos.UpdateProfileDto;
import com.ifsp.users.entities.User;
import java.util.List;

@RestController
@RequestMapping("/users")
public class UserController {

    @Autowired
    private UserService userService;

    @PostMapping
    public ResponseEntity<Void> createUser(@RequestBody CreateUserDto dto) {
        userService.createUser(dto);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PostMapping("/login")
    public ResponseEntity<RecoveryJwtTokenDto> login(@RequestBody LoginUserDto dto) {
        RecoveryJwtTokenDto tokenDto = userService.authenticateUser(dto);
        return ResponseEntity.ok(tokenDto);
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileDto> getProfile(Authentication authentication) {
        return ResponseEntity.ok(userService.getUserInformation(authentication));
    }

    @GetMapping("/test")
    public ResponseEntity<String> test() {
        return ResponseEntity.ok("Autenticado com sucesso!");
    }

    @GetMapping("/test/customer")
    public ResponseEntity<String> customerTest() {
        return ResponseEntity.ok("Acesso de CUSTOMER autorizado!");
    }

    @GetMapping("/test/administrator")
    public ResponseEntity<String> adminTest() {
        return ResponseEntity.ok("Acesso de ADMINISTRATOR autorizado!");
    }

    @PostMapping("/update-profile")
    public ResponseEntity<UserProfileDto> updateProfile(Authentication authentication,
                                                        @RequestBody UpdateProfileDto dto) {
        String email = authentication.getName();
        User updated = userService.updateProfile(email, dto);
        List<String> roleNames = updated.getRoles().stream()
                .map(role -> role.getName().name())
                .toList();
        return ResponseEntity.ok(new UserProfileDto(updated.getId(), updated.getEmail(), updated.getName(), roleNames));
    }
}
