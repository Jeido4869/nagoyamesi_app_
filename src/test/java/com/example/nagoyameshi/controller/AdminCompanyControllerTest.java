package com.example.nagoyameshi.controller;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.example.nagoyameshi.entity.Company;
import com.example.nagoyameshi.service.CompanyService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class AdminCompanyControllerTest {
	
	@Autowired
	private MockMvc mockMvc;
	
	@Autowired
	private CompanyService companyService;
	
	@Test
	public void 未ログインの場合は管理者用の会社概要ページからログインページにリダイレクトする() throws Exception {
		mockMvc.perform(get("/admin/company"))
		       .andExpect(status().is3xxRedirection())
		       .andExpect(redirectedUrl("http://localhost/login"));
	}
	
	@Test
	@WithUserDetails("taro.samurai@example.com")
	public void 一般ユーザーとしてログイン済みの場合は管理者用の会社概要ページが表示されずに403エラーが発生する() throws Exception {
		mockMvc.perform(get("/admin/company"))
	           .andExpect(status().isForbidden());
	}
	
	@Test
	@WithUserDetails("hanako.samurai@example.com")
	public void 管理者としてログイン済みの場合は管理者用の会社概要ページが正しく表示される() throws Exception {
		mockMvc.perform(get("/admin/company"))
               .andExpect(status().isOk())
               .andExpect(view().name("admin/company/index"));
	}
	
	@Test
	public void 未ログインの場合は管理者用の会社概要編集ページからログインページにリダイレクトする() throws Exception {
		mockMvc.perform(get("/admin/company/edit"))
	           .andExpect(status().is3xxRedirection())
	           .andExpect(redirectedUrl("http://localhost/login"));
	}
	
	@Test
	@WithUserDetails("taro.samurai@example.com")
	public void 一般ユーザーとしてログイン済みの場合は管理者用の会社概要編集ページが表示されずに403エラーが発生する() throws Exception {
		mockMvc.perform(get("/admin/company/edit"))
               .andExpect(status().isForbidden());
	}
	
	@Test
	@WithUserDetails("hanako.samurai@example.com")
	public void 管理者としてログイン済みの場合は管理者用の会社概要編集ページが正しく表示される()throws Exception {
		mockMvc.perform(get("/admin/company/edit"))
        .andExpect(status().isOk())
        .andExpect(view().name("admin/company/edit"));
	}
	
	@Test
	@Transactional
	public void 未ログインの場合は会社概要を更新せずにログインページにリダイレクトする() throws Exception {
		Company originalCompany = companyService.findFirstCompanyByOrderByIdDesc();
		
		mockMvc.perform(post("/admin/company/update").with(csrf())
				                                     .param("name", "テスト名")
				                                     .param("postalCode", "1234567")
				                                     .param("address", "テスト住所")
				                                     .param("representative", "テスト代表")
				                                     .param("establishmentDate", "テスト設立")
				                                     .param("capital", "123456789")
				                                     .param("business", "テスト事業")
				                                     .param("numberOfEmployees", "70"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://localhost/login"));
		       
		Company company = companyService.findFirstCompanyByOrderByIdDesc();
		
		assertThat(company.getName()).isEqualTo(originalCompany.getName());
		assertThat(company.getPostalCode()).isEqualTo(originalCompany.getPostalCode());
		assertThat(company.getAddress()).isEqualTo(originalCompany.getAddress());
		assertThat(company.getRepresentative()).isEqualTo(originalCompany.getRepresentative());
		assertThat(company.getEstablishmentDate()).isEqualTo(originalCompany.getEstablishmentDate());
		assertThat(company.getCapital()).isEqualTo(originalCompany.getCapital());
		assertThat(company.getBusiness()).isEqualTo(originalCompany.getBusiness());
		assertThat(company.getNumberOfEmployees()).isEqualTo(originalCompany.getNumberOfEmployees());
	}

	
	
	
	@Test
	@WithUserDetails("taro.samurai@example.com")
	@Transactional
	public void 一般ユーザーとしてログイン済みの場合は会社概要を更新せずに403エラーが発生する( ) throws Exception {
		Company originalCompany = companyService.findFirstCompanyByOrderByIdDesc();
		
		mockMvc.perform(post("/admin/company/update").with(csrf())
				                                     .param("name", "テスト名")
				                                     .param("postalCode", "1234567")
				                                     .param("address", "テスト住所")
				                                     .param("representative", "テスト代表")
				                                     .param("establishmentDate", "テスト設立")
				                                     .param("capital", "123456789")
				                                     .param("business", "テスト事業")
				                                     .param("numberOfEmployees", "70"))
                .andExpect(status().isForbidden());
		       
		Company company = companyService.findFirstCompanyByOrderByIdDesc();
		
		assertThat(company.getName()).isEqualTo(originalCompany.getName());
		assertThat(company.getPostalCode()).isEqualTo(originalCompany.getPostalCode());
		assertThat(company.getAddress()).isEqualTo(originalCompany.getAddress());
		assertThat(company.getRepresentative()).isEqualTo(originalCompany.getRepresentative());
		assertThat(company.getEstablishmentDate()).isEqualTo(originalCompany.getEstablishmentDate());
		assertThat(company.getCapital()).isEqualTo(originalCompany.getCapital());
		assertThat(company.getBusiness()).isEqualTo(originalCompany.getBusiness());
		assertThat(company.getNumberOfEmployees()).isEqualTo(originalCompany.getNumberOfEmployees());
	}
	
	
	@Test
	@WithUserDetails("hanako.samurai@example.com")
	@Transactional
	public void 管理者としてログイン済みの場合は利用規約更新後に利用規約ページにリダイレクトする() throws Exception { 
		
		mockMvc.perform(post("/admin/company/update").with(csrf())
				                                     .param("name", "テスト名")
				                                     .param("postalCode", "1234567")
				                                     .param("address", "テスト住所")
				                                     .param("representative", "テスト代表")
				                                     .param("establishmentDate", "テスト設立")
				                                     .param("capital", "123456789")
				                                     .param("business", "テスト事業")
				                                     .param("numberOfEmployees", "70"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/company"));
		       
		Company company = companyService.findFirstCompanyByOrderByIdDesc();
		
		assertThat(company.getName()).isEqualTo("テスト名");
		assertThat(company.getPostalCode()).isEqualTo("1234567");
		assertThat(company.getAddress()).isEqualTo("テスト住所");
		assertThat(company.getRepresentative()).isEqualTo("テスト代表");
		assertThat(company.getEstablishmentDate()).isEqualTo("テスト設立");
		assertThat(company.getCapital()).isEqualTo("123456789");
		assertThat(company.getBusiness()).isEqualTo("テスト事業");
		assertThat(company.getNumberOfEmployees()).isEqualTo("70");
	}
}
