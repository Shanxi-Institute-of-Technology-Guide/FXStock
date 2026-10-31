package com.fxstock.fxstock.entity;

import com.fxstock.fxstock.entity.enums.Gender;

import jakarta.persistence.Entity;
import lombok.*;

@Entity 
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {
    @jakarta.persistence.Id
    @jakarta.persistence.GeneratedValue(strategy = jakarta.persistence.GenerationType.IDENTITY)
    private Long id;

    private String username;

    private String password;

    private String email;

    private Gender gender;

    private String phoneNumber;

    private String address;

    boolean isActive = false;


}
