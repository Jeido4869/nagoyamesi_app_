package com.example.nagoyameshi.controller;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.example.nagoyameshi.entity.Reservation;
import com.example.nagoyameshi.service.ReservationService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class ReservationControllerTest {
	
	@Autowired
	private MockMvc mockMvc;
	
	@Autowired
	private ReservationService reservationService;
	
	@Test
	public void 未ログインの場合は予約一覧ページからログインページにリダイレクトする()throws Exception {
		mockMvc.perform(get("/reservations"))
		       .andExpect(status().is3xxRedirection())
		       .andExpect(redirectedUrl("http://localhost/login"));
	}
	
	@Test
	@WithUserDetails("taro.samurai@example.com")
	public void 無料会員としてログイン済みの場合は予約一覧ページから有料プラン登録ページにリダイレクトする()throws Exception {
		mockMvc.perform(get("/reservations"))
	           .andExpect(status().is3xxRedirection())
	           .andExpect(redirectedUrl("/subscription/register"));	
	}
	
	@Test
	@WithUserDetails("jiro.samurai@example.com")
	public void 有料会員としてログイン済みの場合は予約一覧ページが正しく表示される() throws Exception {
		mockMvc.perform(get("/reservations"))
               .andExpect(view().name("reservations/index"));
	}
	
	@Test
	@WithUserDetails("hanako.samurai@example.com")
	public void 管理者としてログイン済みの場合は予約一覧ページが表示されずに403エラーが発生する() throws Exception {
		mockMvc.perform(get("/reservations"))
               .andExpect(status().isForbidden());
	}
	
	@Test
	public void 未ログインの場合は予約ページからログインページにリダイレクトする()throws Exception {
		mockMvc.perform(get("/restaurants/1/reservations/register"))
		       .andExpect(status().is3xxRedirection())
		       .andExpect(redirectedUrl("http://localhost/login"));
	}
	
	@Test
	@WithUserDetails("taro.samurai@example.com")
	public void 無料会員としてログイン済みの場合は予約ページから有料プラン登録ページにリダイレクトする()throws Exception {
		mockMvc.perform(get("/restaurants/1/reservations/register"))
	           .andExpect(status().is3xxRedirection())
	           .andExpect(redirectedUrl("/subscription/register"));	
	}
	
	@Test
	@WithUserDetails("jiro.samurai@example.com")
	public void 有料会員としてログイン済みの場合は予約ページが正しく表示される() throws Exception {
		mockMvc.perform(get("/restaurants/1/reservations/register"))
               .andExpect(status().isOk())
               .andExpect(view().name("reservations/register"));
	}
	
	@Test
	@WithUserDetails("hanako.samurai@example.com")
	public void 管理者としてログイン済みの場合は予約ページが表示されずに403エラーが発生する() throws Exception {
		mockMvc.perform(get("/restaurants/1/reservations/register"))
               .andExpect(status().isForbidden());
	}
	
	@Test
	@Transactional
	public void 未ログインの場合は予約せずにログインページにリダイレクトする() throws Exception {
		long beforeReservation = reservationService.countReservations();
		
		mockMvc.perform(post("/restaurants/1/reservations/create").with(csrf())
				                                                  .param("reservationDate", "2028-12-12")
				                                                  .param("reservationTime", "10:10:10")
				                                                  .param("numberOfPeople", "5"))
		        .andExpect(status().is3xxRedirection())
		        .andExpect(redirectedUrl("http://localhost/login"));
		
		long afterReservation = reservationService.countReservations();
		
		assertThat(beforeReservation).isEqualTo(afterReservation);
	}
	
	@Test
	@WithUserDetails("taro.samurai@example.com")
	@Transactional
	public void 無料会員としてログイン済みの場合は予約せずに有料プラン登録ページにリダイレクトする() throws Exception {
		long beforeReservation = reservationService.countReservations();
		
		mockMvc.perform(post("/restaurants/1/reservations/create").with(csrf())
				                                                  .param("reservationDate", "2028-12-12")
				                                                  .param("reservationTime", "10:10:10")
				                                                  .param("numberOfPeople", "5"))
		        .andExpect(status().is3xxRedirection())
		        .andExpect(redirectedUrl("/subscription/register"));
		
		long afterReservation = reservationService.countReservations();
		
		assertThat(beforeReservation).isEqualTo(afterReservation);
	}
	
	@Test
	@WithUserDetails("jiro.samurai@example.com")
	@Transactional
	public void 有料会員としてログイン済みの場合は予約後に予約一覧ページにリダイレクトする() throws Exception {
		long beforeReservation = reservationService.countReservations();
		
		mockMvc.perform(post("/restaurants/1/reservations/create").with(csrf())
				                                                  .param("reservationDate", "2028-12-12")
				                                                  .param("reservationTime", "10:10:10")
				                                                  .param("numberOfPeople", "5"))
		        .andExpect(status().is3xxRedirection())
		        .andExpect(redirectedUrl("/reservations"));
		
		long afterReservation = reservationService.countReservations();
		
		assertThat(beforeReservation + 1).isEqualTo(afterReservation);
		
		Reservation reservation = reservationService.findFirstReservationByOrderByIdDesc();
		
		assertThat(reservation.getReservedDatetime()).isEqualTo(LocalDateTime.of(2028, 12, 12, 10, 10, 10));
		assertThat(reservation.getNumberOfPeople()).isEqualTo(5);
	}
	
	@Test
	@WithUserDetails("hanako.samurai@example.com")
	@Transactional
	public void 管理者としてログイン済みの場合は予約せずに403エラーが発生する() throws Exception {
		long beforeReservation = reservationService.countReservations();
		
		mockMvc.perform(post("/restaurants/1/reservations/create").with(csrf())
				                                                  .param("reservationDate", "2028-12-12")
				                                                  .param("reservationTime", "10:10:10")
				                                                  .param("numberOfPeople", "5"))
		        .andExpect(status().isForbidden());

		long afterReservation = reservationService.countReservations();
		
		assertThat(beforeReservation).isEqualTo(afterReservation);
	}
	
	
	@Test
	@Transactional
	public void 未ログインの場合は予約をキャンセルせずにログインページにリダイレクトする() throws Exception {
		long beforeReservation = reservationService.countReservations();
		
		mockMvc.perform(post("/reservations/1/delete").with(csrf()))
		       .andExpect(status().is3xxRedirection())
		       .andExpect(redirectedUrl("http://localhost/login"));
		
		long afterReservation =reservationService.countReservations();
		
		assertThat(afterReservation).isEqualTo(beforeReservation);
	}
	
	@Test
	@WithUserDetails("taro.samurai@example.com")
	@Transactional
	public void 無料会員としてログイン済みの場合は予約をキャンセルせずに有料プラン登録ページにリダイレクトする() throws Exception {
		long beforeReservation = reservationService.countReservations();
		
		mockMvc.perform(post("/reservations/1/delete").with(csrf()))
		       .andExpect(status().is3xxRedirection())
		       .andExpect(redirectedUrl("/subscription/register"));
		
		long afterReservation =reservationService.countReservations();
		
		assertThat(afterReservation).isEqualTo(beforeReservation);
	}
	
	@Test
	@WithUserDetails("jiro.samurai@example.com")
	@Transactional
	public void 有料会員としてログイン済みの場合は自身の予約キャンセル後に予約一覧ページにリダイレクトする() throws Exception {
		long beforeReservation = reservationService.countReservations();
		
		mockMvc.perform(post("/reservations/1/delete").with(csrf()))
		       .andExpect(status().is3xxRedirection())
		       .andExpect(redirectedUrl("/reservations"));
		
		long afterReservation =reservationService.countReservations();
		
		assertThat(afterReservation).isEqualTo(beforeReservation - 1);
	}
	
	@Test
	@WithUserDetails("hanako.samurai@example.com")
	@Transactional
	public void 管理者としてログイン済みの場合は予約をキャンセルせずに403エラーが発生する() throws Exception {
		long beforeReservation = reservationService.countReservations();
		
		mockMvc.perform(post("/reservations/1/delete").with(csrf()))
		       .andExpect(status().isForbidden());
		
		long afterReservation =reservationService.countReservations();
		
		assertThat(afterReservation).isEqualTo(beforeReservation);
	}
	
	@Test
	   @WithUserDetails("jiro.samurai@example.com")
	   @Transactional
	   public void 有料会員としてログイン済みの場合は他人の予約をキャンセルせずに予約一覧ページにリダイレクトする() throws Exception {
	       mockMvc.perform(post("/reservations/21/delete").with(csrf()))
	              .andExpect(status().is3xxRedirection())
	              .andExpect(redirectedUrl("/reservations"));

	       Optional<Reservation> optionalReservation = reservationService.findReservationById(1);
	       assertThat(optionalReservation).isPresent();
	   }


}
