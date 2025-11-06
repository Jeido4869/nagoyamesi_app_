package com.example.nagoyameshi.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.nagoyameshi.entity.Category;
import com.example.nagoyameshi.entity.CategoryRestaurant;
import com.example.nagoyameshi.entity.Restaurant;
import com.example.nagoyameshi.repository.CategoryRestaurantRepository;

@Service
public class CategoryRestaurantService {
	
	private final CategoryRestaurantRepository categoryRestaurantRepository;
	private final CategoryService categoryService;
	
	public CategoryRestaurantService(CategoryRestaurantRepository categoryRestaurantRepository, CategoryService categoryService) {
		this.categoryRestaurantRepository = categoryRestaurantRepository;
		this.categoryService = categoryService;

	}
	
	public List<Integer> findCategoryIdsByRestaurantOrderByIdAsc(Restaurant restaurant){
		return categoryRestaurantRepository.findCategoryIdsByRestaurantOrderByIdAsc(restaurant);
	}
	
	@Transactional
	public void createCategoriesRestaurants(List<Integer> categoriesids, Restaurant restaurant) {
		for(Integer id : categoriesids) {
		    if(id != null) {	
				Optional<Category> optionalCategory = categoryService.findCategoryByid(id);
				if (!optionalCategory.isEmpty()) {
					Category category = optionalCategory.get();
					Optional<CategoryRestaurant> optionalCategoryRestaurant = categoryRestaurantRepository.findByRestaurantAndCategory(restaurant, category);
					
					if(optionalCategoryRestaurant.isEmpty()) {
						CategoryRestaurant categoryRestaurant = new CategoryRestaurant();
						categoryRestaurant.setRestaurant(restaurant);
						categoryRestaurant.setCategory(category);
						
						categoryRestaurantRepository.save(categoryRestaurant);
						
					}
				}
			}
		}


	}
	
	@Transactional
	public void syncCategoriesRestaurants(List<Integer> categoriesEditids, Restaurant restaurant) {
		List<CategoryRestaurant> currentCategoriesRestaurants = categoryRestaurantRepository.findByRestaurantOrderByIdAsc(restaurant);
		
		if(categoriesEditids == null) {
			
			for(CategoryRestaurant currentCategoryRestaurant : currentCategoriesRestaurants) {
				categoryRestaurantRepository.delete(currentCategoryRestaurant);
			}
		}else {
			for(CategoryRestaurant cuurentCategoriesRestaurant : currentCategoriesRestaurants) {
				if(!categoriesEditids.contains(cuurentCategoriesRestaurant.getCategory().getId())) {
					categoryRestaurantRepository.deleteById(cuurentCategoriesRestaurant.getId());
				}
			}
			
			for(Integer categoriesEditid : categoriesEditids) {
				if(categoriesEditid != null) {
					Optional<Category> optionalCategory = categoryService.findCategoryByid(categoriesEditid);
					
					if(optionalCategory.isPresent()) {
						Category category = optionalCategory.get();
						
						Optional<CategoryRestaurant> optionalCategoryRestaurant = categoryRestaurantRepository.findByRestaurantAndCategory(restaurant, category);
						
						if(optionalCategoryRestaurant.isEmpty()) {
							CategoryRestaurant categoryRestaurant = new CategoryRestaurant();
							categoryRestaurant.setRestaurant(restaurant);
							categoryRestaurant.setCategory(category);
							categoryRestaurantRepository.save(categoryRestaurant);
						}
					}
				}
			}
			
			
		}
		
	}
}
