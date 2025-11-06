package com.example.nagoyameshi.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

import com.example.nagoyameshi.entity.Menu;
import com.example.nagoyameshi.entity.Restaurant;
import com.example.nagoyameshi.form.MenuEditForm;
import com.example.nagoyameshi.form.MenuRegisterForm;
import com.example.nagoyameshi.security.UserDetailsImpl;
import com.example.nagoyameshi.service.MenuService;
import com.example.nagoyameshi.service.RestaurantService;

@Controller
@RequestMapping("/admin/restaurants/{restaurantId}/menus")
public class AdminMenuController {
	
	private RestaurantService restaurantService;
	private MenuService menuService;
	
	public AdminMenuController(RestaurantService restaurantService, MenuService menuService) {
		this.restaurantService = restaurantService;
		this.menuService = menuService;
	}
	
	@GetMapping
	public String Index(@PathVariable(name = "restaurantId")Integer restaurantid,
			            @RequestParam(name = "keyword", required = false)String keyword,
			            RedirectAttributes redirectAttributes,
			            Model model) {
		
		Optional<Restaurant> optionalRestaurant = restaurantService.findRestaurantById(restaurantid);
		
		if(optionalRestaurant.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗が存在しません。");
			return "redirect:/admin/restaurants";
		}
		
		Restaurant restaurant = optionalRestaurant.get();
		
		List<Menu> menuList = menuService.findMenusByRestaurantOrderByCreatedAtAsc(restaurant);
		
		if(keyword != null && !keyword.isBlank()) {
			menuList = menuService.findMenuByRestaurantAndNameLikeOrderByCreatedAtDesc(restaurant, "%" + keyword + "%");
		}
		
		model.addAttribute("keyword", keyword);
		model.addAttribute("restaurant", restaurant);
		model.addAttribute("menuList", menuList);
		
		return "admin/menu/index";
	}
	
	@GetMapping("/register")
	public String register(@PathVariable(name = "restaurantId")Integer restaurantId,
			                RedirectAttributes redirectAttributes,
			                Model model) {
		Optional<Restaurant> optionalRestaurant = restaurantService.findRestaurantById(restaurantId);
		
		if(optionalRestaurant.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗が存在しません。");
			return "redirect;//admin/restaurants";
		}
		
		Restaurant restaurant = optionalRestaurant.get();
		
		model.addAttribute("restaurant", restaurant);
		model.addAttribute("menuRegisterForm", new MenuRegisterForm());
		
		return "admin/menu/register";
	}
	
	@PostMapping("/create")
	public String create(@PathVariable(name = "restaurantId")Integer restaurantId,
			             @ModelAttribute @Validated MenuRegisterForm menuRegisterForm,
			             BindingResult bindingResult,
			             @AuthenticationPrincipal UserDetailsImpl userDetailsImpl,
			             RedirectAttributes redirectAttributes,
			             Model model) {
		Optional<Restaurant> optionalRestaurant = restaurantService.findRestaurantById(restaurantId);
		
		if(optionalRestaurant.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗が存在しません。");
			return "redirect:/admin/restaurants";
		}
		
		Restaurant restaurant = optionalRestaurant.get();
		
		if(menuRegisterForm.getImageFile() != null && !menuRegisterForm.getImageFile().isEmpty()) {
			String contentType = menuRegisterForm.getImageFile().getContentType();
			if(!contentType.startsWith("image/")) {
				FieldError fieldError = new FieldError(bindingResult.getObjectName(), "imageFile", "画像を選択してください。");
				bindingResult.addError(fieldError);
			}
		}
		
		if(bindingResult.hasErrors()) {
			model.addAttribute("restaurant", restaurant);
			model.addAttribute("menuRegisterForm", menuRegisterForm);
			return "admin/menu/register";
		}
		
		menuService.createMenu(restaurant, menuRegisterForm);
		
		model.addAttribute("restaurant", restaurant);
		redirectAttributes.addFlashAttribute("successMessage", "メニューを登録しました。");
		
		return "redirect:/admin/restaurants/{restaurantId}/menus";
		
	}
	
	@GetMapping("/{menuId}/edit")
	public String edit(@PathVariable(name = "restaurantId")Integer restaurantId,
			            @PathVariable(name = "menuId")Integer menuId,
			            RedirectAttributes redirectAttributes,
			            Model model) {
		
		Optional<Restaurant> optionalRestaurant = restaurantService.findRestaurantById(restaurantId);
		
		if(optionalRestaurant.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗が存在しません。");
			return "redirect:/admin/restaurants";
		}
		
		Restaurant restaurant = optionalRestaurant.get();
		Optional<Menu> optionalMenu = menuService.findMenuById(menuId);
		
		if(optionalMenu.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "メニューが存在しません。");
			return "redirect:/admin/restaurants/{restaurantId}/menus";
		}
		
		Menu menu = optionalMenu.get();
		
		if(menuService.IsNotMenuExists(restaurant, menu)) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗に該当するメニューが存在しません。");
			return "redirect:/admin/restaurants/{restaurantId}/menus";
		}
		
		MenuEditForm menuEditForm = new MenuEditForm(menu.getName(), menu.getPrice(), null);
		
		model.addAttribute("menu", menu);
		model.addAttribute("restaurant", restaurant);
		model.addAttribute("menuEditForm", menuEditForm);

		return "admin/menu/edit";
	}
	
	@PostMapping("/{menuId}/update")
	public String update(@PathVariable(name = "restaurantId")Integer restaurantId,
			              @PathVariable(name = "menuId")Integer menuId,
			              @ModelAttribute @Validated MenuEditForm menuEditForm,
			              BindingResult bindingResult,
			              RedirectAttributes redirectAttributes,
			              Model model) {
		
		Optional<Restaurant> optionalRestaurant = restaurantService.findRestaurantById(restaurantId);
		
		if(optionalRestaurant.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗が存在しません。");
			return "redirect:/admin/restaurants";
		}
		
		Restaurant restaurant = optionalRestaurant.get();
		Optional<Menu> optionalMenu = menuService.findMenuById(menuId);
		
		if(optionalMenu.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "メニューが存在しません。");
			return "redirect:/admin/restaurants/{restaurantId}/menus";
		}
		
		Menu menu = optionalMenu.get();
		
		if(menuService.IsNotMenuExists(restaurant, menu)) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗に該当するメニューが存在しません。");
			return "redirect:/admin/restaurants/{restaurantId}/menus";
		}
		
		if(bindingResult.hasErrors()) {
			model.addAttribute("menu", menu);
			model.addAttribute("restaurant", restaurant);
			model.addAttribute("menuEditForm", menuEditForm);
			return "admin/menu/edit";
		}
		
		
		menuService.updateMenu(menuEditForm, menu);
		
		redirectAttributes.addFlashAttribute("successMessage", "メニューの金額を変更しました。");
		model.addAttribute("menu", menu);
		model.addAttribute("restaurant", restaurant);
		
		return "redirect:/admin/restaurants/{restaurantId}/menus";
	}
	
	@PostMapping("/{menuId}/delete")
	public String delete(@PathVariable(name = "restaurantId")Integer restaurantId,
			              @PathVariable(name = "menuId")Integer menuId,
			              RedirectAttributes redirectAttributes,
			              Model model) {
		Optional<Restaurant> optionalRestaurant = restaurantService.findRestaurantById(restaurantId);
		
		if(optionalRestaurant.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗が存在しません。");
			return "redirect:/admin/restaurants";
		}
		
		Restaurant restaurant = optionalRestaurant.get();
		Optional<Menu> optionalMenu = menuService.findMenuById(menuId);
		
		if(optionalMenu.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "メニューが存在しません。");
			return "redirect:/admin/restaurants/{restaurantId}/menus";
		}
		
		Menu menu = optionalMenu.get();
		
		if(menuService.IsNotMenuExists(restaurant, menu)) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗に該当するメニューが存在しません。");
			return "redirect:/admin/restaurants/{restaurantId}/menus";
		}
		
		menuService.deleteMenu(menu);
		
		redirectAttributes.addFlashAttribute("successMessage", "メニューを削除しました。");
		model.addAttribute("menu", menu);
		model.addAttribute("restaurant", restaurant);
		
		return "redirect:/admin/restaurants/{restaurantId}/menus";
	}

}
