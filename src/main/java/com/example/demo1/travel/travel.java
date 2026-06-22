package com.example.demo1.travel;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController

public class travel {

    @RequestMapping("/hello")
    public String test() {
        return "hello world";
    }
}
