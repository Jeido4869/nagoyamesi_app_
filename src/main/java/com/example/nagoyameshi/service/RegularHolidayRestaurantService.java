package com.example.nagoyameshi.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.nagoyameshi.entity.RegularHoliday;
import com.example.nagoyameshi.entity.RegularHolidayRestaurant;
import com.example.nagoyameshi.entity.Restaurant;
import com.example.nagoyameshi.repository.RegularHolidayRestaurantRepository;

@Service
public class RegularHolidayRestaurantService {
	
	private final RegularHolidayRestaurantRepository regularHolidayRestaurantRepository;
	private final RegularHolidayService regularHolidayService;
	
	public RegularHolidayRestaurantService(RegularHolidayRestaurantRepository regularHolidayRestaurantRepository, RegularHolidayService regularHolidayService) {
		this.regularHolidayRestaurantRepository = regularHolidayRestaurantRepository;
		this.regularHolidayService = regularHolidayService;
	}
	
	public List<Integer> findRegularHolidayIdsByRestaurant(Restaurant restaurant) {
		return regularHolidayRestaurantRepository.findRegularHolidayIdsByRestaurant(restaurant);
	}
	
	@Transactional
	public void createRegularHolidayRestaurants(List<Integer> regularHolidayIds, Restaurant restaurant) {
		for(Integer regularHolidayId : regularHolidayIds) {
			Optional<RegularHoliday> optionalRegularHoliday = regularHolidayService.findRegularHolidayByid(regularHolidayId);
			
			if(optionalRegularHoliday.isPresent()) {
				RegularHoliday regularHoliday = optionalRegularHoliday.get();
			    Optional<RegularHolidayRestaurant> optionalRegularHolidayRestaurant = regularHolidayRestaurantRepository.findByRestaurantAndRegularHoliday(restaurant, regularHoliday);
			    
			    if(optionalRegularHolidayRestaurant.isEmpty()) {
					RegularHolidayRestaurant regularHolidayRestaurant = new RegularHolidayRestaurant();
					regularHolidayRestaurant.setRestaurant(restaurant);
					regularHolidayRestaurant.setRegularHoliday(regularHoliday);
					regularHolidayRestaurantRepository.save(regularHolidayRestaurant);
			    }
			}
		}
	}
	
	@Transactional 
	public void syncRegularHolidaysRestaurant(List<Integer> editRegularHolidayIds, Restaurant restaurant) {
		List<RegularHolidayRestaurant> currentRegularHolidays = regularHolidayRestaurantRepository.findByRestaurant(restaurant);
		
		if(editRegularHolidayIds == null) {
			for(RegularHolidayRestaurant currentRegularHoliday : currentRegularHolidays) {
				regularHolidayRestaurantRepository.delete(currentRegularHoliday);
			}
		}else {
			
			for(RegularHolidayRestaurant currentRegularHoliday : currentRegularHolidays) {
				Integer currentRegularHolidayId = currentRegularHoliday.getRegularHoliday().getId();
				
				if(!editRegularHolidayIds.contains(currentRegularHolidayId)) {
					regularHolidayRestaurantRepository.delete(currentRegularHoliday);
				}
			}
			
			for(Integer editRegularHolidayId : editRegularHolidayIds) {
				Optional<RegularHoliday> optionalRegularHoliday = regularHolidayService.findRegularHolidayByid(editRegularHolidayId);
				
				if(optionalRegularHoliday.isPresent()) {
					RegularHoliday regularHoliday = optionalRegularHoliday.get();
					Optional<RegularHolidayRestaurant> optionalRegularHolidayRestaurant = regularHolidayRestaurantRepository.findByRestaurantAndRegularHoliday(restaurant, regularHoliday);
					
					if(optionalRegularHolidayRestaurant.isEmpty()) {
						RegularHolidayRestaurant regularHolidayRestaurant = new RegularHolidayRestaurant();
						regularHolidayRestaurant.setRestaurant(restaurant);
						regularHolidayRestaurant.setRegularHoliday(regularHoliday);
						regularHolidayRestaurantRepository.save(regularHolidayRestaurant);
					}
				}
			}
		}
		
	}

}
