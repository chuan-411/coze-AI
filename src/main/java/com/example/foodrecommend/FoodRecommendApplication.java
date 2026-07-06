package com.example.foodrecommend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.example.foodrecommend.dao")  // 扫描dao包下的所有Mapper接口
public class FoodRecommendApplication {
    public static void main(String[] args) {
        SpringApplication.run(FoodRecommendApplication.class, args);
    }
} 