package com.example.nagoyameshi.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.nagoyameshi.entity.Restaurant;

public interface RestaurantRepository extends JpaRepository<Restaurant, Integer> {
	
	public Page<Restaurant> findByNameLike(String name, Pageable pageable);
	public Restaurant findFirstByOrderByIdDesc();
    public Page<Restaurant> findAllByOrderByCreatedAtDesc(Pageable pageable);
	public Page<Restaurant> findAllByOrderByLowestPriceAsc(Pageable pageable);
//	public Page<Restaurant> findByLowestPriceLessThanEqualOrderByCreatedAtDesc(Integer lowestPrice, Pageable pageable);
//	public Page<Restaurant> findByLowestPriceLessThanEqualOrderByLowestPriceAsc(Integer lowestPrice, Pageable pageable);
//	
	@Query("""
			SELECT DISTINCT r FROM Restaurant r 
			LEFT JOIN r.categoriesRestaurants cr 
			LEFT JOIN r.reviews rrv 
			WHERE  (:categoryId IS NULL OR cr.category.id = :categoryId)
			  AND (:price IS NULL OR r.lowestPrice >= :price)
			  AND (:keyword IS NULL OR r.name LIKE :keyword OR r.address LIKE :keyword OR cr.category.name LIKE :keyword)
			GROUP BY r.id 
			HAVING (:average IS NULL OR COALESCE(AVG(rrv.score),0) >= :average) 
			ORDER BY r.lowestPrice ASC			
			""")
	public Page<Restaurant> findByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThanOrderByLowestPriceAsc(
			@Param("keyword")String keyword,
            @Param("categoryId")Integer categoryId,
            @Param("price")Integer price,
            @Param("average")Integer average,
            Pageable pageable);

	@Query("""
			SELECT DISTINCT r
			FROM Restaurant r
			LEFT JOIN r.categoriesRestaurants cr
			LEFT JOIN r.reviews rrv
			WHERE (:categoryId IS NULL OR cr.category.id = :categoryId)
			  AND (:price IS NULL OR r.lowestPrice >= :price)
			  AND (:keyword IS NULL OR r.name LIKE :keyword OR r.address LIKE :keyword OR cr.category.name LIKE :keyword)
			GROUP BY r.id 
			HAVING (:average IS NULL OR COALESCE(AVG(rrv.score),0) >= :average) 
			ORDER BY r.createdAt DESC
			""")
	public Page<Restaurant> findByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThanOrderByCreatedAtDesc(@Param("keyword")String keyword,
			                                                                               @Param("categoryId")Integer categoryId,
			                                                                               @Param("price")Integer price,
			                                                                               @Param("average")Integer average,
			                                                                               Pageable pageable);
	
//	@Query("SELECT r FROM Restaurant r LEFT JOIN r.categoriesRestaurants cr WHERE cr.category.id = :category ORDER BY r.createdAt Desc ")
//	public Page<Restaurant> findByCategoryIdOrderByCreatedAtDesc(@Param("category")Integer category, Pageable pageable);
//	
//	@Query("SELECT r FROM Restaurant r LEFT JOIN r.categoriesRestaurants cr WHERE cr.category.id = :category ORDER BY r.lowestPrice ASC ")
//	public Page<Restaurant> findByCategoryIdOrderByLowestPriceAsc(@Param("category")Integer category, Pageable pageable);
//	
//	
	@Query("SELECT r FROM Restaurant r "
			+ "LEFT JOIN r.reviews rv "
			+ "GROUP BY r.id ORDER BY AVG(rv.score) DESC")
	public Page<Restaurant> findAllByOrderByAverageScoreDesc(Pageable pageable);
	
	@Query("""
			SELECT r FROM Restaurant r 
			LEFT JOIN r.categoriesRestaurants cr 
			LEFT JOIN r.reviews rrv 
			WHERE (:categoryId IS NULL OR cr.category.id = :categoryId) 
			  AND (:price IS NULL OR r.lowestPrice >= :price) 
			  AND (:keyword IS NULL OR r.name LIKE :keyword OR r.address LIKE :keyword OR cr.category.name LIKE :keyword)  
			GROUP BY r.id 
			HAVING (:average IS NULL OR COALESCE(AVG(rrv.score),0) >= :average) 
			ORDER BY AVG(rrv.score) DESC
			""")
	public Page<Restaurant> findByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThanOrderByAverageScoreDesc(
			@Param("keyword")String keyword,
            @Param("categoryId")Integer categoryId,
            @Param("price")Integer price,
            @Param("average")Integer average,
            Pageable pageable);
	
//	@Query("SELECT r FROM Restaurant r LEFT JOIN r.categoriesRestaurants cr "
//			+ "LEFT JOIN r.reviews rv "
//			+ "WHERE cr.category.id = :categoryId GROUP BY r.id ORDER BY AVG(rv.score) DESC")
//	public Page<Restaurant> findByCategoryIdOrderByAverageScoreDesc(@Param("categoryId")Integer categoryId,
//			                                                       Pageable pageable);
//	
//	@Query("SELECT r FROM Restaurant r "
//			+ "LEFT JOIN r.reviews rv "
//			+ "WHERE r.lowestPrice <= :lowest "
//			+ "GROUP BY r.id ORDER BY AVG(rv.score) DESC")
//	public Page<Restaurant> findByLowestPriceLessThanEqualOrderByAverageScoreDesc(@Param("lowest")Integer lowest,
//		                                                                           Pageable pageable  );
////	
	@Query("SELECT r FROM Restaurant r LEFT JOIN r.reservations rs GROUP BY r.id ORDER BY COUNT(rs) DESC")
	public Page<Restaurant> findAllByOrderByReservationCountDesc(Pageable pageable);	
	
	@Query("""
			SELECT r FROM Restaurant r 
			LEFT JOIN r.categoriesRestaurants cr 
			LEFT JOIN r.reservations rs 
			LEFT JOIN r.reviews rrv 
			WHERE (:categoryId IS NULL OR cr.category.id = :categoryId) 
			  AND (:price IS NULL OR r.lowestPrice >= :price) 
			  AND (:keyword IS NULL OR r.name LIKE :keyword OR r.address LIKE :keyword OR cr.category.name LIKE :keyword)   
			GROUP BY r.id 
			HAVING (:average IS NULL OR COALESCE(AVG(rrv.score),0) >= :average) 
			ORDER BY COUNT(rs) DESC
			
			""")
	public Page<Restaurant> findByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThanOrderByReservationCountDesc(
			@Param("keyword")String keyword,
            @Param("categoryId")Integer categoryId,
            @Param("price")Integer price,
            @Param("average")Integer average,
            Pageable pageable);
	
//	@Query("SELECT r FROM Restaurant r "
//			+ "LEFT JOIN r.categoriesRestaurants cr "
//			+ "LEFT JOIN r.reservations rs "
//			+ "WHERE cr.category.id = :categoryId "
//			+ "GROUP BY r.id ORDER BY COUNT(rs) DESC")
//	public Page<Restaurant> findByCategoryIdOrderByReservationCountDesc(@Param("categoryId")Integer categoryId, Pageable pageable);
//	
//	
//	
//	@Query("SELECT r FROM Restaurant r "
//			+ "LEFT JOIN r.reservations rs "
//			+ "WHERE r.lowestPrice <= :price "
//			+ "GROUP BY r.id ORDER BY COUNT(rs) DESC")
//	public Page<Restaurant> findByLowestPriceLessThanEqualOrderByReservationCountDesc(@Param("price")Integer price,Pageable pageable);
//	
	@Query("SELECT rh.dayIndex FROM RegularHoliday rh " +
	           "INNER JOIN rh.regularHolidaysRestaurants rhr " +
	           "INNER JOIN rhr.restaurant r " +
	           "WHERE r.id = :restaurantId")
	    public List<Integer> findDayIndexesByRestaurantId(@Param("restaurantId") Integer restaurantId); 
	
	
	
}
