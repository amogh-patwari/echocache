package com.echocache.echocache.api.dto;


import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ok {

    @GetMapping("/api/chat")
    public String check() {
        return "ok";
    }
}
