package com.example.nagoyameshi.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.nagoyameshi.entity.User;
import com.example.nagoyameshi.security.UserDetailsImpl;
import com.example.nagoyameshi.service.StripeService;
import com.example.nagoyameshi.service.UserService;
import com.stripe.exception.StripeException;
import com.stripe.model.Customer;
import com.stripe.model.PaymentMethod;
import com.stripe.model.Subscription;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Controller
@RequestMapping("/subscription")
public class SubscriptionController {
	
	@Value("${stripe.premium-plan-price-id}")
	private String priceId;
	
	private final UserService userService;
	private final StripeService stripeService;
	
	public SubscriptionController(UserService userService, StripeService stripeService) {
		this.userService = userService;
		this.stripeService = stripeService;
	}
	
	@GetMapping("/register")
	public String register() {
		return "subscription/register";
	}
	
	@PostMapping("/create")
	public String create(@AuthenticationPrincipal UserDetailsImpl userDetailsImpl,
			              @RequestParam(name = "paymentMethodId")String paymentMethodId,
			              RedirectAttributes redirectAttributes) {
		User user = userDetailsImpl.getUser();
		
		if(user.getStripeCustomerId() == null) {
			try {
				Customer customer = stripeService.createCustomer(user);
				userService.setStripeCustomerId(user, customer.getId());
				
			}catch (StripeException e) {
				log.error("顧客作成に失敗: {}", e.getMessage());
				redirectAttributes.addFlashAttribute("errorMessage", "有料プランの登録失敗しました。再度お試しください。");
				return "redirect:/";
			}
		}
		
		String stripeCustomerId = user.getStripeCustomerId();
		
		try {
			stripeService.attachPaymentMethodToCustomer(paymentMethodId, stripeCustomerId);
			stripeService.setDefaultPaymentMethod(paymentMethodId, stripeCustomerId);
		    stripeService.createSubscription(stripeCustomerId, priceId);
		}catch (StripeException e) {
			log.error("支払方法の設定: {}", e.getMessage());
			redirectAttributes.addFlashAttribute("errorMessage", "有料プランの登録失敗しました。再度お試しください。");
			return "redirect:/";
		}
		
		userService.updateRole(user, "ROLE_PAID_MEMBER");
		userService.refreshAuthenticationByRole("ROLE_PAID_MEMBER");
		
		redirectAttributes.addFlashAttribute("successMessage", "有料プランへの登録が完了しました。");
		
		return "redirect:/";

	}
	
	@GetMapping("/edit")
	public String edit(@AuthenticationPrincipal UserDetailsImpl userDetailsImpl,
			            RedirectAttributes redirectAttributes, Model model) {
		User user = userDetailsImpl.getUser();
		String customerId = user.getStripeCustomerId();
		PaymentMethod.Card card;
		String cardHolderName;
		try {
			
			PaymentMethod paymentMethod = stripeService.getDefaultPaymentMethod(customerId);
			card = paymentMethod.getCard();
			cardHolderName = paymentMethod.getBillingDetails().getName();
			
		}catch (StripeException e) {
			redirectAttributes.addFlashAttribute("errorMessage", "お支払方法が取得できませんでした。");
			return "redirect:/";
		}
		
		model.addAttribute("card", card);
		model.addAttribute("cardHolderName", cardHolderName);
		
		return "subscription/edit";
		 
		
	}
	
	@PostMapping("/update")
	public String update(@AuthenticationPrincipal UserDetailsImpl userDetailsImpl,
			              @RequestParam(name = "paymentMethodId")String paymentMethodId,
			              RedirectAttributes redirectAttributes) {
		User user = userDetailsImpl.getUser();
		String customerId = user.getStripeCustomerId();
		
		try {
			String currentpaymentMethodId = stripeService.getDefaultPaymentMethodId(customerId);
			stripeService.attachPaymentMethodToCustomer(paymentMethodId, customerId);
			stripeService.setDefaultPaymentMethod(paymentMethodId, customerId);
			
			if(currentpaymentMethodId != null && !currentpaymentMethodId.isEmpty()) {
				stripeService.detachPaymentMethodFromCustomer(currentpaymentMethodId);
			}
			
		}catch (StripeException e) {
			redirectAttributes.addFlashAttribute("errorMessage", "お支払い方法を変更できませんでした。再度お試しください。");
			
			return "redirect:/";
		}
		redirectAttributes.addFlashAttribute("successMessage", "お支払方法を変更しました。");
		
		return "redirect:/";
	}
	
	@GetMapping("/cancel")
	public String cancel() {
		return "subscription/cancel";
	}
	
	@PostMapping("/delete")
	public String delete(@AuthenticationPrincipal UserDetailsImpl userDetailsImpl,
			              RedirectAttributes redirectAttributes) {
		User user = userDetailsImpl.getUser();
		String stripeCustomerId = user.getStripeCustomerId();
		
		try {
			List<Subscription> listsubscriptions = stripeService.getSubscriptions(stripeCustomerId);
			stripeService.cancelSubscriptions(listsubscriptions);
			String paymentMethodId = stripeService.getDefaultPaymentMethodId(stripeCustomerId);
			stripeService.detachPaymentMethodFromCustomer(paymentMethodId);
		}catch(StripeException e) {
			redirectAttributes.addFlashAttribute("errorMessage", "有料プランの解約に失敗しました。再度お試しください。");
			return "redirect:/";
		}
		
		userService.updateRole(user, "ROLE_FREE_MEMBER");
		userService.refreshAuthenticationByRole("ROLE_FREE_MEMBER");
		redirectAttributes.addFlashAttribute("successMessage", "有料プランを解約しました。");
		
		return "redirect:/";
		
	}

}
