package com.example.nagoyameshi.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.example.nagoyameshi.entity.Restaurant;
import com.example.nagoyameshi.form.RestaurantEditForm;
import com.example.nagoyameshi.form.RestaurantRegisterForm;
import com.example.nagoyameshi.repository.RestaurantRepository;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;


@Service
public class RestaurantService {
	
	private final RestaurantRepository restaurantRepository;
	private final CategoryRestaurantService categoryRestaurantService;
	private final RegularHolidayRestaurantService regularHolidayRestaurantService;
	
	@Value("${aws.access-key}")
	private String accesskey;
	
	@Value("${aws.secret-key}")
	private String secretkey;
	
	@Value("${aws.region}")
	private String region;
	
	@Value("${aws.s3.bucket}")
	private String buketName;
	
	private S3Client s3Client;
	
	public RestaurantService(RestaurantRepository restaurantRepository, CategoryRestaurantService categoryRestaurantService, RegularHolidayRestaurantService regularHolidayRestaurantService) {
		this.restaurantRepository = restaurantRepository;
		this.categoryRestaurantService = categoryRestaurantService;
		this.regularHolidayRestaurantService = regularHolidayRestaurantService;
	}
	
	private void initS3Client() {
		if(s3Client == null) {
			AwsBasicCredentials awsCrendentil = AwsBasicCredentials.create(accesskey, secretkey);
			s3Client = S3Client.builder()
					      .region(Region.of(region))
					      .credentialsProvider(StaticCredentialsProvider.create(awsCrendentil))
					      .build();
		}
	}
	
	public Page<Restaurant> findAllRestaurants(Pageable pageable){
		return restaurantRepository.findAll(pageable);
	}
	
	public Page<Restaurant> findRestaurantsByNameLike(String keyword, Pageable pageable){
		return restaurantRepository.findByNameLike("%" + keyword + "%", pageable);
	}
	
	public Optional<Restaurant> findRestaurantById(Integer id) {
		return restaurantRepository.findById(id);
	}
	
	public long countRestaurants() {
		return restaurantRepository.count();
	}
	
	public Restaurant findFirstRestaurantByOrderByIdDesc() {
		return restaurantRepository.findFirstByOrderByIdDesc();
	}
	
	public Page<Restaurant> findAllByRestaurantOrderByCreatedAtDesc(Pageable pageable){
		return restaurantRepository.findAllByOrderByCreatedAtDesc(pageable);
	}
	
	@Transactional
	public void createRestaurant(RestaurantRegisterForm restaurantRegisterForm) {
		Restaurant restaurant = new Restaurant();
		List<Integer> categoryIds = restaurantRegisterForm.getCategoryIds();
		List<Integer> regularHolidayIds = restaurantRegisterForm.getRegularHolidayIds();
		
		restaurant.setName(restaurantRegisterForm.getName());
		
		// S3に画像をアップロード
		if (!restaurantRegisterForm.getImageFile().isEmpty()) { // ファイルが選択されているか確認
			try {
			    // ▼ 1. S3クライアントを初期化
			    //    （まだ生成されていない場合のみ初期化される想定のヘルパーメソッド）
			    initS3Client();

			    // ▼ 2. 元のファイル名を取得（例: "ramen.jpg"）
			    String imageName = restaurantRegisterForm.getImageFile().getOriginalFilename();

			    // ▼ 3. ファイル名の重複を避けるため、ランダムな名前を生成
			    //    例: "a1b2c3d4e5f6_ramen.jpg"
			    String hashedImageName = generateNewFileName(imageName);

			    // ▼ 4. 一時ファイルを作成して、アップロードされたファイルをそこに保存
			    //    S3は「ファイルパス」か「ストリーム」を受け取るため、ローカルに一時的に置く
			    Path tempFile = Files.createTempFile("upload-", imageName);
			    restaurantRegisterForm.getImageFile().transferTo(tempFile.toFile());

			    // ▼ 5. PutObjectRequestを作成
			    //    - bucket: バケット名
			    //    - key: S3上でのファイル名
			    //    - contentType: MIMEタイプ（例: image/jpeg）
			    //    - acl: "public-read" によりインターネット公開可（バケットポリシーでも許可が必要）
			    PutObjectRequest putObjectRequest = PutObjectRequest.builder()
			            .bucket(buketName)
			            .key(hashedImageName)
			            .contentType(restaurantRegisterForm.getImageFile().getContentType())
			            .build();

			    // ▼ 6. S3にファイルをアップロード
			    //    putObject(リクエスト, ローカルファイルパス)
			    PutObjectResponse putObjectResponse = s3Client.putObject(putObjectRequest, tempFile);

			    // ▼ 7. 公開URLを生成してエンティティにセット
			    //    例: http://test4628.s3.ap-northeast-1.amazonaws.com/a1b2c3d4e5f6_ramen.jpg
			    String imageUrl = String.format("http://%s.s3.%s.amazonaws.com/%s", buketName, region, hashedImageName);
			    restaurant.setImage(imageUrl);

			    // ▼ 8. 一時ファイルを削除（ローカル領域をクリーンに保つ）
			    Files.delete(tempFile);

			} catch (IOException e) {
			    // ▼ 9. ファイル転送やS3アップロード中にエラーが起きた場合の例外処理
			    e.printStackTrace();
			}

		}

		
		restaurant.setDescription(restaurantRegisterForm.getDescription());
		restaurant.setLowestPrice(restaurantRegisterForm.getLowestPrice());
		restaurant.setHighestPrice(restaurantRegisterForm.getHighestPrice());
		restaurant.setPostalCode(restaurantRegisterForm.getPostalCode());
		restaurant.setAddress(restaurantRegisterForm.getAddress());
		restaurant.setOpeningTime(restaurantRegisterForm.getOpeningTime());
		restaurant.setClosingTime(restaurantRegisterForm.getClosingTime());
		restaurant.setSeatingCapacity(restaurantRegisterForm.getSeatingCapacity());

		restaurantRepository.save(restaurant);
		
		if(categoryIds != null) {
			categoryRestaurantService.createCategoriesRestaurants(categoryIds, restaurant);
		}
		
		if(regularHolidayIds != null) {
			regularHolidayRestaurantService.createRegularHolidayRestaurants(regularHolidayIds, restaurant);
		}
		
	}
	
	@Transactional
	public void updateRestaurant(RestaurantEditForm restaurantEditForm, Restaurant restaurant) {
		restaurant.setName(restaurantEditForm.getName());
		
		if(!restaurantEditForm.getImageFile().isEmpty()) {
			try {
			    // ▼ 1. S3クライアントを初期化
			    //    （まだ生成されていない場合のみ初期化される想定のヘルパーメソッド）
			    initS3Client();

			    // ▼ 2. 元のファイル名を取得（例: "ramen.jpg"）
			    String imageName = restaurantEditForm.getImageFile().getOriginalFilename();

			    // ▼ 3. ファイル名の重複を避けるため、ランダムな名前を生成
			    //    例: "a1b2c3d4e5f6_ramen.jpg"
			    String hashedImageName = generateNewFileName(imageName);

			    // ▼ 4. 一時ファイルを作成して、アップロードされたファイルをそこに保存
			    //    S3は「ファイルパス」か「ストリーム」を受け取るため、ローカルに一時的に置く
			    Path tempFile = Files.createTempFile("upload-", imageName);
			    restaurantEditForm.getImageFile().transferTo(tempFile.toFile());

			    // ▼ 5. PutObjectRequestを作成
			    //    - bucket: バケット名
			    //    - key: S3上でのファイル名
			    //    - contentType: MIMEタイプ（例: image/jpeg）
			    //    - acl: "public-read" によりインターネット公開可（バケットポリシーでも許可が必要）
			    PutObjectRequest putObjectRequest = PutObjectRequest.builder()
			            .bucket(buketName)
			            .key(hashedImageName)
			            .contentType(restaurantEditForm.getImageFile().getContentType())
			            .build();

			    // ▼ 6. S3にファイルをアップロード
			    //    putObject(リクエスト, ローカルファイルパス)
			    PutObjectResponse putObjectResponse = s3Client.putObject(putObjectRequest, tempFile);

			    // ▼ 7. 公開URLを生成してエンティティにセット
			    //    例: http://test4628.s3.ap-northeast-1.amazonaws.com/a1b2c3d4e5f6_ramen.jpg
			    String imageUrl = String.format("http://%s.s3.%s.amazonaws.com/%s", buketName, region, hashedImageName);
			    restaurant.setImage(imageUrl);

			    // ▼ 8. 一時ファイルを削除（ローカル領域をクリーンに保つ）
			    Files.delete(tempFile);

			} catch (IOException e) {
			    // ▼ 9. ファイル転送やS3アップロード中にエラーが起きた場合の例外処理
			    e.printStackTrace();
			}

		}
		
		restaurant.setDescription(restaurantEditForm.getDescription());
		restaurant.setLowestPrice(restaurantEditForm.getLowestPrice());
		restaurant.setHighestPrice(restaurantEditForm.getHighestPrice());
		restaurant.setPostalCode(restaurantEditForm.getPostalCode());
		restaurant.setAddress(restaurantEditForm.getAddress());
		restaurant.setOpeningTime(restaurantEditForm.getOpeningTime());
		restaurant.setClosingTime(restaurantEditForm.getClosingTime());
		restaurant.setSeatingCapacity(restaurantEditForm.getSeatingCapacity());
		
		restaurantRepository.save(restaurant);
		
		categoryRestaurantService.syncCategoriesRestaurants(restaurantEditForm.getCategoryIds(), restaurant);
		
		regularHolidayRestaurantService.syncRegularHolidaysRestaurant(restaurantEditForm.getRegularHolidayIds(), restaurant);
	}
	
	@Transactional
	public void deleteRestaurant(Restaurant restaurant) {
		
		try {
			s3Client.deleteObject(b -> b.bucket(buketName).key(restaurant.getImage()));
		}catch(S3Exception e) {
			System.err.println("S3エラー：" + e.awsErrorDetails().errorMessage());
		}catch(Exception e) {
			e.printStackTrace();
		}
		restaurantRepository.delete(restaurant);
	}
	
//	ランダムファイル名作成
	public String generateNewFileName(String imageName) {
		String ext = "";
		int dotIndex = imageName.lastIndexOf('.');
		if (dotIndex >= 0) {
			ext = imageName.substring(dotIndex);
		}
		String hashName = UUID.randomUUID().toString() + ext;
		
		return hashName;
	}
	
	public void copyImageFile(MultipartFile imageFile, Path filePath) {
		try {
			Files.copy(imageFile.getInputStream(), filePath);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	
	public boolean isValidPrices(Integer lowestPrice, Integer highestPrice) {
		return lowestPrice <= highestPrice;
	}
	
	public boolean isValidBusinessHours(LocalTime openingTime, LocalTime closingTime) {
		return closingTime.isAfter(openingTime);
	}
	
	public Page<Restaurant> findAllRestaurantsByOrderByCreatedAtDesc(Pageable pageable){
		return restaurantRepository.findAllByOrderByCreatedAtDesc(pageable);
	}
//	
	public Page<Restaurant> findAllRestaurantsByOrderByLowestPriceAsc(Pageable pageable){
		return restaurantRepository.findAllByOrderByLowestPriceAsc(pageable);
	}
//	
//	public Page<Restaurant> findRestaurantsByLowestPriceLessThanOrderByCreatedAtDesc(Integer lowestPrice, Pageable pageable){
//		return restaurantRepository.findByLowestPriceLessThanEqualOrderByCreatedAtDesc(lowestPrice, pageable);
//	}
//	
//	public Page<Restaurant> findByRestaurantsByLowestPriceLessThanOrderByLowestPriceAsc(Integer lowestPrice, Pageable pageable){
//		return restaurantRepository.findByLowestPriceLessThanEqualOrderByLowestPriceAsc(lowestPrice, pageable);
//	}
	
	public Page<Restaurant> findRestaurantByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThanOrderByCreatedAtDesc(String keyword, Integer categoryId, Integer price, Integer average, Pageable pageable){
		return restaurantRepository.findByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThanOrderByCreatedAtDesc(keyword, categoryId, price ,average, pageable);
	}
	
	public Page<Restaurant> findRestaurantByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThaneOrderByLowestPriceAsc(String keyword,Integer categoryId, Integer price, Integer average, Pageable pageable){
		return restaurantRepository.findByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThanOrderByLowestPriceAsc(keyword, categoryId, price, average, pageable);
	}
	
//	public Page<Restaurant> findRestaurantsByCategoryIdOrderByCreatedAtDesc(Integer categoryId, Pageable pageable){
//		return restaurantRepository.findByCategoryIdOrderByCreatedAtDesc(categoryId, pageable);
//	}
//	
//	public Page<Restaurant> findRestaurantsByCategoryIdOrderByLowestPriceAsc(Integer categoryId, Pageable pageable){
//		return restaurantRepository.findByCategoryIdOrderByLowestPriceAsc(categoryId, pageable);
//	}
//	
	public Page<Restaurant> findAllRestaurantByOrderByAverageScoreDesc(Pageable pageable){
		return restaurantRepository.findAllByOrderByAverageScoreDesc(pageable);
	}
	
	public Page<Restaurant> findRestaurantByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThanOrderByAverageScoreDesc(String keyword,Integer categoryId, Integer price, Integer average, Pageable pageable){
		return restaurantRepository.findByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThanOrderByAverageScoreDesc(keyword, categoryId, price, average, pageable);
	}
	
//	public Page<Restaurant> findRestaurantByCategoryIdOrderByAverageScoreDesc(Integer categoryId, Pageable pageable){
//		return restaurantRepository.findByCategoryIdOrderByAverageScoreDesc(categoryId, pageable);
//	}
//	
//	public Page<Restaurant> findRestaurantByLowestPriceLessThanEqualOrderByAverageScoreDesc(Integer loestPrice, Pageable pageable){
//		return restaurantRepository.findByLowestPriceLessThanEqualOrderByAverageScoreDesc(loestPrice, pageable);
//	}
//	
	public Page<Restaurant> findAllRestaurantByOrderByReservationCountDesc(Pageable pageable){
		return restaurantRepository.findAllByOrderByReservationCountDesc(pageable);
	}
	
	public Page<Restaurant> findRestaurantByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThanOrderByReservationCountDesc(String keyword, Integer categoryId, Integer price, Integer average, Pageable pageable){
	    return restaurantRepository.findByNameLikeOrAddressLikeOrCategoryNameLikeAndCategoryidAndLowestPriceLessThanOrderByReservationCountDesc(keyword, categoryId, price, average, pageable);
	}
	
//	public Page<Restaurant> findRestaurantByCategoryIdOrderByReservationCountDesc(Integer categoryId, Pageable pageable){
//		return restaurantRepository.findByCategoryIdOrderByReservationCountDesc(categoryId, pageable);
//	}
//	
//	public Page<Restaurant> findRestaurantByLowestPriceLessThanEqualOrderByReservationCountDesc(Integer price, Pageable pageable){
//		return restaurantRepository.findByLowestPriceLessThanEqualOrderByReservationCountDesc(price, pageable);
//	}
//	
	public List<Integer> findDayIndexesByRestaurantId(Integer restaurantId){
		return restaurantRepository.findDayIndexesByRestaurantId(restaurantId);
	}
}
