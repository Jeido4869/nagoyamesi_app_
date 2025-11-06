package com.example.nagoyameshi.event;

import java.util.UUID;

import org.springframework.context.event.EventListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import com.example.nagoyameshi.entity.User;
import com.example.nagoyameshi.service.VerificationTokenService;

@Component
public class SignupEventListener {
	
	private final VerificationTokenService verificationTokenService;
	private final JavaMailSender javaMailSender;
	
	public SignupEventListener(VerificationTokenService verificationTokenService, JavaMailSender javaMailSender) {
	    this.verificationTokenService = verificationTokenService;
	    this.javaMailSender = javaMailSender;
	}
	
	@EventListener
	private void onSignupEvent(SignupEvent signupEvent) {
		User user =signupEvent.getUser();
		String token = UUID.randomUUID().toString();
		verificationTokenService.createVerificationToken(user, token);
		
		String senderAddress = "t38754390@gmail.com"; //送信者のメールアドレス
		String recipientAddress = user.getEmail(); // 送り先のメールアドレス
		String subject = "メール認証"; // メールのタイトル
		String confirmationUrl = signupEvent.getRequestUrl() + "/verify?token=" + token;  // 確認用URL
		String message = "以下のリンクをクリックして会員登録を完了してください。"; // メッセージ内容
		
		SimpleMailMessage mailMessage = new SimpleMailMessage();
		mailMessage.setFrom(senderAddress);  //送信者のメールアドレスのセット
		mailMessage.setTo(recipientAddress); // 送り先のメールアドレスのセット
		mailMessage.setSubject(subject);     //メールのタイトルのセット
		mailMessage.setText(message + "\n" + confirmationUrl);//内容をセット
		javaMailSender.send(mailMessage);
	
	}

}
