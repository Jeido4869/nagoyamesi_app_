package com.example.nagoyameshi.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.propertyeditors.CustomNumberEditor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.nagoyameshi.entity.Category;
import com.example.nagoyameshi.entity.Favorite;
import com.example.nagoyameshi.entity.Restaurant;
import com.example.nagoyameshi.entity.User;
import com.example.nagoyameshi.security.UserDetailsImpl;
import com.example.nagoyameshi.service.CategoryService;
import com.example.nagoyameshi.service.FavoriteService;
import com.example.nagoyameshi.service.RestaurantService;


@Controller
@RequestMapping("/restaurants")
public class RestaurantController {
	
	private final RestaurantService restaurantService;
	private final CategoryService categoryService;
	private final FavoriteService favoriteService;
	
	public RestaurantController(RestaurantService restaurantService, CategoryService categoryService, FavoriteService favoriteService) {
		this.restaurantService = restaurantService;
		this.categoryService = categoryService;
		this.favoriteService = favoriteService;
	}
	
	// @InitBinder アノテーションを付けることで、
	// このコントローラー内でフォームデータをバインドする際に呼ばれるメソッドになります。
	@InitBinder
	public void initBinder(WebDataBinder binder) {
	    // WebDataBinder にカスタムエディタを登録
	    // Integer.class：Integer 型のフィールドに適用
	    // new CustomNumberEditor(Integer.class, true)：
	    //      true → フォームから空文字 ("") が送られてきた場合、自動で null に変換する
	    //      false → 空文字は変換できず例外になる
	    binder.registerCustomEditor(Integer.class, new CustomNumberEditor(Integer.class, true));
	}

	
	@GetMapping
	public String index(@RequestParam(name = "keyword", required = false)String keyword,
			             @RequestParam(name = "categoryId", required = false)Integer categoryId,
			             @RequestParam(name = "price", required = false)Integer price,
			             @RequestParam(name = "average", required = false)Integer average,
			             @RequestParam(name = "order", required = false)String order,
			             @PageableDefault(page = 0, size = 15, sort = "id", direction = Direction.ASC)Pageable pageable,
			             Model model) {
		String keywordParam = "";
		if(keyword != null && !keyword.isBlank()) {
			keywordParam = "%" + keyword + "%";
		}else { 
			keywordParam = null;
		}

		Page<Restaurant> restaurantPage = restaurantService.findAllByRestaurantOrderByCreatedAtDesc(pageable);
		
		List<Category> categories = categoryService.findAllCategories();

		if(order == null || order.equals("createdAtDesc")) {
			
			if((keyword != null && !keyword.isEmpty()) || categoryId != null || price != null || average != null) {
				restaurantPage = restaurantService.findRestaurantByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThanOrderByCreatedAtDesc(keywordParam, categoryId, price, average, pageable);
//			}else if(categoryId != null) {
//				restaurantPage = restaurantService.findRestaurantsByCategoryIdOrderByCreatedAtDesc(categoryId, pageable);
//			}else if(price != null) {
//				restaurantPage = restaurantService.findRestaurantsByLowestPriceLessThanOrderByCreatedAtDesc(price, pageable);
		    }else {
			restaurantPage = restaurantService.findAllRestaurantsByOrderByCreatedAtDesc(pageable);
			}
		}else if(order != null && order.equals("lowestPriceAsc")) {
			
			if((keyword != null && !keyword.isEmpty()) || categoryId != null || price != null || average != null) {
				restaurantPage = restaurantService.findRestaurantByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThaneOrderByLowestPriceAsc(keywordParam, categoryId, price, average, pageable);
//			}else if(categoryId != null) {
//				restaurantPage = restaurantService.findRestaurantsByCategoryIdOrderByLowestPriceAsc(categoryId, pageable);
//			}else if(price != null) {
//				restaurantPage = restaurantService.findByRestaurantsByLowestPriceLessThanOrderByLowestPriceAsc(price, pageable);
			}else {
				restaurantPage = restaurantService.findAllRestaurantsByOrderByLowestPriceAsc(pageable);
			}
		}else if(order != null && order.equals("ratingDesc")) {
			if((keyword != null && !keyword.isEmpty()) || categoryId != null || price != null || average != null) {
				restaurantPage = restaurantService.findRestaurantByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThanOrderByAverageScoreDesc(keywordParam, categoryId, price, average, pageable);
//			}else if(categoryId != null) {
//				restaurantPage = restaurantService.findRestaurantByCategoryIdOrderByAverageScoreDesc(categoryId, pageable);
//			}else if(price != null) {
//				restaurantPage = restaurantService.findRestaurantByLowestPriceLessThanEqualOrderByAverageScoreDesc(price, pageable);
			}else {
				restaurantPage = restaurantService.findAllRestaurantByOrderByAverageScoreDesc(pageable);
			}
		}else if(order != null && order.equals("popularDesc")) {
			if((keyword != null && !keyword.isEmpty()) || categoryId != null || price != null || average != null) {
				restaurantPage = restaurantService.findRestaurantByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThanOrderByReservationCountDesc(keywordParam, categoryId, price, average, pageable);
//			}else if(categoryId != null) {
//				restaurantPage = restaurantService.findRestaurantByCategoryIdOrderByReservationCountDesc(categoryId, pageable);
//			}else if(price != null) {
//				restaurantPage = restaurantService.findRestaurantByLowestPriceLessThanEqualOrderByReservationCountDesc(price, pageable);
			}else {
				restaurantPage = restaurantService.findAllRestaurantByOrderByReservationCountDesc(pageable);
			}
		}
		
		model.addAttribute("restaurantPage", restaurantPage);
		model.addAttribute("categories", categories);
		model.addAttribute("order", order);
		model.addAttribute("keyword", keyword);
		model.addAttribute("price", price);
		model.addAttribute("average", average);
		model.addAttribute("categoryId", categoryId);
		
		return "restaurants/index";
	}
	
	@GetMapping("/{id}")
	public String show(@PathVariable(name = "id")Integer id,
			            @AuthenticationPrincipal UserDetailsImpl userDetailsImpl,
			            RedirectAttributes redirectAttributes,
			            Model model) {
		Optional<Restaurant> optionalRestaurant = restaurantService.findRestaurantById(id);
		
		if(optionalRestaurant.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗が存在しません。");
			
			return "redirect:/restaurants";
		}
		
		Restaurant restaurant = optionalRestaurant.get();
		
		Favorite favorite = null;
		Boolean isFavorite = false;
		
		if(userDetailsImpl != null) {
			User user = userDetailsImpl.getUser();
			
			if(favoriteService.isFavorite(restaurant, user)) {
				favorite = favoriteService.findFavoriteByRestaurantAndUser(restaurant, user);
				isFavorite = true;
			}
		}
			
		model.addAttribute("restaurant", restaurant);
		model.addAttribute("favorite", favorite);
		model.addAttribute("isFavorite", isFavorite);
		
		return "restaurants/show";
	}

}
