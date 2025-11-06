package com.example.nagoyameshi.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.nagoyameshi.entity.Menu;
import com.example.nagoyameshi.entity.Restaurant;
import com.example.nagoyameshi.form.MenuEditForm;
import com.example.nagoyameshi.form.MenuRegisterForm;
import com.example.nagoyameshi.repository.MenuRepository;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Service
public class MenuService {
	
	private MenuRepository menuRepository;
	
	@Value("${aws.access-key}")
	private String accesskey;
	
	@Value("${aws.secret-key}")
	private String secretkey;
	
	@Value("${aws.region}")
	private String region;
	
	@Value("${aws.s3.bucket}")
	private String buketName;
	
	private S3Client s3Client;
	
	private void initS3Client() {
		if(s3Client == null) {
			AwsBasicCredentials awsCrendentil = AwsBasicCredentials.create(accesskey, secretkey);
			s3Client = S3Client.builder()
					      .region(Region.of(region))
					      .credentialsProvider(StaticCredentialsProvider.create(awsCrendentil))
					      .build();
		}
	}
	
	public MenuService(MenuRepository menuRepository) {
		this.menuRepository = menuRepository;
	}
	
	public Optional<Menu> findMenuById(Integer menuId){
		return menuRepository.findById(menuId);
	}
	
	public List<Menu> findMenusByRestaurantOrderByCreatedAtAsc(Restaurant restaurant){
		return menuRepository.findByRestaurantOrderByCreatedAtDesc(restaurant);
	}
	
	public List<Menu> findMenuByRestaurantAndNameLikeOrderByCreatedAtDesc(Restaurant restaurant, String name){
		return menuRepository.findByRestaurantAndNameLikeOrderByCreatedAtDesc(restaurant, name);
	}
	
	public List<Menu> findMenusByRestaurantOrderByPriceDesc(Restaurant restaurant){
		return menuRepository.findByRestaurantOrderByPriceDesc(restaurant);
	}
	
	public Menu findMenuByRestaurantAndName(Restaurant restaurant, Menu menu) {
		return menuRepository.findByRestaurantAndName(restaurant, menu.getName());
	}
	
	public boolean IsNotMenuExists(Restaurant restaurant, Menu menu) {
		return menuRepository.findByRestaurantAndName(restaurant, menu.getName()) == null;
	}
	
	@Transactional
	public void createMenu(Restaurant restaurant, MenuRegisterForm menuRegisterForm) {
		Menu menu = new Menu();
		
		menu.setName(menuRegisterForm.getName());
		
		menu.setRestaurant(restaurant);
		
		if(menuRegisterForm.getPrice() != null) {
			menu.setPrice(menuRegisterForm.getPrice());
		}
		
		// S3に画像をアップロード
		if (!menuRegisterForm.getImageFile().isEmpty()) { // ファイルが選択されているか確認
			try {
			    // ▼ 1. S3クライアントを初期化
			    //    （まだ生成されていない場合のみ初期化される想定のヘルパーメソッド）
			    initS3Client();

			    // ▼ 2. 元のファイル名を取得（例: "ramen.jpg"）
			    String imageName = menuRegisterForm.getImageFile().getOriginalFilename();

			    // ▼ 3. ファイル名の重複を避けるため、ランダムな名前を生成
			    //    例: "a1b2c3d4e5f6_ramen.jpg"
			    String hashedImageName = generateNewFileName(imageName);

			    // ▼ 4. 一時ファイルを作成して、アップロードされたファイルをそこに保存
			    //    S3は「ファイルパス」か「ストリーム」を受け取るため、ローカルに一時的に置く
			    Path tempFile = Files.createTempFile("upload-", imageName);
			    menuRegisterForm.getImageFile().transferTo(tempFile.toFile());

			    // ▼ 5. PutObjectRequestを作成
			    //    - bucket: バケット名
			    //    - key: S3上でのファイル名
			    //    - contentType: MIMEタイプ（例: image/jpeg）
			    //    - acl: "public-read" によりインターネット公開可（バケットポリシーでも許可が必要）
			    PutObjectRequest putObjectRequest = PutObjectRequest.builder()
			            .bucket(buketName)
			            .key(hashedImageName)
			            .contentType(menuRegisterForm.getImageFile().getContentType())
			            .build();

			    // ▼ 6. S3にファイルをアップロード
			    //    putObject(リクエスト, ローカルファイルパス)
			    PutObjectResponse putObjectResponse = s3Client.putObject(putObjectRequest, tempFile);

			    // ▼ 7. 公開URLを生成してエンティティにセット
			    //    例: http://test4628.s3.ap-northeast-1.amazonaws.com/a1b2c3d4e5f6_ramen.jpg
			    String imageUrl = String.format("http://%s.s3.%s.amazonaws.com/%s", buketName, region, hashedImageName);
			    menu.setImage(imageUrl);

			    // ▼ 8. 一時ファイルを削除（ローカル領域をクリーンに保つ）
			    Files.delete(tempFile);

			   } catch (IOException e) {
			    // ▼ 9. ファイル転送やS3アップロード中にエラーが起きた場合の例外処理
			        e.printStackTrace();
			   }

		}
		
		menuRepository.save(menu);
		
	}
	
	@Transactional
	public void updateMenu(MenuEditForm menuEditForm, Menu menu) {
		
		menu.setName(menuEditForm.getName());
		
		menu.setPrice(menuEditForm.getPrice());

		// S3に画像をアップロード
		if (!menuEditForm.getImageFile().isEmpty()) { // ファイルが選択されているか確認
			try {
			    // ▼ 1. S3クライアントを初期化
			    //    （まだ生成されていない場合のみ初期化される想定のヘルパーメソッド）
			    initS3Client();

			    // ▼ 2. 元のファイル名を取得（例: "ramen.jpg"）
			    String imageName = menuEditForm.getImageFile().getOriginalFilename();

			    // ▼ 3. ファイル名の重複を避けるため、ランダムな名前を生成
			    //    例: "a1b2c3d4e5f6_ramen.jpg"
			    String hashedImageName = generateNewFileName(imageName);

			    // ▼ 4. 一時ファイルを作成して、アップロードされたファイルをそこに保存
			    //    S3は「ファイルパス」か「ストリーム」を受け取るため、ローカルに一時的に置く
			    Path tempFile = Files.createTempFile("upload-", imageName);
			    menuEditForm.getImageFile().transferTo(tempFile.toFile());

			    // ▼ 5. PutObjectRequestを作成
			    //    - bucket: バケット名
			    //    - key: S3上でのファイル名
			    //    - contentType: MIMEタイプ（例: image/jpeg）
			    //    - acl: "public-read" によりインターネット公開可（バケットポリシーでも許可が必要）
			    PutObjectRequest putObjectRequest = PutObjectRequest.builder()
			            .bucket(buketName)
			            .key(hashedImageName)
			            .contentType(menuEditForm.getImageFile().getContentType())
			            .build();

			    // ▼ 6. S3にファイルをアップロード
			    //    putObject(リクエスト, ローカルファイルパス)
			    PutObjectResponse putObjectResponse = s3Client.putObject(putObjectRequest, tempFile);

			    // ▼ 7. 公開URLを生成してエンティティにセット
			    //    例: http://test4628.s3.ap-northeast-1.amazonaws.com/a1b2c3d4e5f6_ramen.jpg
			    String imageUrl = String.format("http://%s.s3.%s.amazonaws.com/%s", buketName, region, hashedImageName);
			    menu.setImage(imageUrl);

			    // ▼ 8. 一時ファイルを削除（ローカル領域をクリーンに保つ）
			    Files.delete(tempFile);

			   } catch (IOException e) {
			    // ▼ 9. ファイル転送やS3アップロード中にエラーが起きた場合の例外処理
			        e.printStackTrace();
			   }
		}

	}
	
	@Transactional
	public void deleteMenu(Menu menu) {
		
		if(menu.getImage() != null && !menu.getImage().isEmpty()) {
			try {
				s3Client.deleteObject(b -> b.bucket(buketName).key(menu.getImage()));
			}catch(S3Exception e) {
				System.err.println("S3エラー：" + e.awsErrorDetails().errorMessage());
			}catch(Exception e) {
				e.printStackTrace();
			}
		}
		
		menuRepository.delete(menu);
	}
	
	public String generateNewFileName(String imagename) {
		String ext = "";
		int dotIndex = imagename.lastIndexOf(".");
		if(dotIndex >= 0) {
			ext = imagename.substring(dotIndex);
		}
		String hashName = UUID.randomUUID().toString() + ext;
		
		return hashName;
		
	}

}
