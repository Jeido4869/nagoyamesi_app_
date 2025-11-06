package com.example.nagoyameshi.entity;

import java.beans.Transient;
import java.sql.Timestamp;
import java.time.LocalTime;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import lombok.Data;
import lombok.ToString;

@Entity
@Table(name = "restaurants")
@Data
@ToString(exclude = {"categoriesRestaurants", "regularHolidaysRestaurants", "reviews", "reservations", "favorites", "menus"})
public class Restaurant {
	
	@Id 
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Integer id;

	@Column(name = "name")
	private String name;
	
	@Column(name = "image")
	private String image;
	
	@Column(name = "description")
	private String description;
	
	@Column(name = "lowest_price")
	private Integer lowestPrice;
	
	@Column(name = "highest_price")
	private Integer highestPrice;
	
	@Column(name = "postal_code")
	private String postalCode;
	
	@Column(name = "address")
	private String address;
	
	@Column(name = "opening_time")
	private LocalTime openingTime;
	
	@Column(name = "closing_time")
	private LocalTime closingTime;
	
	@Column(name = "seating_capacity")
	private Integer seatingCapacity;
	
	@Column(name = "created_at", insertable = false, updatable = false)
	private Timestamp createdAt;
	
	@Column(name = "updated_at", insertable = false, updatable = false)
	private Timestamp updatedAt;
	
	@OneToMany(mappedBy = "restaurant", fetch = FetchType.EAGER, cascade = CascadeType.REMOVE)
	@OrderBy("id ASC")
	private List<CategoryRestaurant> categoriesRestaurants; 
	
	@OneToMany(mappedBy = "restaurant", fetch = FetchType.EAGER, cascade = CascadeType.REMOVE)
	@OrderBy("id ASC")
	private List<RegularHolidayRestaurant> regularHolidaysRestaurants;
	
	@OneToMany(mappedBy = "restaurant", fetch = FetchType.EAGER, cascade = CascadeType.REMOVE)
	@OrderBy("id ASC")
	private List<Review> reviews;
	
	@OneToMany(mappedBy = "restaurant", fetch = FetchType.EAGER, cascade = CascadeType.REMOVE)
	@OrderBy("id ASC")
	private List<Reservation> reservations;
	
	@OneToMany(mappedBy = "restaurant", fetch = FetchType.EAGER, cascade = CascadeType.REMOVE)
	private List<Favorite> favorites; 
	
	@OneToMany(mappedBy = "restaurant", fetch = FetchType.EAGER, cascade = CascadeType.REMOVE)
	private List<Menu> menus;
	
	// エンティティの永続化対象外にするアノテーション（DBにはマッピングしない）
	@Transient 
	// レビューの平均スコアを計算して返すゲッター
	public Double getAverageScore() {
	    // reviewsコレクションからスコアを取り出して平均値を求める
	    Double averageScore = reviews.stream() // Stream<Review>を取得
	                                 // ReviewオブジェクトのgetScore()をint値として取得
	                                 .mapToInt(Review::getScore)
	                                 // ストリーム内のスコアの平均値を計算
	                                 .average()
	                                 // レビューがない場合はデフォルトで0.0を返す
	                                 .orElse(0.0);
	    // 平均スコアを返す
	    return averageScore;
	}
}
