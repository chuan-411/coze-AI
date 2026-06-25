package com.example.foodrecommend.model.dto;

import lombok.Data;

@Data
public class UserProfileUpdateRequest {
    private String username;
    private String email;
    private String preferCity;
    private String preferCuisine;
}