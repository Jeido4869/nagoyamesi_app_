package com.example.nagoyameshi.service;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.nagoyameshi.entity.Restaurant;
import com.example.nagoyameshi.entity.Review;
import com.example.nagoyameshi.entity.User;
import com.example.nagoyameshi.form.ReviewEditForm;
import com.example.nagoyameshi.form.ReviewRegisterForm;
import com.example.nagoyameshi.repository.ReviewRepository;

@Service
public class ReviewService {
	
	private final ReviewRepository reviewRepository;
	
	public ReviewService(ReviewRepository reviewRepository) {
		this.reviewRepository = reviewRepository; 
	}
	
	public Optional<Review> findReviewById(Integer id){
		return reviewRepository.findById(id);
	}
	
	public Page<Review> findAllReviewByRestaurantOrderByCreatedAtDesc(Restaurant restaurant, Pageable pageable){
		return reviewRepository.findAllByRestaurantOrderByCreatedAtDesc(restaurant, pageable);
	}
	
	public Long countReviews() { 
		return reviewRepository.count();
	}
	
	public Review findFirstReviewByOrderByIdDesc() {
		return reviewRepository.findFirstByOrderByIdDesc();
	}
	
	@Transactional
	public void createReview(ReviewRegisterForm reviewRegisterForm, User user, Restaurant restaurant) {
		Review review = new Review();
		
	    review.setScore(reviewRegisterForm.getScore());
	    review.setContent(reviewRegisterForm.getContent());
	    review.setRestaurant(restaurant);
	    review.setUser(user);
	    
	    reviewRepository.save(review);
	}
	
	@Transactional
	public void updateReview(ReviewEditForm reviewEditForm, Review review) {
		review.setContent(reviewEditForm.getContent());
		review.setScore(reviewEditForm.getScore());
		
		reviewRepository.save(review);		
	}
	
	@Transactional
	public void deleteReview(Review review) {
		reviewRepository.delete(review);
	}
	
	public boolean hasUserAlreadyREviewed(Restaurant restaurant, User user) {
		Review review = reviewRepository.findByRestaurantAndUser(restaurant, user);
		return review != null;
	}

}
