package com.example.nagoyameshi.controller;

import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.nagoyameshi.entity.Favorite;
import com.example.nagoyameshi.entity.Restaurant;
import com.example.nagoyameshi.entity.User;
import com.example.nagoyameshi.security.UserDetailsImpl;
import com.example.nagoyameshi.service.FavoriteService;
import com.example.nagoyameshi.service.RestaurantService;

@Controller
public class FavoriteController {
	
	private final FavoriteService favoriteService;
	private final RestaurantService restaurantService;
	
	public FavoriteController(FavoriteService favoriteService, RestaurantService restaurantService) {
		this.favoriteService = favoriteService;
		this.restaurantService = restaurantService;
	}
	
	@GetMapping("/favorites")
	public String index(@AuthenticationPrincipal UserDetailsImpl userDetailsImpl,
			             @PageableDefault(page = 0, size = 10, sort = "id", direction = Direction.ASC)Pageable pageable,
			             RedirectAttributes redirectAttributes,
			             Model model) {
		
		User user = userDetailsImpl.getUser();
		
		if(user.getRole().getName().equals("ROLE_FREE_MEMBER")) {
			redirectAttributes.addFlashAttribute("subscriptionMessage", "この機能を利用するには、有料プランへの登録が必要です。");
			return "redirect:/subscription/register";
		}
		
		Page<Favorite> favoritePage = favoriteService.findFavoriteByUserOrderByCreatedAtDesc(user, pageable);
		
		model.addAttribute("favoritePage", favoritePage);
		
		return "favorites/index";
	}
	
	@PostMapping("/restaurants/{restaurantId}/favorites/create")
	public String create(@AuthenticationPrincipal UserDetailsImpl userDetailsImpl,
			              @PathVariable(name = "restaurantId")Integer restaurantId,
			              RedirectAttributes redirectAttributes) {

		
		User user = userDetailsImpl.getUser();
		
		if(user.getRole().getName().equals("ROLE_FREE_MEMBER")) {
			redirectAttributes.addFlashAttribute("subscriptionMessage", "この機能を利用するには、有料プランへの登録が必要です。");
			return "redirect:/subscription/register";
		}
		
		Optional<Restaurant> optionalRestaurant = restaurantService.findRestaurantById(restaurantId);
		
		if(optionalRestaurant.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗が存在しません。");
			
			return "redirect:/restaurants";
		}
		
		Restaurant restaurant = optionalRestaurant.get();
		
		if(favoriteService.isFavorite(restaurant, user)) {
			redirectAttributes.addFlashAttribute("errorMessage", "この店舗はすでにお気に入り登録済みです。");
			return "redirect:/restaurants/{restaurantId}";
		}
		
		favoriteService.createFavorite(restaurant, user);
		
		redirectAttributes.addFlashAttribute("successMessage", "お気に入りに追加しました。");
		
		return "redirect:/restaurants/{restaurantId}";
		
	}
	
	@PostMapping("/favorites/{favoriteId}/delete")
	public String delete(@AuthenticationPrincipal UserDetailsImpl userDetailsImpl,
			              @PathVariable(name = "favoriteId")Integer favoriteId,
			              RedirectAttributes redirectAttributes,
			              HttpServletRequest httpServletRequest) {

		
		User user = userDetailsImpl.getUser();
		
		if(user.getRole().getName().equals("ROLE_FREE_MEMBER")) {
			redirectAttributes.addFlashAttribute("subscriptionMessage", "この機能を利用するには、有料プランへの登録が必要です。");
			return "redirect:/subscription/register";
		}
		
		Optional<Favorite> optionalFavorite = favoriteService.findFavoriteById(favoriteId);
		
		if(optionalFavorite.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "お気に入りが存在しません。");
			return "redirect:/favorites";
		}
		
		Favorite favorite = optionalFavorite.get();
		
		if(!favorite.getUser().getId().equals(user.getId())) {
			redirectAttributes.addFlashAttribute("errorMessage", "不正なアクセスです。");
			return "redirect:/favorites";
		}
		
		favoriteService.deleteFavorite(favorite);
		
		redirectAttributes.addFlashAttribute("successMessage", "お気に入りを解除しました。");

		String referer = httpServletRequest.getHeader("Referer");
		
		return "redirect:" + (referer != null ? referer : "/favorites");
		
		
	}

}
