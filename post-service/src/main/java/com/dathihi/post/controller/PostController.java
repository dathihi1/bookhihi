package com.dathihi.post.controller;

import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/posts")
@RequiredArgsConstructor
public class PostController {

    @GetMapping("/health")
    public String health() {
        return "Post Service is running on port 8083";
    }
}
