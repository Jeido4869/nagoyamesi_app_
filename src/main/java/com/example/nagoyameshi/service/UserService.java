package com.example.nagoyameshi.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.nagoyameshi.entity.Role;
import com.example.nagoyameshi.entity.User;
import com.example.nagoyameshi.form.SignupForm;
import com.example.nagoyameshi.form.UserEditForm;
import com.example.nagoyameshi.repository.RoleRepository;
import com.example.nagoyameshi.repository.UserRepository;

@Service
public class UserService {

	
	private final UserRepository userRepository;
	private final RoleRepository roleRepository;
	private final PasswordEncoder passwordEncoder;
	
	
	public UserService(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.passwordEncoder = passwordEncoder;
	}
	
	@Transactional
	public User createUser(SignupForm signupForm) {
		User user = new User();
		Role role = roleRepository.findByName("ROLE_FREE_MEMBER");
		
		user.setName(signupForm.getName());
		user.setFurigana(signupForm.getFurigana());
		user.setPostalCode(signupForm.getPostalCode());
		user.setAddress(signupForm.getAddress());
		user.setPhoneNumber(signupForm.getPhoneNumber());
		
		if(!signupForm.getBirthday().isEmpty()) {
			user.setBirthday(LocalDate.parse(signupForm.getBirthday(),DateTimeFormatter.ofPattern("yyyyMMdd")));
		} else {
			user.setBirthday(null);
		}
		
		if (!signupForm.getOccupation().isEmpty()) {
			user.setOccupation(signupForm.getOccupation());
		}else {
			user.setOccupation(null);
		}
		
		user.setEmail(signupForm.getEmail());
		user.setPassword(passwordEncoder.encode(signupForm.getPassword()));
		user.setRole(role);
		user.setEnabled(false);
		
		return userRepository.save(user);
	}
	
	public boolean isEmailRegistered(String email) {
		User user = userRepository.findByEmail(email);
		return user != null;
	}
	
	public boolean isSamePassword(String password, String passwordConfirmation) {
		return password.equals(passwordConfirmation);
	}
	
	public void enableUser(User user) {
		user.setEnabled(true);
		userRepository.save(user);
	}
	
	public Page<User>findAllUsers(Pageable pageable){
		return userRepository.findAll(pageable);
	}
	
	public Page<User> findUsersByNameLikeOrFuriganaLike(String nameKeyword, String furiganaKeyword, Pageable pageable){
		return userRepository.findByNameLikeOrFuriganaLike("%" + nameKeyword + "%", "%" + furiganaKeyword + "%", pageable);
	}
	
	public Optional<User> findUserById(Integer id) {
		return userRepository.findById(id);
	}
	
	@Transactional
	public void updateUser(User user, UserEditForm userEditForm) {
		
		user.setName(userEditForm.getName());
		user.setFurigana(userEditForm.getFurigana());
		user.setPostalCode(userEditForm.getPostalCode());
		user.setAddress(userEditForm.getAddress());
		user.setPhoneNumber(userEditForm.getPhoneNumber());
		if(!userEditForm.getBirthday().isEmpty()) {
			user.setBirthday(LocalDate.parse(userEditForm.getBirthday(), DateTimeFormatter.ofPattern("yyyyMMdd")));
		}else {
			user.setBirthday(null);
		}
		
		if(!userEditForm.getOccupation().isEmpty()) {
			user.setOccupation(userEditForm.getOccupation());
		}else {
			user.setOccupation(null);
		}
		
		if(isEmailChanged(userEditForm.getEmail(), user.getEmail())) {
			user.setEmail(userEditForm.getEmail());
		}
		
		userRepository.save(user);
		
	}
	
	public boolean isEmailChanged(String newEmail, String oldEmail) {
		return !newEmail.equals(oldEmail);
	}
	
	public User findUserByEmail(String email) {
		return userRepository.findByEmail(email);
	}
	
	@Transactional
	public void setStripeCustomerId(User user, String customerId) {
		user.setStripeCustomerId(customerId);
		userRepository.save(user);
	}
	
	@Transactional
	public void updateRole(User user, String updateRoleName) {
		Role role = roleRepository.findByName(updateRoleName);
		user.setRole(role);
		userRepository.save(user);
	}
	
	// 認証情報（Authentication）のロールを更新するメソッド
	public void refreshAuthenticationByRole(String newRole) {
	    // 現在の認証情報を SecurityContext から取得
	    Authentication currentAuthentication = SecurityContextHolder.getContext().getAuthentication();
	    
	    // 新しいロールを格納するリストを作成
	    List<SimpleGrantedAuthority> simpleGrantedAuthorityas = new ArrayList<>();
	    // 引数で受け取ったロールを SimpleGrantedAuthority として追加
	    simpleGrantedAuthorityas.add(new SimpleGrantedAuthority(newRole));
	    
	    // 新しい認証情報を生成
	    // - Principal（ユーザー情報）と Credentials（認証情報）は既存のものを再利用
	    // - 権限（GrantedAuthority）のみ新しいリストを使用
	    Authentication newAuthentication = new UsernamePasswordAuthenticationToken(
	        currentAuthentication.getPrincipal(),        // 既存のユーザー情報
	        currentAuthentication.getCredentials(),      // 既存の認証情報（パスワードなど）
	        simpleGrantedAuthorityas                     // 新しいロールを持つ権限リスト
	    );
	    
	    // SecurityContext に新しい認証情報をセットして更新を反映
	    SecurityContextHolder.getContext().setAuthentication(newAuthentication);
	}
	
	public long countUserByRole_Name(String RoleName) {
		return userRepository.countByRole_Name(RoleName);
	}


}
