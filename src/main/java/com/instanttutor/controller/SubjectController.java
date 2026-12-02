package com.instanttutor.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
public class SubjectController {
    @GetMapping("/api/subjects")
    public List<String> subjects() {
        return List.of("Mathematics", "Science", "English", "Physics", "Chemistry", "Computer Science");
    }
}

