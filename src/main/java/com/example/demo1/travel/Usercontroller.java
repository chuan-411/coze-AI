package com.example.demo1.travel;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class Usercontroller {
    @RequestMapping("/user")
    public String test() {
        return "user";
    }
}
