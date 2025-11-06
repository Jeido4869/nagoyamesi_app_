package com.example.nagoyameshi.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.nagoyameshi.entity.Menu;
import com.example.nagoyameshi.entity.Restaurant;
import com.example.nagoyameshi.service.MenuService;
import com.example.nagoyameshi.service.RestaurantService;

@Controller
@RequestMapping("/restaurants/{restaurantId}/menus")
public class MenuController {

	private RestaurantService restaurantService;
	private MenuService menuService;
	
	public MenuController(RestaurantService restaurantService, MenuService menuService) {
		this.restaurantService = restaurantService;
		this.menuService = menuService;
	}
	
	@GetMapping
	public String Index(@PathVariable(name = "restaurantId")Integer restaurantid,
			            RedirectAttributes redirectAttributes,
			            Model model) {
		
		Optional<Restaurant> optionalRestaurant = restaurantService.findRestaurantById(restaurantid);
		
		if(optionalRestaurant.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗が存在しません。");
			return "redirect:/admin/restaurants";
		}
		
		Restaurant restaurant = optionalRestaurant.get();
		
		List<Menu> menuList = menuService.findMenusByRestaurantOrderByPriceDesc(restaurant);
		
		model.addAttribute("restaurant", restaurant);
		model.addAttribute("menuList", menuList);
		
		return "menu/index";
	}
}
