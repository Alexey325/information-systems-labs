package com.example.informationsystemslab1.controller;

import com.example.informationsystemslab1.dto.response.UserResponseDto;
import com.example.informationsystemslab1.enums.Role;
import com.example.informationsystemslab1.service.ApplicationUserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController()
@RequestMapping("api/users")
public class UserController {

    private final ApplicationUserService userService;

    public UserController(ApplicationUserService applicationUserService) {
        this.userService = applicationUserService;
    }

    @GetMapping
    public ResponseEntity<List<UserResponseDto>> findAll() {
        return ResponseEntity.ok(userService.findAll());
    }

    @PostMapping("/{id}/promote")
    public ResponseEntity<UserResponseDto> promote(
            @PathVariable Long id,
            @RequestParam(name = "role", defaultValue = "ADMIN") Role role
    ) {
        return ResponseEntity.ok(userService.promote(id, role));
    }

}
