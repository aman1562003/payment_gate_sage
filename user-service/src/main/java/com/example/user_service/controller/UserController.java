package com.example.user_service.controller;

import com.example.user_service.model.User;
import com.example.user_service.service.UserService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@CrossOrigin(origins = "http://localhost:3000")  // Allow requests from React app running on localhost:3000
@RequestMapping("/users")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @PostMapping("/create")
    public User create(@RequestBody Map<String, String> req) {
        return service.create(req.get("phone"), req.get("email"));
    }

    @GetMapping("/phone/{phone}")
    public User getByPhone(@PathVariable String phone) {
        return service.getByPhone(phone);
    }
}