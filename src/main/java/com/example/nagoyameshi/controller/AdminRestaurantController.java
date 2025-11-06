package com.example.nagoyameshi.controller;


import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.nagoyameshi.entity.Category;
import com.example.nagoyameshi.entity.RegularHoliday;
import com.example.nagoyameshi.entity.Restaurant;
import com.example.nagoyameshi.form.RestaurantEditForm;
import com.example.nagoyameshi.form.RestaurantRegisterForm;
import com.example.nagoyameshi.service.CategoryRestaurantService;
import com.example.nagoyameshi.service.CategoryService;
import com.example.nagoyameshi.service.RegularHolidayRestaurantService;
import com.example.nagoyameshi.service.RegularHolidayService;
import com.example.nagoyameshi.service.RestaurantService;

@Controller
@RequestMapping("/admin/restaurants")
public class AdminRestaurantController {
	
	private final RestaurantService restaurantService;
	private final CategoryService categoryService;
	private final CategoryRestaurantService categoryRestaurantService;
	private final RegularHolidayService regularHolidayService;
	private final RegularHolidayRestaurantService regularHolidayRestaurantService;
	
	public AdminRestaurantController(RestaurantService restaurantService, CategoryService categoryService, CategoryRestaurantService categoryRestaurantService, RegularHolidayService regularHolidayService, RegularHolidayRestaurantService regularHolidayRestaurantService) {
		this.restaurantService = restaurantService;
		this.categoryService = categoryService;
		this.categoryRestaurantService = categoryRestaurantService;
		this.regularHolidayService = regularHolidayService;
		this.regularHolidayRestaurantService = regularHolidayRestaurantService;
	}
	
	@GetMapping
	public String index(@RequestParam(name = "keyword",  required = false)String keyword,
			             @PageableDefault(page = 0, size = 15, sort = "id", direction = Direction.ASC)Pageable pageable, 
			             Model model) {
		Page<Restaurant> restaurantPage;
		
		if(keyword != null && !keyword.isEmpty()) {
			restaurantPage = restaurantService.findRestaurantsByNameLike(keyword, pageable);
		}else {
			restaurantPage = restaurantService.findAllRestaurants(pageable);
		}
		
		model.addAttribute("keyword", keyword);
		model.addAttribute("restaurantPage", restaurantPage);
		
		return "admin/restaurants/index";
	}
	
	@GetMapping("/{id}")
	public String show(@PathVariable(name = "id")Integer id,
			            RedirectAttributes redirectAttributes,
			            Model model) {
		
		Optional<Restaurant> optionalRestaurant = restaurantService.findRestaurantById(id);
		
		if(optionalRestaurant.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗が存在しません。");
			
			return "redirect:/admin/restaurants";
		}
		Restaurant restaurant = optionalRestaurant.get();
		
		model.addAttribute("restaurant", restaurant);
		
		return "admin/restaurants/show";
	}
	
	@GetMapping("/register")
	public String register(Model model) {
		List<Category> categories = categoryService.findAllCategories();
		List<RegularHoliday> regularHolidays = regularHolidayService.findAllRegularHolidays();
		model.addAttribute("restaurantRegisterForm", new RestaurantRegisterForm());
        model.addAttribute("categories", categories);
        model.addAttribute("regularHolidays", regularHolidays);
        
		return "admin/restaurants/register";
	}
	
	@PostMapping("/create")
	public String create(@ModelAttribute @Validated RestaurantRegisterForm restaurantRegisterForm,
			             BindingResult bindingResult,
			             RedirectAttributes redirectAttributes,
			             Model model) {
		
		
		
	       Integer lowestPrice = restaurantRegisterForm.getLowestPrice();
	       Integer highestPrice = restaurantRegisterForm.getHighestPrice();
	       LocalTime openingTime = restaurantRegisterForm.getOpeningTime();
	       LocalTime closingTime = restaurantRegisterForm.getClosingTime();
		
	       if (lowestPrice != null && highestPrice != null && !restaurantService.isValidPrices(lowestPrice, highestPrice)) {
			FieldError fieldError1 = new FieldError(bindingResult.getObjectName(), "lowestPrice", "最低価格が最高金額を上回っています。");
			FieldError fieldError2 = new FieldError(bindingResult.getObjectName(), "highestPrice", "最高金額が最低金額を下回っています。");
			bindingResult.addError(fieldError1);
			bindingResult.addError(fieldError2);
		}
		
	       if (openingTime != null && closingTime != null && !restaurantService.isValidBusinessHours(openingTime, closingTime)) {
			FieldError fieldError1 = new FieldError(bindingResult.getObjectName(), "openingTime", "開店時間が閉店時間よりも遅いです。");
			FieldError fieldError2 = new FieldError(bindingResult.getObjectName(), "closingTime", "閉店時間が開店時間よりも早いです。");
			bindingResult.addError(fieldError1);
			bindingResult.addError(fieldError2);
		}
	       
	    if(!restaurantRegisterForm.getImageFile().isEmpty()) {
	       String contentType = restaurantRegisterForm.getImageFile().getContentType();
	       
	       if(!contentType.startsWith("image/")) {
	    	   FieldError fieldError = new FieldError(bindingResult.getObjectName(), "imageFile", "画像のみアップロード可能です");
	    	   bindingResult.addError(fieldError);
	       }
	    }

		if(bindingResult.hasErrors()) {
			List<Category> categories = categoryService.findAllCategories();
			
			model.addAttribute("restaurantRegisterForm", restaurantRegisterForm);
		    model.addAttribute("categories", categories);
		    
			return "admin/restaurants/register";
		}
		
		restaurantService.createRestaurant(restaurantRegisterForm);
		
		redirectAttributes.addFlashAttribute("successMessage", "店舗を登録しました。");
		
		return "redirect:/admin/restaurants";
	}
	
	@GetMapping("/{id}/edit")
	public String edit(@PathVariable(name = "id")Integer id,
			           RedirectAttributes redirectAttributes,
			           Model model) {
		Optional<Restaurant> optionalRestaurant = restaurantService.findRestaurantById(id);
		
		if(optionalRestaurant.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗が存在しません。");
			
			return "redirect:/admin/restaurants";
		}
		
		Restaurant restaurant = optionalRestaurant.get();
		List<Integer> categoryIds = categoryRestaurantService.findCategoryIdsByRestaurantOrderByIdAsc(restaurant);
		List<Integer> regularHolidayIds = regularHolidayRestaurantService.findRegularHolidayIdsByRestaurant(restaurant);
		
		RestaurantEditForm restaurantEditForm = new RestaurantEditForm(restaurant.getName(), null, restaurant.getDescription(), restaurant.getLowestPrice(), restaurant.getHighestPrice(), restaurant.getPostalCode(), restaurant.getAddress(), restaurant.getOpeningTime(), restaurant.getClosingTime(), restaurant.getSeatingCapacity(), categoryIds, regularHolidayIds);
		
		List<Category> categories = categoryService.findAllCategories();
		List<RegularHoliday> regularHolidays = regularHolidayService.findAllRegularHolidays();
		model.addAttribute("restaurant", restaurant);
		model.addAttribute("restaurantEditForm", restaurantEditForm);
		model.addAttribute("categories", categories);
		model.addAttribute("regularHolidays", regularHolidays);
		
		
		return "admin/restaurants/edit";
	}
	
	@PostMapping("/{id}/update")
	public String update(@PathVariable(name = "id")Integer id,
			             @ModelAttribute @Validated RestaurantEditForm restaurantEditForm,
			             BindingResult bindingResult,
			             RedirectAttributes redirectAttributes,
			             Model model) {
		
		Optional<Restaurant> optionalRestaurant = restaurantService.findRestaurantById(id);
		
		if(optionalRestaurant.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗が存在しません。");
			
			return "redirect:/admin/restaurants";
		}
		
		if(!restaurantService.isValidPrices(restaurantEditForm.getLowestPrice(), restaurantEditForm.getHighestPrice())) {
			FieldError fieldError1 = new FieldError(bindingResult.getObjectName(), "lowestPrice", "最低価格が最高価格を上回っています。");
			FieldError fieldError2 = new FieldError(bindingResult.getObjectName(), "highestPrice", "最高価格が最低価格を下回っています。");
			bindingResult.addError(fieldError1);
			bindingResult.addError(fieldError2);
		}
		
		if(!restaurantService.isValidBusinessHours(restaurantEditForm.getOpeningTime(), restaurantEditForm.getClosingTime())) {
			FieldError fieldError1 = new FieldError(bindingResult.getObjectName(), "openingTime", "開店時間が閉店時間よりも遅いです。");
			FieldError fieldError2 = new FieldError(bindingResult.getObjectName(), "closingTime", "閉店時間が開店時間よりも早いです。");
			bindingResult.addError(fieldError1);
			bindingResult.addError(fieldError2);
		}
		
	    if(!restaurantEditForm.getImageFile().isEmpty()) {
		       String contentType = restaurantEditForm.getImageFile().getContentType();
		       
		       if(!contentType.startsWith("image/")) {
		    	   FieldError fieldError = new FieldError(bindingResult.getObjectName(), "imageFile", "画像のみアップロード可能です");
		    	   bindingResult.addError(fieldError);
		       }
		    }
		
		Restaurant restaurant = optionalRestaurant.get();
		
		
		
		if(bindingResult.hasErrors()) {
			List<Category> categories = categoryService.findAllCategories();
			List<RegularHoliday> regularHolidays = regularHolidayService.findAllRegularHolidays();
			
			model.addAttribute("restaurantEditForm", restaurantEditForm);
			model.addAttribute("restaurant", restaurant);
			model.addAttribute("categories", categories);
			model.addAttribute("regularHolidays", regularHolidays);
			
			return "admin/restaurants/edit";
		}
		
		
		restaurantService.updateRestaurant(restaurantEditForm, restaurant);
		
		redirectAttributes.addFlashAttribute("successMessage", "店舗を編集しました。");
		
		return "redirect:/admin/restaurants";
	}
	
	@PostMapping("/{id}/delete")
	public String delete(@PathVariable(name = "id")Integer id,
	                      RedirectAttributes redirectAttributes,
	                      Model model) {
		Optional<Restaurant> optionalRestaurant = restaurantService.findRestaurantById(id);
		
		if(optionalRestaurant.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗が存在しません。");
			
			return "redirect:/admin/restaurants";
		}
		
		Restaurant restaurant = optionalRestaurant.get();
		
		restaurantService.deleteRestaurant(restaurant);
		
		redirectAttributes.addFlashAttribute("successMessage", "店舗を削除しました。");
		
		return "redirect:/admin/restaurants";
	}
	                      

}
