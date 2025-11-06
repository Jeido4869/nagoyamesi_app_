package com.example.nagoyameshi.repository;



import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.nagoyameshi.entity.Menu;
import com.example.nagoyameshi.entity.Restaurant;

public interface MenuRepository extends JpaRepository<Menu, Integer> {
	
	public List<Menu> findByRestaurantAndNameLikeOrderByCreatedAtDesc(Restaurant restaurant, String name);
	public List<Menu> findByRestaurantOrderByPriceDesc(Restaurant restaurant);
	public Optional<Menu> findById(Integer menuId);
	public Menu findByRestaurantAndName(Restaurant restaurant, String name);
	public List<Menu> findByRestaurantOrderByCreatedAtDesc(Restaurant restaurant);
}
