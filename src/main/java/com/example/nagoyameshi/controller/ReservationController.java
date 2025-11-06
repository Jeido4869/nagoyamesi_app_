package com.example.nagoyameshi.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.nagoyameshi.entity.Reservation;
import com.example.nagoyameshi.entity.Restaurant;
import com.example.nagoyameshi.entity.User;
import com.example.nagoyameshi.form.ReservationRegisterForm;
import com.example.nagoyameshi.security.UserDetailsImpl;
import com.example.nagoyameshi.service.ReservationService;
import com.example.nagoyameshi.service.RestaurantService;


@Controller
public class ReservationController {
	
	private final ReservationService reservationService;
	private final RestaurantService restaurantService;
	
	public ReservationController(ReservationService reservationService, RestaurantService restaurantService) {
		this.reservationService = reservationService;
		this.restaurantService = restaurantService;
	}
	
	@GetMapping("/reservations")
	public String index(@AuthenticationPrincipal UserDetailsImpl userDetailsImpl,
			             @PageableDefault(page = 0, size = 15, sort = "id", direction = Direction.ASC)Pageable pageable,
			             RedirectAttributes redirectAttributes,
			             Model model) {
		if(userDetailsImpl == null) {
			return "redirect:/login";
		}
		
		User user = userDetailsImpl.getUser();
		
		if(user.getRole().getName().equals("ROLE_FREE_MEMBER")) {
			redirectAttributes.addFlashAttribute("subscriptionMessage", "この機能を利用するには有料会員への登録が必要です。");
			return "redirect:/subscription/register";
		}
		
		Page<Reservation> reservationPage = reservationService.findReservationByUserOrderByReservationDatetimeDesc(user, pageable);
		
		LocalDateTime currentDateTime = LocalDateTime.now();
		
		model.addAttribute("reservationPage", reservationPage);
		model.addAttribute("currentDateTime", currentDateTime);
		
		return "reservations/index";
	}
	
	@GetMapping("/restaurants/{restaurantId}/reservations/register")
	public String register(@PathVariable(name = "restaurantId")Integer restaurantId,
			                              @AuthenticationPrincipal UserDetailsImpl userDetailsImpl,
			                              RedirectAttributes redirectAttributes,
			                              Model model) {
		if(userDetailsImpl == null) {
			return "redirect:/login";
		}
		
		User user = userDetailsImpl.getUser();
		
		Optional<Restaurant> optionalRestaurant = restaurantService.findRestaurantById(restaurantId);
		
		if(optionalRestaurant.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗が存在しません。");
			
			return "redirect:/restaurants";
		}
		
		Restaurant restaurant = optionalRestaurant.get();
		
		if(!user.getRole().getName().equals("ROLE_PAID_MEMBER")) {
			redirectAttributes.addFlashAttribute("subscriptionMessage", "この機能を利用する際は。有料プランへの登録が必要です。");
			
			return "redirect:/subscription/register";
		}
		
		ReservationRegisterForm reservationRegisterForm = new ReservationRegisterForm();
		
		List<Integer> restaurantRegularHolidays = restaurantService.findDayIndexesByRestaurantId(restaurantId);
		
		model.addAttribute("restaurantRegularHolidays", restaurantRegularHolidays);
		model.addAttribute("restaurant", restaurant);
		model.addAttribute("reservationRegisterForm", reservationRegisterForm);
		
		return "reservations/register";
		
	}
	
	@PostMapping("/restaurants/{restaurantId}/reservations/create")
	public String create(@AuthenticationPrincipal UserDetailsImpl userDetailsImpl,
			              @PathVariable(name = "restaurantId")Integer restaurantId,
			              @ModelAttribute @Validated ReservationRegisterForm reservationRegisterForm,
			              BindingResult bindingResult,
			              RedirectAttributes redirectAttributes,
			              Model model) {
		
		if (userDetailsImpl == null) {
			return "redirect:/login";
		}
		
		User user = userDetailsImpl.getUser();
		Optional<Restaurant> optionalRestaurant = restaurantService.findRestaurantById(restaurantId);
		
		if(optionalRestaurant.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "店舗が存在しません。");
			
			return "redirect:/restaurants";
		}
		
		Restaurant restaurant = optionalRestaurant.get();
		
		if(!user.getRole().getName().equals("ROLE_PAID_MEMBER")) {
			redirectAttributes.addFlashAttribute("subscriptionMessage", "この機能を利用するには、有料プランへの登録が必要です。");
			
			return "redirect:/subscription/register";
		}
		
		if(!reservationService.isAtLeastTwoHoursInFuture(reservationRegisterForm.getReservationDate(), reservationRegisterForm.getReservationTime())) {
			FieldError fieldError = new FieldError(bindingResult.getObjectName(), "reservationTime", "現在時間より2時間以上後の時間を選択してください。");
			bindingResult.addError(fieldError);
		}
		
		if(bindingResult.hasErrors()) {
			model.addAttribute("reservationRegisterForm", reservationRegisterForm);
			model.addAttribute("restaurant", restaurant);
			List<Integer> restaurantRegularHolidays = restaurantService.findDayIndexesByRestaurantId(restaurantId);
			model.addAttribute("restaurantRegularHolidays", restaurantRegularHolidays);
			
			return "reservations/register";
		}
		
		reservationService.createReservation(reservationRegisterForm, user, restaurant);
		
		redirectAttributes.addFlashAttribute("successMessage", "予約が完了しました。");
		
		return "redirect:/reservations";
	}
	
	@PostMapping("/reservations/{reservationId}/delete")
	public String delete(@PathVariable(name = "reservationId")Integer reservationId,
			              @AuthenticationPrincipal UserDetailsImpl userDetailsImpl,
			              RedirectAttributes redirectAttributes) {
		if(userDetailsImpl == null) {
			return "redirect:/login";
		}
		
		User user = userDetailsImpl.getUser();

		
		if(!user.getRole().getName().equals("ROLE_PAID_MEMBER")) {
			redirectAttributes.addFlashAttribute("subscriptionMessage", "この機能を利用する際は、有料プランへの登録が必要です");
			return "redirect:/subscription/register";
		}
		
		Optional<Reservation> optionalReservation = reservationService.findReservationById(reservationId);
		
		if(optionalReservation.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "予約が存在しません。");
			return "redirect:/reservations";
		}
		
		Reservation reservation = optionalReservation.get();
		
		if(!reservation.getUser().getId().equals(user.getId())) {
			redirectAttributes.addFlashAttribute("errorMessage", "不正なアクセスです。");
			return "redirect:/reservations";
		}
		
		reservationService.deleteReservation(reservation);
		
		redirectAttributes.addFlashAttribute("successMessage", "予約をキャンセルしました。");
		
		return "redirect:/reservations";
	}
	
}
