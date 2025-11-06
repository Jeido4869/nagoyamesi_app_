package com.example.nagoyameshi.form;

import jakarta.validation.constraints.NotBlank;

import org.springframework.web.multipart.MultipartFile;

import lombok.Data;

@Data
public class MenuRegisterForm {
	
	@NotBlank(message = "メニュー名を入力してください。")
	private String name;
	
	private Integer price;
	
	private MultipartFile imageFile;

}
